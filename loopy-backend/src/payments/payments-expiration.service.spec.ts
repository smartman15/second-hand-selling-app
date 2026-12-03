import {
  ItemStatus,
  OrderStatus,
  RentalStatus,
} from '../common/enums/domain.enum.js';
import { NotificationsService } from '../notifications/notifications.service.js';
import { PrismaService } from '../prisma/prisma.service.js';
import { PaymentsExpirationService } from './payments-expiration.service.js';

describe('PaymentsExpirationService', () => {
  const orderId = '11111111-1111-4111-8111-111111111111';
  const itemId = '22222222-2222-4222-8222-222222222222';
  const buyerId = '33333333-3333-4333-8333-333333333333';
  const expiredRentalId = '44444444-4444-4444-8444-444444444444';
  const overdueRentalId = '55555555-5555-4555-8555-555555555555';
  const renterId = '66666666-6666-4666-8666-666666666666';

  let txMock: {
    $executeRaw: ReturnType<typeof vi.fn>;
    order: { updateMany: ReturnType<typeof vi.fn> };
    item: { updateMany: ReturnType<typeof vi.fn> };
    rental: { updateMany: ReturnType<typeof vi.fn> };
  };
  let prisma: {
    order: { findMany: ReturnType<typeof vi.fn> };
    rental: { findMany: ReturnType<typeof vi.fn> };
    $transaction: ReturnType<typeof vi.fn>;
  };
  let notificationsService: {
    createForUser: ReturnType<typeof vi.fn>;
  };
  let service: PaymentsExpirationService;

  beforeEach(() => {
    txMock = {
      $executeRaw: vi.fn().mockResolvedValue(1),
      order: { updateMany: vi.fn().mockResolvedValue({ count: 1 }) },
      item: { updateMany: vi.fn().mockResolvedValue({ count: 1 }) },
      rental: { updateMany: vi.fn().mockResolvedValue({ count: 1 }) },
    };

    prisma = {
      order: { findMany: vi.fn() },
      rental: { findMany: vi.fn() },
      $transaction: vi.fn(async (cb: (tx: typeof txMock) => Promise<void>) =>
        cb(txMock),
      ),
    };

    notificationsService = {
      createForUser: vi.fn().mockResolvedValue(undefined),
    };

    service = new PaymentsExpirationService(
      prisma as unknown as PrismaService,
      notificationsService as unknown as NotificationsService,
    );
  });

  it('cancels expired orders (releasing RESERVED items), cancels expired rentals, marks past-due ACTIVE rentals OVERDUE, and notifies users', async () => {
    const now = new Date('2026-12-03T12:00:00.000Z');

    prisma.order.findMany.mockResolvedValue([{ orderId, itemId, buyerId }]);
    prisma.rental.findMany
      .mockResolvedValueOnce([{ rentalId: expiredRentalId, renterId }])
      .mockResolvedValueOnce([{ rentalId: overdueRentalId, renterId }]);

    const summary = await service.expireOverdueTransactions(now);

    expect(summary).toEqual({
      cancelledOrders: 1,
      cancelledRentals: 1,
      overdueRentals: 1,
    });

    expect(txMock.order.updateMany).toHaveBeenCalledWith(
      expect.objectContaining({
        data: { orderStatus: OrderStatus.CANCELLED },
      }),
    );
    expect(txMock.item.updateMany).toHaveBeenCalledWith({
      where: { itemId, itemStatus: ItemStatus.RESERVED },
      data: { itemStatus: ItemStatus.AVAILABLE },
    });
    expect(txMock.rental.updateMany).toHaveBeenNthCalledWith(
      1,
      expect.objectContaining({
        data: { rentalStatus: RentalStatus.CANCELLED },
      }),
    );
    expect(txMock.rental.updateMany).toHaveBeenNthCalledWith(
      2,
      expect.objectContaining({
        where: { rentalId: overdueRentalId, rentalStatus: RentalStatus.ACTIVE },
        data: { rentalStatus: RentalStatus.OVERDUE },
      }),
    );

    expect(notificationsService.createForUser).toHaveBeenCalledTimes(3);
    expect(notificationsService.createForUser).toHaveBeenCalledWith(
      expect.objectContaining({
        userId: buyerId,
        title: 'Order Expired',
        relatedTransactionId: orderId,
      }),
      txMock,
    );
    expect(notificationsService.createForUser).toHaveBeenCalledWith(
      expect.objectContaining({
        userId: renterId,
        title: 'Rental Expired',
        relatedTransactionId: expiredRentalId,
      }),
      txMock,
    );
    expect(notificationsService.createForUser).toHaveBeenCalledWith(
      expect.objectContaining({
        userId: renterId,
        title: 'Rental Overdue',
        relatedTransactionId: overdueRentalId,
      }),
      txMock,
    );
  });

  it('skips item release and notifications when concurrent updateMany affects 0 rows', async () => {
    prisma.order.findMany.mockResolvedValue([{ orderId, itemId, buyerId }]);
    prisma.rental.findMany
      .mockResolvedValueOnce([{ rentalId: expiredRentalId, renterId }])
      .mockResolvedValueOnce([{ rentalId: overdueRentalId, renterId }]);

    txMock.order.updateMany.mockResolvedValue({ count: 0 });
    txMock.rental.updateMany.mockResolvedValue({ count: 0 });

    const summary = await service.expireOverdueTransactions(
      new Date('2026-12-03T12:00:00.000Z'),
    );

    expect(summary).toEqual({
      cancelledOrders: 0,
      cancelledRentals: 0,
      overdueRentals: 0,
    });
    expect(txMock.item.updateMany).not.toHaveBeenCalled();
    expect(notificationsService.createForUser).not.toHaveBeenCalled();
  });
});
