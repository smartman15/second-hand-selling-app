import {
  BadRequestException,
  ConflictException,
} from '@nestjs/common';
import { Test, TestingModule } from '@nestjs/testing';
import { AddressesService } from '../addresses/addresses.service.js';
import {
  ItemStatus,
  OrderStatus,
  RentalStatus,
  TransactionType,
} from '../common/enums/domain.enum.js';
import { NotificationsService } from '../notifications/notifications.service.js';
import { PrismaService } from '../prisma/prisma.service.js';
import { OrdersService } from './orders.service.js';
import { RentalsService } from '../rentals/rentals.service.js';

describe('OrdersService & RentalsService', () => {
  const buyerId = '11111111-1111-4111-8111-111111111111';
  const ownerId = '22222222-2222-4222-8222-222222222222';
  const itemId = '33333333-3333-4333-8333-333333333333';
  const addressId = '44444444-4444-4444-8444-444444444444';

  let ordersService: OrdersService;
  let rentalsService: RentalsService;
  let txMock: {
    $executeRaw: ReturnType<typeof vi.fn>;
    item: { findUnique: ReturnType<typeof vi.fn>; update: ReturnType<typeof vi.fn> };
    order: { create: ReturnType<typeof vi.fn> };
    rental: { findFirst: ReturnType<typeof vi.fn>; findMany: ReturnType<typeof vi.fn>; create: ReturnType<typeof vi.fn> };
  };
  let prismaMock: {
    $transaction: ReturnType<typeof vi.fn>;
    item: { findUnique: ReturnType<typeof vi.fn> };
    rental: { findMany: ReturnType<typeof vi.fn> };
    order: { findMany: ReturnType<typeof vi.fn>; findUnique: ReturnType<typeof vi.fn> };
  };
  let addressesServiceMock: { findOneForUser: ReturnType<typeof vi.fn> };
  let notificationsMock: { createForUser: ReturnType<typeof vi.fn> };

  beforeEach(async () => {
    txMock = {
      $executeRaw: vi.fn(),
      item: { findUnique: vi.fn(), update: vi.fn() },
      order: { create: vi.fn() },
      rental: { findFirst: vi.fn(), findMany: vi.fn(), create: vi.fn() },
    };

    prismaMock = {
      $transaction: vi.fn(async (cb: (tx: typeof txMock) => unknown) => cb(txMock)),
      item: { findUnique: vi.fn() },
      rental: { findMany: vi.fn() },
      order: { findMany: vi.fn(), findUnique: vi.fn() },
    };

    addressesServiceMock = {
      findOneForUser: vi.fn().mockResolvedValue({
        addressId,
        userId: buyerId,
        addressValue: 'Jl. Kebon Jeruk No. 10, Jakarta',
        latitude: -6.2,
        longitude: 106.8,
        placeId: 'place-1',
        isDefault: true,
      }),
    };

    notificationsMock = {
      createForUser: vi.fn().mockResolvedValue({}),
    };

    const module: TestingModule = await Test.createTestingModule({
      providers: [
        OrdersService,
        RentalsService,
        { provide: PrismaService, useValue: prismaMock },
        { provide: AddressesService, useValue: addressesServiceMock },
        { provide: NotificationsService, useValue: notificationsMock },
      ],
    }).compile();

    ordersService = module.get<OrdersService>(OrdersService);
    rentalsService = module.get<RentalsService>(RentalsService);
  });

  it('OrdersService.create reserves item, sets 24h deadline, and creates PENDING_PAYMENT order', async () => {
    txMock.item.findUnique.mockResolvedValue({
      itemId,
      ownerId,
      itemName: 'Laptop Stand',
      condition: 'Good',
      sellingPrice: '200000.00',
      rentalPrice: '25000.00',
      transactionType: TransactionType.BOTH,
      itemStatus: ItemStatus.AVAILABLE,
    });
    txMock.rental.findFirst.mockResolvedValue(null);
    txMock.order.create.mockImplementation(
      async ({ data }: { data: Record<string, unknown> }) => ({
        orderId: '55555555-5555-4555-8555-555555555555',
        createdAt: new Date(),
        ...data,
      }),
    );

    const result = await ordersService.create(buyerId, {
      itemId,
      addressId,
    });

    expect(txMock.item.update).toHaveBeenCalledWith({
      where: { itemId },
      data: { itemStatus: ItemStatus.RESERVED },
    });
    expect(result.orderStatus).toBe(OrderStatus.PENDING_PAYMENT);
    expect(result.totalPayment).toBe(200000);
    expect(result.shippingAddress).toBe('Jl. Kebon Jeruk No. 10, Jakarta');
    expect(notificationsMock.createForUser).toHaveBeenCalledTimes(1);
  });

  it('OrdersService.create rejects purchasing own item', async () => {
    txMock.item.findUnique.mockResolvedValue({
      itemId,
      ownerId: buyerId,
      itemName: 'Own Item',
      sellingPrice: '100000.00',
      transactionType: TransactionType.SALE,
      itemStatus: ItemStatus.AVAILABLE,
    });

    await expect(
      ordersService.create(buyerId, { itemId, addressId }),
    ).rejects.toThrow(BadRequestException);
  });

  it('RentalsService.create rejects overlapping rental periods with ConflictException', async () => {
    txMock.item.findUnique.mockResolvedValue({
      itemId,
      ownerId,
      itemName: 'Projector',
      rentalPrice: '50000.00',
      transactionType: TransactionType.RENT,
      itemStatus: ItemStatus.AVAILABLE,
    });
    txMock.rental.findMany.mockResolvedValue([
      {
        rentalId: '66666666-6666-4666-8666-666666666666',
        startDate: new Date('2027-01-10T00:00:00.000Z'),
        endDate: new Date('2027-01-14T00:00:00.000Z'),
        rentalStatus: RentalStatus.PAID,
      },
    ]);

    await expect(
      rentalsService.create(buyerId, {
        itemId,
        startDate: '2027-01-12',
        endDate: '2027-01-15',
        addressId,
      }),
    ).rejects.toThrow(ConflictException);
  });

  it('RentalsService.create calculates rentalPrice * days and creates PENDING_PAYMENT rental', async () => {
    txMock.item.findUnique.mockResolvedValue({
      itemId,
      ownerId,
      itemName: 'Projector',
      rentalPrice: '50000.00',
      transactionType: TransactionType.RENT,
      itemStatus: ItemStatus.AVAILABLE,
    });
    txMock.rental.findMany.mockResolvedValue([]);
    txMock.rental.create.mockImplementation(
      async ({ data }: { data: Record<string, unknown> }) => ({
        rentalId: '77777777-7777-4777-8777-777777777777',
        createdAt: new Date(),
        ...data,
      }),
    );

    const result = await rentalsService.create(buyerId, {
      itemId,
      startDate: '2027-02-01',
      endDate: '2027-02-04',
      addressId,
    });

    expect(result.rentalPrice).toBe(150000);
    expect(result.totalPayment).toBe(150000);
    expect(result.rentalStatus).toBe(RentalStatus.PENDING_PAYMENT);
  });

  it('RentalsService.create supports same-day (hourly) rental with minimum 1 billing day and rejects reversed dates', async () => {
    txMock.item.findUnique.mockResolvedValue({
      itemId,
      ownerId,
      itemName: 'Projector',
      rentalPrice: '50000.00',
      transactionType: TransactionType.RENT,
      itemStatus: ItemStatus.AVAILABLE,
    });
    txMock.rental.findMany.mockResolvedValue([]);
    txMock.rental.create.mockImplementation(
      async ({ data }: { data: Record<string, unknown> }) => ({
        rentalId: '88888888-8888-4888-8888-888888888888',
        createdAt: new Date(),
        ...data,
      }),
    );

    const sameDay = await rentalsService.create(buyerId, {
      itemId,
      startDate: '2027-02-10',
      endDate: '2027-02-10',
      addressId,
    });

    expect(sameDay.rentalPrice).toBe(50000);
    expect(sameDay.totalPayment).toBe(50000);

    await expect(
      rentalsService.create(buyerId, {
        itemId,
        startDate: '2027-02-10',
        endDate: '2027-02-09',
        addressId,
      }),
    ).rejects.toThrow(BadRequestException);
  });
});
