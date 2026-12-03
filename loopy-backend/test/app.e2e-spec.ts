import { Test, TestingModule } from '@nestjs/testing';
import { INestApplication } from '@nestjs/common';
import request from 'supertest';
import { App } from 'supertest/types';
import { AppModule } from './../src/app.module.js';
import { PrismaService } from './../src/prisma/prisma.service.js';
import { setupApp } from './../src/common/setup-app.js';

describe('AppController & Module Mounting (e2e)', () => {
  let app: INestApplication<App>;

  beforeAll(() => {
    process.env.JWT_SECRET ??= 'e2e-test-access-secret-key';
    process.env.JWT_REFRESH_SECRET ??= 'e2e-test-refresh-secret-key';
  });

  beforeEach(async () => {
    const moduleFixture: TestingModule = await Test.createTestingModule({
      imports: [AppModule],
    })
      .overrideProvider(PrismaService)
      .useValue({
        $connect: vi.fn(),
        $disconnect: vi.fn(),
        item: {
          findMany: vi.fn().mockResolvedValue([]),
          count: vi.fn().mockResolvedValue(0),
        },
      })
      .compile();

    app = moduleFixture.createNestApplication();
    setupApp(app);
    await app.init();
  });

  it('/api/v1 (GET) returns Hello World!', () => {
    return request(app.getHttpServer())
      .get('/api/v1')
      .expect(200)
      .expect('Hello World!');
  });

  it('/ (GET) without /api/v1 prefix returns 404', () => {
    return request(app.getHttpServer()).get('/').expect(404);
  });

  it('mounts merged modules (items, orders, notifications) under /api/v1', async () => {
    await request(app.getHttpServer()).get('/api/v1/items').expect(200);
    await request(app.getHttpServer()).post('/api/v1/orders').expect(401);
    await request(app.getHttpServer()).get('/api/v1/notifications').expect(401);
  });

  afterEach(async () => {
    await app.close();
  });
});
