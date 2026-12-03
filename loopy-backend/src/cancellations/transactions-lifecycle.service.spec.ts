import { ConflictException } from '@nestjs/common';
import { Test, TestingModule } from '@nestjs/testing';
import {
  CancellationRequestStatus,
  ExtensionStatus,
  ItemStatus,
  OrderStatus,
  PaymentStatus,
  RefundStatus,
  RentalStatus,
} from '../common/enums/domain.enum.js';
import { NotificationsService } from '../notifications/notifications.service.js';
import { PaymentsService } from '../payments/payments.service.js';
import { PrismaService } from '../prisma/prisma.service.js';
import { RentalsService } from '../rentals/rentals.service.js';
import { ReviewsService } from '../reviews/reviews.service.js';
import { CancellationsService } from './cancellations.service.js';
import { ExtensionsService } from '../extensions/extensions.service.js';
import { RefundsService } from '../refunds/refunds.service.js';

describe('Extensions, Cancellations, Refunds & Reviews Services', () => {
  const userId = '11111111-1111-4111-8111-111111111111';
  const ownerId = '22222222-2222-4222-8222-222222222222';
  const itemId = '33333333-3333-4333-8333-333333333333';
  const orderId = '44444444-4444-4444-8444-444444444444';
  const rentalId = '55555555-5555-4555-8555-555555555555';

  let extensionsService: ExtensionsService;
  let cancellationsService: CancellationsService;
  let refundsService: RefundsService;
  let reviewsService: ReviewsService;

  let txMock: {
    rentalExtension: { create: ReturnType<typeof vi.fn>; findUnique: ReturnType<typeof vi.fn>; update: ReturnType<typeof vi.fn> };
    order: { findUnique: ReturnType<typeof vi.fn>; update: ReturnType<typeof vi.fn> };
    rental: { findUnique: ReturnType<typeof vi.fn>; update: ReturnType<typeof vi.fn> };
    item: { updateMany: ReturnType<typeof vi.fn> };
    cancellationRequest: { findFirst: ReturnType<typeof vi.fn>; findUnique: ReturnType<typeof vi.fn>; create: ReturnType<typeof vi.fn>; update: ReturnType<typeof vi.fn> };
    refund: { findFirst: ReturnType<typeof vi.fn>; create: ReturnType<typeof vi.fn> };
    payment: { findFirst: ReturnType<typeof vi.fn> };
  };
  let prismaMock: {
    $transaction: ReturnType<typeof vi.fn>;
    rental: { findUnique: ReturnType<typeof vi.fn> };
    order: { findUnique: ReturnType<typeof vi.fn> };
    review: { findFirst: ReturnType<typeof vi.fn>; create: ReturnType<typeof vi.fn>; findMany: ReturnType<typeof vi.fn> };
    item: { findUnique: ReturnType<typeof vi.fn> };
  };
  let rentalsMock: { findConflictingRentals: ReturnType<typeof vi.fn> };
  let notificationsMock: { createForUser: ReturnType<typeof vi.fn> };

  beforeEach(async () => {
    txMock = {
      rentalExtension: { create: vi.fn(), findUnique: vi.fn(), update: vi.fn() },
      order: { findUnique: vi.fn(), update: vi.fn() },
      rental: { findUnique: vi.fn(), update: vi.fn() },
      item: { updateMany: vi.fn() },
      cancellationRequest: {
        findFirst: vi.fn().mockResolvedValue(null),
        findUnique: vi.fn(),
        create: vi.fn(),
        update: vi.fn(),
      },
      refund: { findFirst: vi.fn().mockResolvedValue(null), create: vi.fn() },
      payment: { findFirst: vi.fn() },
    };

    prismaMock = {
      $transaction: vi.fn(async (cb: (tx: typeof txMock) => unknown) => cb(txMock)),
      rental: { findUnique: vi.fn() },
      order: { findUnique: vi.fn() },
      review: { findFirst: vi.fn(), create: vi.fn(), findMany: vi.fn() },
      item: { findUnique: vi.fn() },
    };

    rentalsMock = { findConflictingRentals: vi.fn().mockResolvedValue([]) };
    notificationsMock = { createForUser: vi.fn().mockResolvedValue({}) };

    const module: TestingModule = await Test.createTestingModule({
      providers: [
        ExtensionsService,
        CancellationsService,
        RefundsService,
        ReviewsService,
        { provide: PrismaService, useValue: prismaMock },
        { provide: RentalsService, useValue: rentalsMock },
        { provide: PaymentsService, useValue: { submitPayment: vi.fn() } },
        { provide: NotificationsService, useValue: notificationsMock },
      ],
    }).compile();

    extensionsService = module.get<ExtensionsService>(ExtensionsService);
    cancellationsService =
      module.get<CancellationsService>(CancellationsService);
    refundsService = module.get<RefundsService>(RefundsService);
    reviewsService = module.get<ReviewsService>(ReviewsService);
  });

  it('ExtensionsService calculates additionalCost for requested extra days', async () => {
    prismaMock.rental.findUnique.mockResolvedValue({
      rentalId,
      itemId,
      renterId: userId,
      ownerId,
      endDate: new Date('2027-03-05T00:00:00.000Z'),
      rentalPrice: '50000.00',
      rentalStatus: RentalStatus.ACTIVE,
      item: { rentalPrice: '50000.00' },
    });
    txMock.rentalExtension.create.mockImplementation(
      async ({ data }: { data: Record<string, unknown> }) => ({
        extensionId: '66666666-6666-4666-8666-666666666666',
        createdAt: new Date(),
        ...data,
      }),
    );

    const ext = await extensionsService.requestExtension(rentalId, userId, {
      requestedEndDate: '2027-03-08',
    });

    expect(ext.additionalCost).toBe(150000);
    expect(ext.extensionStatus).toBe(ExtensionStatus.PENDING);
  });

  it('CancellationsService auto-approves unpaid order cancellation and frees item', async () => {
    txMock.order.findUnique.mockResolvedValue({
      orderId,
      itemId,
      buyerId: userId,
      ownerId,
      orderStatus: OrderStatus.PENDING_PAYMENT,
    });
    txMock.cancellationRequest.create.mockImplementation(
      async ({ data }: { data: Record<string, unknown> }) => ({
        cancellationId: '77777777-7777-4777-8777-777777777777',
        orderId,
        rentalId: null,
        createdAt: new Date(),
        ...data,
      }),
    );

    const res = await cancellationsService.create(userId, {
      orderId,
      cancellationReason: 'Changed my mind before paying',
    });

    expect(res.requestStatus).toBe(CancellationRequestStatus.APPROVED);
    expect(txMock.order.update).toHaveBeenCalledWith({
      where: { orderId },
      data: { orderStatus: OrderStatus.CANCELLED },
    });
    expect(txMock.item.updateMany).toHaveBeenCalledWith({
      where: { itemId, itemStatus: ItemStatus.RESERVED },
      data: { itemStatus: ItemStatus.AVAILABLE },
    });
  });

  it('RefundsService creates completed refund for approved cancellation with verified payment', async () => {
    const cancellationId = '77777777-7777-4777-8777-777777777777';
    txMock.cancellationRequest.findUnique.mockResolvedValue({
      cancellationId,
      orderId,
      rentalId: null,
      userId,
      requestStatus: CancellationRequestStatus.APPROVED,
    });
    txMock.payment.findFirst.mockResolvedValue({
      paymentId: '88888888-8888-4888-8888-888888888888',
      userId,
      paymentAmount: '250000.00',
      paymentStatus: PaymentStatus.VERIFIED,
    });
    txMock.refund.create.mockImplementation(
      async ({ data }: { data: Record<string, unknown> }) => ({
        refundId: '99999999-9999-4999-8999-999999999999',
        ...data,
      }),
    );

    const res = await refundsService.create({
      cancellationId,
      markCompleted: true,
    });

    expect(res.refundAmount).toBe(250000);
    expect(res.refundStatus).toBe(RefundStatus.COMPLETED);
    expect(txMock.order.update).toHaveBeenCalledWith({
      where: { orderId },
      data: { orderStatus: OrderStatus.REFUNDED },
    });
  });

  it('ReviewsService blocks review for non-COMPLETED order', async () => {
    prismaMock.order.findUnique.mockResolvedValue({
      orderId,
      buyerId: userId,
      orderStatus: OrderStatus.SHIPPED,
    });

    await expect(
      reviewsService.create(userId, { orderId, rating: 5, reviewDesc: 'Great' }),
    ).rejects.toThrow(ConflictException);
  });
});
