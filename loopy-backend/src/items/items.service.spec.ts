import {
  BadRequestException,
  ConflictException,
  ForbiddenException,
} from '@nestjs/common';
import { Test, TestingModule } from '@nestjs/testing';
import { ItemStatus, TransactionType } from '../common/enums/domain.enum.js';
import { PrismaService } from '../prisma/prisma.service.js';
import { ItemsService } from './items.service.js';

describe('ItemsService', () => {
  let service: ItemsService;
  let prisma: {
    category: { findUnique: ReturnType<typeof vi.fn> };
    item: {
      create: ReturnType<typeof vi.fn>;
      findMany: ReturnType<typeof vi.fn>;
      findUnique: ReturnType<typeof vi.fn>;
      count: ReturnType<typeof vi.fn>;
      update: ReturnType<typeof vi.fn>;
    };
    order: { findFirst: ReturnType<typeof vi.fn> };
    rental: { findFirst: ReturnType<typeof vi.fn> };
    $transaction: ReturnType<typeof vi.fn>;
  };

  const ownerId = '11111111-1111-4111-8111-111111111111';
  const otherUserId = '22222222-2222-4222-8222-222222222222';
  const categoryId = '33333333-3333-4333-8333-333333333333';
  const itemId = '44444444-4444-4444-8444-444444444444';

  const makeItem = (overrides: Record<string, unknown> = {}) => ({
    itemId,
    ownerId,
    categoryId,
    itemName: 'Sony A7 III',
    description: 'Mirrorless camera',
    condition: 'Like New',
    originalPrice: '1000000.00',
    sellingPrice: '850000.00',
    rentalPrice: '100000.00',
    transactionType: TransactionType.BOTH,
    itemStatus: ItemStatus.AVAILABLE,
    createdAt: new Date('2026-12-01T00:00:00.000Z'),
    updatedAt: new Date('2026-12-01T00:00:00.000Z'),
    ...overrides,
  });

  beforeEach(async () => {
    prisma = {
      category: { findUnique: vi.fn() },
      item: {
        create: vi.fn(),
        findMany: vi.fn(),
        findUnique: vi.fn(),
        count: vi.fn(),
        update: vi.fn(),
      },
      order: { findFirst: vi.fn().mockResolvedValue(null) },
      rental: { findFirst: vi.fn().mockResolvedValue(null) },
      $transaction: vi.fn(),
    };

    const module: TestingModule = await Test.createTestingModule({
      providers: [ItemsService, { provide: PrismaService, useValue: prisma }],
    }).compile();

    service = module.get<ItemsService>(ItemsService);
  });

  it('auto-calculates daily rentalPrice as 10% of originalPrice for RENT/BOTH items', async () => {
    prisma.category.findUnique.mockResolvedValue({
      categoryId,
      categoryName: 'Cameras',
    });
    prisma.item.create.mockResolvedValue(makeItem());

    const result = await service.create(ownerId, {
      categoryId,
      itemName: 'Sony A7 III',
      condition: 'Like New',
      originalPrice: 1000000,
      sellingPrice: 850000,
      transactionType: TransactionType.BOTH,
      images: ['https://example.com/cam.jpg'],
    });

    expect(prisma.item.create).toHaveBeenCalledWith(
      expect.objectContaining({
        data: expect.objectContaining({
          rentalPrice: 100000,
          sellingPrice: 850000,
          itemStatus: ItemStatus.AVAILABLE,
        }),
      }),
    );
    expect(result.rentalPrice).toBe(100000);
    expect(result.sellingPrice).toBe(850000);
  });

  it('requires sellingPrice when creating SALE item', async () => {
    prisma.category.findUnique.mockResolvedValue({
      categoryId,
      categoryName: 'Cameras',
    });

    await expect(
      service.create(ownerId, {
        categoryId,
        itemName: 'Tripod',
        condition: 'Good',
        originalPrice: 300000,
        transactionType: TransactionType.SALE,
      }),
    ).rejects.toThrow(BadRequestException);
  });

  it('rejects destructive deactivation when item has active orders or rentals', async () => {
    prisma.item.findUnique.mockResolvedValue(makeItem());
    prisma.rental.findFirst.mockResolvedValue({ rentalId: 'r-1' });

    await expect(service.deactivate(ownerId, itemId)).rejects.toThrow(
      ConflictException,
    );
  });

  it('rejects update by non-owner with ForbiddenException', async () => {
    prisma.item.findUnique.mockResolvedValue(makeItem());

    await expect(
      service.update(otherUserId, itemId, { itemName: 'Hacked' }),
    ).rejects.toThrow(ForbiddenException);
  });
});
