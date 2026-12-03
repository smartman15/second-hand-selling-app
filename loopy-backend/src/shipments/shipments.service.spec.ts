import { ConflictException, ForbiddenException } from '@nestjs/common';
import { Test, TestingModule } from '@nestjs/testing';
import {
  ItemStatus,
  OrderStatus,
  PenaltyPaymentStatus,
  RentalStatus,
  ShipmentStatus,
  ShipmentType,
} from '../common/enums/domain.enum.js';
import { NotificationsService } from '../notifications/notifications.service.js';
import { PrismaService } from '../prisma/prisma.service.js';
import { ShipmentsService } from './shipments.service.js';

describe('ShipmentsService', () => {
  const buyerId = '11111111-1111-4111-8111-111111111111';
  const ownerId = '22222222-2222-4222-8222-222222222222';
  const orderId = '33333333-3333-4333-8333-333333333333';
  const rentalId = '44444444-4444-4444-8444-444444444444';
  const itemId = '55555555-5555-4555-8555-555555555555';

  let service: ShipmentsService;
  let txMock: {
    order: { findUnique: ReturnType<typeof vi.fn>; update: ReturnType<typeof vi.fn> };
    rental: { findUnique: ReturnType<typeof vi.fn>; update: ReturnType<typeof vi.fn> };
    shipment: {
      create: ReturnType<typeof vi.fn>;
      findFirst: ReturnType<typeof vi.fn>;
      update: ReturnType<typeof vi.fn>;
    };
    penalty: { create: ReturnType<typeof vi.fn>; count: ReturnType<typeof vi.fn> };
    item: { update: ReturnType<typeof vi.fn>; updateMany: ReturnType<typeof vi.fn> };
  };
  let notificationsMock: { createForUser: ReturnType<typeof vi.fn> };

  beforeEach(async () => {
    txMock = {
      order: { findUnique: vi.fn(), update: vi.fn() },
      rental: { findUnique: vi.fn(), update: vi.fn() },
      shipment: { create: vi.fn(), findFirst: vi.fn(), update: vi.fn() },
      penalty: { create: vi.fn(), count: vi.fn() },
      item: { update: vi.fn(), updateMany: vi.fn() },
    };

    const prismaMock = {
      $transaction: vi.fn(async (cb: (tx: typeof txMock) => unknown) => cb(txMock)),
    };

    notificationsMock = { createForUser: vi.fn().mockResolvedValue({}) };

    const module: TestingModule = await Test.createTestingModule({
      providers: [
        ShipmentsService,
        { provide: PrismaService, useValue: prismaMock },
        { provide: NotificationsService, useValue: notificationsMock },
      ],
    }).compile();

    service = module.get<ShipmentsService>(ShipmentsService);
  });

  it('shipOrder creates OUTGOING shipment and sets order to SHIPPED', async () => {
    txMock.order.findUnique.mockResolvedValue({
      orderId,
      buyerId,
      ownerId,
      orderStatus: OrderStatus.PROCESSING,
    });
    txMock.shipment.create.mockImplementation(
      async ({ data }: { data: Record<string, unknown> }) => ({
        shipmentId: '66666666-6666-4666-8666-666666666666',
        deliveredAt: null,
        rentalId: null,
        ...data,
      }),
    );

    const res = await service.shipOrder(orderId, ownerId, {
      trackingNumber: 'JNE-12345',
    });

    expect(res.shipmentType).toBe(ShipmentType.OUTGOING);
    expect(res.shipmentStatus).toBe(ShipmentStatus.SHIPPED);
    expect(txMock.order.update).toHaveBeenCalledWith({
      where: { orderId },
      data: { orderStatus: OrderStatus.SHIPPED },
    });
  });

  it('confirmRentalReturn computes 5% per hour penalty when late and keeps rental at RETURNED', async () => {
    const pastEndDate = new Date(Date.now() - 3 * 3_600_000 - 24 * 3_600_000);
    txMock.rental.findUnique.mockResolvedValue({
      rentalId,
      itemId,
      renterId: buyerId,
      ownerId,
      endDate: pastEndDate,
      rentalPrice: '100000.00',
      rentalStatus: RentalStatus.ACTIVE,
    });
    txMock.shipment.findFirst.mockResolvedValue({
      shipmentId: '77777777-7777-4777-8777-777777777777',
      rentalId,
      shipmentType: ShipmentType.RETURN,
    });
    txMock.shipment.update.mockResolvedValue({
      shipmentId: '77777777-7777-4777-8777-777777777777',
      orderId: null,
      rentalId,
      shipmentType: ShipmentType.RETURN,
      trackingNumber: 'RET-99',
      shipmentStatus: ShipmentStatus.RETURNED,
      shippedAt: new Date(),
      deliveredAt: new Date(),
    });
    txMock.penalty.count.mockResolvedValue(1);

    await service.confirmRentalReturn(rentalId, ownerId);

    expect(txMock.penalty.create).toHaveBeenCalledWith(
      expect.objectContaining({
        data: expect.objectContaining({
          rentalId,
          penaltyPercentage: 5,
          paymentStatus: PenaltyPaymentStatus.UNPAID,
        }),
      }),
    );
    expect(txMock.rental.update).toHaveBeenCalledWith({
      where: { rentalId },
      data: { rentalStatus: RentalStatus.RETURNED },
    });
    expect(txMock.item.updateMany).not.toHaveBeenCalled();
  });

  it('confirmRentalReturn completes rental and frees item when returned on time', async () => {
    const futureEndDate = new Date(Date.now() + 48 * 3_600_000);
    txMock.rental.findUnique.mockResolvedValue({
      rentalId,
      itemId,
      renterId: buyerId,
      ownerId,
      endDate: futureEndDate,
      rentalPrice: '100000.00',
      rentalStatus: RentalStatus.ACTIVE,
    });
    txMock.shipment.findFirst.mockResolvedValue({
      shipmentId: '77777777-7777-4777-8777-777777777777',
      rentalId,
      shipmentType: ShipmentType.RETURN,
    });
    txMock.shipment.update.mockResolvedValue({
      shipmentId: '77777777-7777-4777-8777-777777777777',
      orderId: null,
      rentalId,
      shipmentType: ShipmentType.RETURN,
      trackingNumber: 'RET-99',
      shipmentStatus: ShipmentStatus.RETURNED,
      shippedAt: new Date(),
      deliveredAt: new Date(),
    });
    txMock.penalty.count.mockResolvedValue(0);

    await service.confirmRentalReturn(rentalId, ownerId);

    expect(txMock.penalty.create).not.toHaveBeenCalled();
    expect(txMock.rental.update).toHaveBeenCalledWith({
      where: { rentalId },
      data: { rentalStatus: RentalStatus.COMPLETED },
    });
    expect(txMock.item.updateMany).toHaveBeenCalledWith({
      where: { itemId, itemStatus: ItemStatus.RENTED },
      data: { itemStatus: ItemStatus.AVAILABLE },
    });
  });

  it('rejects shipOrder by non-owner and when order is unpaid', async () => {
    txMock.order.findUnique.mockResolvedValue({
      orderId,
      buyerId,
      ownerId,
      orderStatus: OrderStatus.PENDING_PAYMENT,
    });

    await expect(
      service.shipOrder(orderId, buyerId, { trackingNumber: 'ABC' }),
    ).rejects.toThrow(ForbiddenException);

    await expect(
      service.shipOrder(orderId, ownerId, { trackingNumber: 'ABC' }),
    ).rejects.toThrow(ConflictException);
  });
});
