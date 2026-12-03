import { randomUUID } from 'node:crypto';
import { INestApplication } from '@nestjs/common';
import { Test, TestingModule } from '@nestjs/testing';
import request from 'supertest';
import { App } from 'supertest/types';
import { AppModule } from '../app.module.js';
import { Role } from '../common/enums/role.enum.js';
import { setupApp } from '../common/setup-app.js';
import type { Category, User } from '../generated/prisma/client.js';
import { PrismaService } from '../prisma/prisma.service.js';
import { AuthController } from './auth.controller.js';

describe('AuthController & Global Guards (HTTP)', () => {
  let app: INestApplication<App>;
  let usersStore: Map<string, User>;
  let categoriesStore: Map<string, Category>;

  beforeAll(() => {
    process.env.JWT_SECRET = 'test-access-secret-for-http-integration';
    process.env.JWT_REFRESH_SECRET = 'test-refresh-secret-for-http-integration';
  });

  beforeEach(async () => {
    usersStore = new Map<string, User>();
    categoriesStore = new Map<string, Category>();

    const prismaMock = {
      $connect: vi.fn(),
      $disconnect: vi.fn(),
      user: {
        findUnique: vi.fn(async ({ where }: { where: { userId: string } }) =>
          usersStore.get(where.userId) ?? null,
        ),
        findFirst: vi.fn(async ({ where }: { where: Record<string, unknown> }) => {
          const all = [...usersStore.values()];
          return (
            all.find((u) => {
              if ('email' in where) {
                const target = (
                  where.email as { equals: string }
                ).equals.toLowerCase();
                return u.email.toLowerCase() === target;
              }
              if ('username' in where) {
                const target = (
                  where.username as { equals: string }
                ).equals.toLowerCase();
                return u.username.toLowerCase() === target;
              }
              if ('OR' in where) {
                const clauses = where.OR as Array<Record<string, { equals: string }>>;
                const notId = (where.NOT as { userId?: string } | undefined)
                  ?.userId;
                if (notId && u.userId === notId) return false;
                return clauses.some((c) => {
                  if (c.email) {
                    return u.email.toLowerCase() === c.email.equals.toLowerCase();
                  }
                  if (c.username) {
                    return (
                      u.username.toLowerCase() ===
                      c.username.equals.toLowerCase()
                    );
                  }
                  return false;
                });
              }
              return false;
            }) ?? null
          );
        }),
        create: vi.fn(
          async ({
            data,
          }: {
            data: {
              username: string;
              email: string;
              passwordHash: string;
              name: string;
              dateOfBirth?: Date | null;
            };
          }) => {
            const record: User = {
              userId: randomUUID(),
              username: data.username,
              email: data.email,
              passwordHash: data.passwordHash,
              name: data.name,
              dateOfBirth: data.dateOfBirth ?? null,
              role: Role.USER,
              refreshTokenHash: null,
              createdAt: new Date(),
            };
            usersStore.set(record.userId, record);
            return record;
          },
        ),
        update: vi.fn(
          async ({
            where,
            data,
          }: {
            where: { userId: string };
            data: Partial<User>;
          }) => {
            const existing = usersStore.get(where.userId);
            if (!existing) throw Object.assign(new Error('Not found'), { code: 'P2025' });
            const updated: User = { ...existing, ...data };
            usersStore.set(where.userId, updated);
            return updated;
          },
        ),
      },
      category: {
        findMany: vi.fn(async () => [...categoriesStore.values()]),
        findFirst: vi.fn(async () => null),
        create: vi.fn(
          async ({ data }: { data: { categoryName: string } }) => {
            const cat: Category = {
              categoryId: randomUUID(),
              categoryName: data.categoryName,
            };
            categoriesStore.set(cat.categoryId, cat);
            return cat;
          },
        ),
      },
    };

    const moduleFixture: TestingModule = await Test.createTestingModule({
      imports: [AppModule],
    })
      .overrideProvider(PrismaService)
      .useValue(prismaMock)
      .compile();

    expect(moduleFixture.get(AuthController)).toBeDefined();

    app = moduleFixture.createNestApplication();
    setupApp(app);
    await app.init();
  });

  afterEach(async () => {
    if (app) {
      await app.close();
    }
  });

  it('POST /api/v1/auth/register rejects weak password and bad email with 400, and registers valid user with 201', async () => {
    await request(app.getHttpServer())
      .post('/api/v1/auth/register')
      .send({
        username: 'khayri',
        email: 'not-an-email',
        password: 'Password123',
        name: 'Khayri',
      })
      .expect(400);

    await request(app.getHttpServer())
      .post('/api/v1/auth/register')
      .send({
        username: 'khayri',
        email: 'khayri@example.com',
        password: 'weakpassword',
        name: 'Khayri',
      })
      .expect(400);

    const res = await request(app.getHttpServer())
      .post('/api/v1/auth/register')
      .send({
        username: 'khayri',
        email: 'Khayri@Example.com',
        password: 'Password123',
        name: 'Khayri Ramzy',
      })
      .expect(201);

    expect(res.body.accessToken).toEqual(expect.any(String));
    expect(res.body.refreshToken).toEqual(expect.any(String));
    expect(res.body.user.email).toBe('khayri@example.com');
    expect(res.body.user.passwordHash).toBeUndefined();
    expect(res.body.user.refreshTokenHash).toBeUndefined();
  });

  it('POST /api/v1/auth/register rejects ISO week strings, impossible calendar dates, and future dateOfBirth with 400', async () => {
    await request(app.getHttpServer())
      .post('/api/v1/auth/register')
      .send({
        username: 'dob_week',
        email: 'dobweek@example.com',
        password: 'Password123',
        name: 'DOB Week',
        dateOfBirth: '2026-W05',
      })
      .expect(400);

    await request(app.getHttpServer())
      .post('/api/v1/auth/register')
      .send({
        username: 'dob_rollover',
        email: 'dobrollover@example.com',
        password: 'Password123',
        name: 'DOB Rollover',
        dateOfBirth: '2004-02-31',
      })
      .expect(400);

    await request(app.getHttpServer())
      .post('/api/v1/auth/register')
      .send({
        username: 'dob_future',
        email: 'dobfuture@example.com',
        password: 'Password123',
        name: 'DOB Future',
        dateOfBirth: '2099-01-01',
      })
      .expect(400);
  });

  it('POST /api/v1/auth/login supports uppercase email or username, and POST /refresh + /logout enforce revocation', async () => {
    await request(app.getHttpServer())
      .post('/api/v1/auth/register')
      .send({
        username: 'irene_user',
        email: 'irene@example.com',
        password: 'Password123',
        name: 'Irene',
      })
      .expect(201);

    const loginEmail = await request(app.getHttpServer())
      .post('/api/v1/auth/login')
      .send({ identifier: 'IRENE@EXAMPLE.COM', password: 'Password123' })
      .expect(200);

    expect(loginEmail.body.accessToken).toEqual(expect.any(String));

    await request(app.getHttpServer())
      .post('/api/v1/auth/login')
      .send({ identifier: 'irene_user', password: 'WrongPassword1' })
      .expect(401);

    const refreshed = await request(app.getHttpServer())
      .post('/api/v1/auth/refresh')
      .send({ refreshToken: loginEmail.body.refreshToken })
      .expect(200);

    expect(refreshed.body.accessToken).toEqual(expect.any(String));

    await request(app.getHttpServer())
      .post('/api/v1/auth/logout')
      .set('Authorization', `Bearer ${refreshed.body.accessToken}`)
      .expect(204);

    await request(app.getHttpServer())
      .post('/api/v1/auth/refresh')
      .send({ refreshToken: refreshed.body.refreshToken })
      .expect(401);
  });

  it('enforces global JwtAuthGuard + RolesGuard on Categories endpoints', async () => {
    await request(app.getHttpServer())
      .get('/api/v1/categories')
      .expect(200);

    await request(app.getHttpServer())
      .post('/api/v1/categories')
      .send({ categoryName: 'Shoes' })
      .expect(401);

    const userReg = await request(app.getHttpServer())
      .post('/api/v1/auth/register')
      .send({
        username: 'normal_user',
        email: 'normal@example.com',
        password: 'Password123',
        name: 'Normal User',
      })
      .expect(201);

    await request(app.getHttpServer())
      .post('/api/v1/categories')
      .set('Authorization', `Bearer ${userReg.body.accessToken}`)
      .send({ categoryName: 'Shoes' })
      .expect(403);

    const adminReg = await request(app.getHttpServer())
      .post('/api/v1/auth/register')
      .send({
        username: 'admin_user',
        email: 'admin@example.com',
        password: 'Password123',
        name: 'Admin User',
      })
      .expect(201);

    const adminRecord = usersStore.get(adminReg.body.user.userId)!;
    usersStore.set(adminRecord.userId, { ...adminRecord, role: Role.ADMIN });

    const adminLogin = await request(app.getHttpServer())
      .post('/api/v1/auth/login')
      .send({ identifier: 'admin_user', password: 'Password123' })
      .expect(200);

    await request(app.getHttpServer())
      .post('/api/v1/categories')
      .set('Authorization', `Bearer ${adminLogin.body.accessToken}`)
      .send({ categoryName: 'Shoes' })
      .expect(201);
  });
});
