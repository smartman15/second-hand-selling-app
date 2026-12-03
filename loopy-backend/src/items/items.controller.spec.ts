import { INestApplication } from '@nestjs/common';
import { Test, TestingModule } from '@nestjs/testing';
import request from 'supertest';
import { App } from 'supertest/types';
import { AppModule } from '../app.module.js';
import { ItemStatus, TransactionType } from '../common/enums/domain.enum.js';
import { setupApp } from '../common/setup-app.js';
import { PrismaService } from '../prisma/prisma.service.js';

describe('ItemsController (HTTP)', () => {
  let app: INestApplication<App>;
  let prismaMock: Record<string, unknown>;

  const itemId = '11111111-1111-4111-8111-111111111111';
  const ownerId = '22222222-2222-4222-8222-222222222222';
  const categoryId = '33333333-3333-4333-8333-333333333333';

  beforeAll(() => {
    process.env.JWT_SECRET = 'test-access-secret-for-items-http';
    process.env.JWT_REFRESH_SECRET = 'test-refresh-secret-for-items-http';
  });

  beforeEach(async () => {
    prismaMock = {
      $connect: vi.fn(),
      $disconnect: vi.fn(),
      item: {
        findMany: vi.fn().mockResolvedValue([
          {
            itemId,
            ownerId,
            categoryId,
            itemName: 'Vintage Jacket',
            description: 'Warm denim jacket',
            condition: 'Good',
            originalPrice: '500000.00',
            sellingPrice: '300000.00',
            rentalPrice: '50000.00',
            transactionType: TransactionType.BOTH,
            itemStatus: ItemStatus.AVAILABLE,
            createdAt: new Date('2026-12-01T00:00:00.000Z'),
            updatedAt: new Date('2026-12-01T00:00:00.000Z'),
            category: { categoryId, categoryName: 'Fashion' },
            owner: {
              userId: ownerId,
              username: 'seller1',
              name: 'Seller One',
              createdAt: new Date('2026-12-01T00:00:00.000Z'),
            },
            images: [],
            specifications: [],
          },
        ]),
        count: vi.fn().mockResolvedValue(1),
        findUnique: vi.fn().mockResolvedValue(null),
      },
    };

    const module: TestingModule = await Test.createTestingModule({
      imports: [AppModule],
    })
      .overrideProvider(PrismaService)
      .useValue(prismaMock)
      .compile();

    app = module.createNestApplication();
    setupApp(app);
    await app.init();
  });

  afterEach(async () => {
    await app.close();
  });

  it('GET /api/v1/items is public and converts Decimal prices to numbers', async () => {
    const res = await request(app.getHttpServer())
      .get('/api/v1/items?name=Jacket')
      .expect(200);

    expect(res.body.total).toBe(1);
    expect(res.body.items[0].originalPrice).toBe(500000);
    expect(res.body.items[0].sellingPrice).toBe(300000);
    expect(res.body.items[0].rentalPrice).toBe(50000);
  });

  it('POST /api/v1/items rejects unauthenticated requests with 401', async () => {
    await request(app.getHttpServer())
      .post('/api/v1/items')
      .send({
        categoryId,
        itemName: 'Test Item',
        condition: 'Good',
        originalPrice: 100000,
        sellingPrice: 80000,
        transactionType: TransactionType.SALE,
      })
      .expect(401);
  });
});
