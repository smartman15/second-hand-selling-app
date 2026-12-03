import { INestApplication } from '@nestjs/common';
import { APP_GUARD } from '@nestjs/core';
import { Test, TestingModule } from '@nestjs/testing';
import request from 'supertest';
import { App } from 'supertest/types';
import { Role } from '../common/enums/role.enum.js';
import { RolesGuard } from '../common/guards/roles.guard.js';
import { setupApp } from '../common/setup-app.js';
import { CategoriesController } from './categories.controller.js';
import { CategoriesService } from './categories.service.js';
import { CategoryResponseDto } from './dto/category-response.dto.js';

describe('CategoriesController (HTTP)', () => {
  let app: INestApplication<App>;
  let service: {
    findAll: ReturnType<typeof vi.fn>;
    findOne: ReturnType<typeof vi.fn>;
    create: ReturnType<typeof vi.fn>;
    update: ReturnType<typeof vi.fn>;
    remove: ReturnType<typeof vi.fn>;
  };

  const validId = '11111111-1111-4111-8111-111111111111';

  beforeEach(async () => {
    service = {
      findAll: vi.fn(),
      findOne: vi.fn(),
      create: vi.fn(),
      update: vi.fn(),
      remove: vi.fn(),
    };

    const module: TestingModule = await Test.createTestingModule({
      controllers: [CategoriesController],
      providers: [
        { provide: CategoriesService, useValue: service },
        { provide: APP_GUARD, useClass: RolesGuard },
      ],
    }).compile();

    app = module.createNestApplication();
    app.use(
      (
        req: { headers: Record<string, string | undefined>; user?: { role: string } },
        _res: unknown,
        next: () => void,
      ) => {
        const testRole = req.headers['x-test-role'];
        if (testRole) {
          req.user = { role: testRole };
        }
        next();
      },
    );
    setupApp(app);
    await app.init();
  });

  afterEach(async () => {
    await app.close();
  });

  it('GET /api/v1/categories returns 200 without auth', async () => {
    service.findAll.mockResolvedValue([
      CategoryResponseDto.fromEntity({
        categoryId: validId,
        categoryName: 'Electronics',
      }),
    ]);

    const res = await request(app.getHttpServer())
      .get('/api/v1/categories')
      .expect(200);

    expect(res.body).toEqual([
      { categoryId: validId, categoryName: 'Electronics' },
    ]);
  });

  it('GET /api/v1/categories/:id rejects non-UUID param with 400 and returns 200 for valid UUID', async () => {
    await request(app.getHttpServer())
      .get('/api/v1/categories/not-a-uuid')
      .expect(400);

    service.findOne.mockResolvedValue(
      CategoryResponseDto.fromEntity({
        categoryId: validId,
        categoryName: 'Electronics',
      }),
    );

    const res = await request(app.getHttpServer())
      .get(`/api/v1/categories/${validId}`)
      .expect(200);

    expect(res.body).toEqual({
      categoryId: validId,
      categoryName: 'Electronics',
    });
  });

  it('POST /api/v1/categories returns 403 for USER and 201 with trimmed name for ADMIN', async () => {
    await request(app.getHttpServer())
      .post('/api/v1/categories')
      .set('x-test-role', Role.USER)
      .send({ categoryName: 'Electronics' })
      .expect(403);

    service.create.mockImplementation(async (dto: { categoryName: string }) =>
      CategoryResponseDto.fromEntity({
        categoryId: validId,
        categoryName: dto.categoryName,
      }),
    );

    const res = await request(app.getHttpServer())
      .post('/api/v1/categories')
      .set('x-test-role', Role.ADMIN)
      .send({ categoryName: '  Electronics  ' })
      .expect(201);

    expect(service.create).toHaveBeenCalledWith({
      categoryName: 'Electronics',
    });
    expect(res.body).toEqual({
      categoryId: validId,
      categoryName: 'Electronics',
    });
  });

  it('POST /api/v1/categories rejects whitespace-only, too-short, too-long, and extra fields with 400', async () => {
    await request(app.getHttpServer())
      .post('/api/v1/categories')
      .set('x-test-role', Role.ADMIN)
      .send({ categoryName: '   ' })
      .expect(400);

    await request(app.getHttpServer())
      .post('/api/v1/categories')
      .set('x-test-role', Role.ADMIN)
      .send({ categoryName: 'A' })
      .expect(400);

    await request(app.getHttpServer())
      .post('/api/v1/categories')
      .set('x-test-role', Role.ADMIN)
      .send({ categoryName: 'x'.repeat(101) })
      .expect(400);

    await request(app.getHttpServer())
      .post('/api/v1/categories')
      .set('x-test-role', Role.ADMIN)
      .send({ categoryName: 'Books', extra: true })
      .expect(400);

    expect(service.create).not.toHaveBeenCalled();
  });

  it('PATCH /api/v1/categories/:id enforces ADMIN, UUID, and DTO validation', async () => {
    await request(app.getHttpServer())
      .patch(`/api/v1/categories/${validId}`)
      .set('x-test-role', Role.USER)
      .send({ categoryName: 'Audio' })
      .expect(403);

    await request(app.getHttpServer())
      .patch('/api/v1/categories/not-a-uuid')
      .set('x-test-role', Role.ADMIN)
      .send({ categoryName: 'Audio' })
      .expect(400);

    await request(app.getHttpServer())
      .patch(`/api/v1/categories/${validId}`)
      .set('x-test-role', Role.ADMIN)
      .send({ categoryName: '   ' })
      .expect(400);

    service.update.mockResolvedValue(
      CategoryResponseDto.fromEntity({
        categoryId: validId,
        categoryName: 'Audio',
      }),
    );

    const res = await request(app.getHttpServer())
      .patch(`/api/v1/categories/${validId}`)
      .set('x-test-role', Role.ADMIN)
      .send({ categoryName: '  Audio ' })
      .expect(200);

    expect(service.update).toHaveBeenCalledWith(validId, {
      categoryName: 'Audio',
    });
    expect(res.body.categoryName).toBe('Audio');
  });

  it('DELETE /api/v1/categories/:id returns 403 for USER and 204 for ADMIN', async () => {
    await request(app.getHttpServer())
      .delete(`/api/v1/categories/${validId}`)
      .set('x-test-role', Role.USER)
      .expect(403);

    service.remove.mockResolvedValue(undefined);

    await request(app.getHttpServer())
      .delete(`/api/v1/categories/${validId}`)
      .set('x-test-role', Role.ADMIN)
      .expect(204);

    expect(service.remove).toHaveBeenCalledWith(validId);
  });
});
