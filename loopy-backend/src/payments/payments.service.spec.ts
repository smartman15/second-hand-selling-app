import { BadRequestException, ConflictException } from '@nestjs/common';
import { Test, TestingModule } from '@nestjs/testing';
import {
  ItemStatus,
  MeetupStatus,
  OrderStatus,
  PaymentStatus,
  PenaltyPaymentStatus,
  RentalStatus,
} from '../common/enums/domain.enum.js';
import { NotificationsService } from '../notifications/notifications.service.js';
import { PrismaService } from '../prisma/prisma.service.js';
import { PaymentsExpirationService } from './payments-expiration.service.js';
import { PaymentsService } from './payments.service.js';

describe('PaymentsService & PaymentsExpirationService', () => {
  const userId = '11111111-1111-4111-8111-111111111111';
  const ownerId = '22222222-2222-4222-8222-222222222222';
  const adminId = '99999999-9999-4999-8999-999999999999';
  const orderId = '33333333-3333-4333-8333-333333333333';
  const itemId = '44444444-4444-4444-8444-444444444444';
  const paymentId = '55555555-5555-4555-8555-555555555555';

  let paymentsService: PaymentsService;
  let expirationService: PaymentsExpirationService;
  let txMock: {
    order: {
      findUnique: ReturnType<typeof vi.fn>;
      update: ReturnType<typeof vi.fn>;
      updateMany: ReturnType<typeof vi.fn>;
    };
    rental: {
      findUnique: ReturnType<typeof vi.fn>;
      update: ReturnType<typeof vi.fn>;
      updateMany: ReturnType<typeof vi.fn>;
    };
    rentalExtension: { findUnique: ReturnType<typeof vi.fn> };
    penalty: {
      findUnique: ReturnType<typeof vi.fn>;
      update: ReturnType<typeof vi.fn>;
      count: ReturnType<typeof vi.fn>;
    };
    item: { update: ReturnType<typeof vi.fn>; updateMany: ReturnType<typeof vi.fn> };
    payment: {
      create: ReturnType<typeof vi.fn>;
      findUnique: ReturnType<typeof vi.fn>;
      update: ReturnType<typeof vi.fn>;
    };
  };
  let prismaMock: {
    $transaction: ReturnType<typeof vi.fn>;
    order: { findMany: ReturnType<typeof vi.fn> };
    rental: { findMany: ReturnType<typeof vi.fn> };
    payment: { findMany: ReturnType<typeof vi.fn>; findUnique: ReturnType<typeof vi.fn> };
  };
  let notificationsMock: { createForUser: ReturnType<typeof vi.fn> };

  beforeEach(async () => {
    txMock = {
      $executeRaw: vi.fn(),
      order: { findUnique: vi.fn(), update: vi.fn(), updateMany: vi.fn() },
      rental: { findUnique: vi.fn(), update: vi.fn(), updateMany: vi.fn() },
      rentalExtension: { findUnique: vi.fn() },
      penalty: { findUnique: vi.fn(), update: vi.fn(), count: vi.fn() },
      item: { update: vi.fn(), updateMany: vi.fn() },
      payment: { create: vi.fn(), findUnique: vi.fn(), update: vi.fn() },
    };

    prismaMock = {
      $transaction: vi.fn(async (cb: (tx: typeof txMock) => unknown) => cb(txMock)),
      order: { findMany: vi.fn() },
      rental: { findMany: vi.fn() },
      payment: { findMany: vi.fn(), findUnique: vi.fn() },
    };

    notificationsMock = { createForUser: vi.fn().mockResolvedValue({}) };

    const module: TestingModule = await Test.createTestingModule({
      providers: [
        PaymentsService,
        PaymentsExpirationService,
        { provide: PrismaService, useValue: prismaMock },
        { provide: NotificationsService, useValue: notificationsMock },
      ],
    }).compile();

    paymentsService = module.get<PaymentsService>(PaymentsService);
    expirationService = module.get<PaymentsExpirationService>(
      PaymentsExpirationService,
    );
  });

  it('rejects payment submission with multiple target IDs', async () => {
    await expect(
      paymentsService.submitPayment(userId, {
        orderId,
        rentalId: '66666666-6666-4666-8666-666666666666',
        paymentMethod: 'BANK_TRANSFER',
        paymentAmount: 100000,
        proofUrl: 'https://example.com/proof.jpg',
      }),
    ).rejects.toThrow(BadRequestException);
  });

  it('blocks payment submission when new order meet-up location is not AGREED', async () => {
    txMock.order.findUnique.mockResolvedValue({
      orderId,
      itemId,
      buyerId: userId,
      ownerId,
      totalPayment: '200000.00',
      orderStatus: OrderStatus.PENDING_PAYMENT,
      meetupStatus: MeetupStatus.PROPOSED,
      meetupDeadline: new Date(Date.now() + 3600_000),
      paymentDeadline: new Date(Date.now() + 3600_000),
    });

    await expect(
      paymentsService.submitPayment(userId, {
        orderId,
        paymentMethod: 'BANK_TRANSFER',
        paymentAmount: 200000,
        proofUrl: 'https://example.com/proof.jpg',
      }),
    ).rejects.toThrow(ConflictException);
  });

  it('allows payment submission for legacy orders (meetupDeadline is null)', async () => {
    txMock.order.findUnique.mockResolvedValue({
      orderId,
      itemId,
      buyerId: userId,
      ownerId,
      totalPayment: '200000.00',
      orderStatus: OrderStatus.PENDING_PAYMENT,
      meetupStatus: MeetupStatus.PENDING,
      meetupDeadline: null,
      paymentDeadline: new Date(Date.now() + 3600_000),
    });
    txMock.payment.create.mockResolvedValue({
      paymentId,
      orderId,
      rentalId: null,
      rentalExtensionId: null,
      penaltyId: null,
      userId,
      paymentMethod: 'BANK_TRANSFER',
      paymentAmount: '200000.00',
      proofUrl: 'https://example.com/proof.jpg',
      paymentStatus: PaymentStatus.PENDING_VERIFICATION,
      verifiedBy: null,
      verifiedAt: null,
      createdAt: new Date(),
    });

    const res = await paymentsService.submitPayment(userId, {
      orderId,
      paymentMethod: 'BANK_TRANSFER',
      paymentAmount: 200000,
      proofUrl: 'https://example.com/proof.jpg',
    });

    expect(res.paymentStatus).toBe(PaymentStatus.PENDING_VERIFICATION);
  });

  it('verifies order payment, transitions order to PROCESSING and item to SOLD', async () => {
    txMock.payment.findUnique.mockResolvedValue({
      paymentId,
      orderId,
      rentalId: null,
      rentalExtensionId: null,
      penaltyId: null,
      userId,
      paymentMethod: 'BANK_TRANSFER',
      paymentAmount: '200000.00',
      proofUrl: 'https://example.com/proof.jpg',
      paymentStatus: PaymentStatus.PENDING_VERIFICATION,
      verifiedBy: null,
      verifiedAt: null,
      createdAt: new Date(),
    });
    txMock.order.findUnique.mockResolvedValue({
      orderId,
      itemId,
      buyerId: userId,
      ownerId,
      orderStatus: OrderStatus.PENDING_VERIFICATION,
      paymentDeadline: new Date(Date.now() + 3600_000),
    });
    txMock.payment.update.mockImplementation(
      async ({ data }: { data: Record<string, unknown> }) => ({
        paymentId,
        orderId,
        rentalId: null,
        rentalExtensionId: null,
        penaltyId: null,
        userId,
        paymentMethod: 'BANK_TRANSFER',
        paymentAmount: '200000.00',
        proofUrl: 'https://example.com/proof.jpg',
        createdAt: new Date(),
        ...data,
      }),
    );

    const res = await paymentsService.verifyPayment(paymentId, adminId);

    expect(txMock.order.update).toHaveBeenCalledWith({
      where: { orderId },
      data: { orderStatus: OrderStatus.PROCESSING },
    });
    expect(txMock.item.update).toHaveBeenCalledWith({
      where: { itemId },
      data: { itemStatus: ItemStatus.SOLD },
    });
    expect(res.paymentStatus).toBe(PaymentStatus.VERIFIED);
    expect(notificationsMock.createForUser).toHaveBeenCalledTimes(2);
  });

  it('blocks verifying payment on expired or cancelled order', async () => {
    txMock.payment.findUnique.mockResolvedValue({
      paymentId,
      orderId,
      rentalId: null,
      rentalExtensionId: null,
      penaltyId: null,
      userId,
      paymentStatus: PaymentStatus.PENDING_VERIFICATION,
    });
    txMock.order.findUnique.mockResolvedValue({
      orderId,
      itemId,
      buyerId: userId,
      ownerId,
      orderStatus: OrderStatus.CANCELLED,
      paymentDeadline: new Date(Date.now() - 1000),
    });

    await expect(
      paymentsService.verifyPayment(paymentId, adminId),
    ).rejects.toThrow(ConflictException);
  });

  it('completes RETURNED rental when its last unpaid penalty is verified', async () => {
    const rentalId = '88888888-8888-4888-8888-888888888888';
    const penaltyId = '77777777-7777-4777-8777-777777777777';

    txMock.payment.findUnique.mockResolvedValue({
      paymentId,
      orderId: null,
      rentalId: null,
      rentalExtensionId: null,
      penaltyId,
      userId,
      paymentMethod: 'BANK_TRANSFER',
      paymentAmount: '15000.00',
      proofUrl: 'https://example.com/pen.jpg',
      paymentStatus: PaymentStatus.PENDING_VERIFICATION,
      verifiedBy: null,
      verifiedAt: null,
      createdAt: new Date(),
    });
    txMock.penalty.update.mockResolvedValue({
      penaltyId,
      rentalId,
      paymentStatus: PenaltyPaymentStatus.PAID,
      rental: {
        rentalId,
        itemId,
        renterId: userId,
        rentalStatus: RentalStatus.RETURNED,
      },
    });
    txMock.penalty.count.mockResolvedValue(0);
    txMock.payment.update.mockImplementation(
      async ({ data }: { data: Record<string, unknown> }) => ({
        paymentId,
        orderId: null,
        rentalId: null,
        rentalExtensionId: null,
        penaltyId,
        userId,
        paymentMethod: 'BANK_TRANSFER',
        paymentAmount: '15000.00',
        proofUrl: 'https://example.com/pen.jpg',
        createdAt: new Date(),
        ...data,
      }),
    );

    await paymentsService.verifyPayment(paymentId, adminId);

    expect(txMock.rental.update).toHaveBeenCalledWith({
      where: { rentalId },
      data: { rentalStatus: RentalStatus.COMPLETED },
    });
    expect(txMock.item.updateMany).toHaveBeenCalledWith({
      where: { itemId, itemStatus: ItemStatus.RENTED },
      data: { itemStatus: ItemStatus.AVAILABLE },
    });
  });

  it('expireOverdueTransactions cancels expired orders and releases item', async () => {
    prismaMock.order.findMany.mockResolvedValue([
      { orderId, itemId, buyerId: userId },
    ]);
    prismaMock.rental.findMany
      .mockResolvedValueOnce([])
      .mockResolvedValueOnce([]);
    txMock.order.updateMany.mockResolvedValue({ count: 1 });

    const summary = await expirationService.expireOverdueTransactions();

    expect(summary).toEqual({
      cancelledOrders: 1,
      cancelledRentals: 0,
      overdueRentals: 0,
    });
    expect(txMock.item.updateMany).toHaveBeenCalledWith({
      where: { itemId, itemStatus: ItemStatus.RESERVED },
      data: { itemStatus: ItemStatus.AVAILABLE },
    });
  });

  it('rejects cross-user or traversal relative proofUrl in submitPayment', async () => {
    await expect(
      paymentsService.submitPayment(userId, {
        orderId,
        paymentMethod: 'BANK_TRANSFER',
        paymentAmount: 250000,
        proofUrl: `payments/${ownerId}/stolen.jpg`,
      }),
    ).rejects.toThrow(BadRequestException);

    await expect(
      paymentsService.submitPayment(userId, {
        orderId,
        paymentMethod: 'BANK_TRANSFER',
        paymentAmount: 250000,
        proofUrl: `payments/${userId}/../stolen.jpg`,
      }),
    ).rejects.toThrow(BadRequestException);

    await expect(
      paymentsService.submitPayment(userId, {
        orderId,
        paymentMethod: 'BANK_TRANSFER',
        paymentAmount: 250000,
        proofUrl: `payments/${userId}/%2e%2e/${ownerId}/stolen.jpg`,
      }),
    ).rejects.toThrow(BadRequestException);

    await expect(
      paymentsService.submitPayment(userId, {
        orderId,
        paymentMethod: 'BANK_TRANSFER',
        paymentAmount: 250000,
        proofUrl: `payments/${userId}/`,
      }),
    ).rejects.toThrow(BadRequestException);
  });
});
