import { randomUUID } from 'node:crypto';
import { INestApplication } from '@nestjs/common';
import { Test, TestingModule } from '@nestjs/testing';
import request from 'supertest';
import { App } from 'supertest/types';
import { AppModule } from '../app.module.js';
import { Role } from '../common/enums/role.enum.js';
import { setupApp } from '../common/setup-app.js';
import type { User } from '../generated/prisma/client.js';
import { PrismaService } from '../prisma/prisma.service.js';
import { UsersController } from './users.controller.js';

describe('UsersController (HTTP)', () => {
  let app: INestApplication<App>;
  let usersStore: Map<string, User>;

  beforeAll(() => {
    process.env.JWT_SECRET = 'test-access-secret-for-users-http';
    process.env.JWT_REFRESH_SECRET = 'test-refresh-secret-for-users-http';
  });

  beforeEach(async () => {
    usersStore = new Map<string, User>();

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
                return (
                  u.email.toLowerCase() ===
                  (where.email as { equals: string }).equals.toLowerCase()
                );
              }
              if ('username' in where) {
                return (
                  u.username.toLowerCase() ===
                  (where.username as { equals: string }).equals.toLowerCase()
                );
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
              createdAt: new Date('2026-12-01T00:00:00.000Z'),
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
            const existing = usersStore.get(where.userId)!;
            const updated: User = { ...existing, ...data };
            usersStore.set(where.userId, updated);
            return updated;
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

    expect(moduleFixture.get(UsersController)).toBeDefined();

    app = moduleFixture.createNestApplication();
    setupApp(app);
    await app.init();
  });

  afterEach(async () => {
    if (app) {
      await app.close();
    }
  });

  it('GET /api/v1/users/me rejects missing or refresh token with 401 and returns own profile with access token', async () => {
    const reg = await request(app.getHttpServer())
      .post('/api/v1/auth/register')
      .send({
        username: 'keira_user',
        email: 'keira@example.com',
        password: 'Password123',
        name: 'Keira Najmi',
      })
      .expect(201);

    await request(app.getHttpServer()).get('/api/v1/users/me').expect(401);

    await request(app.getHttpServer())
      .get('/api/v1/users/me')
      .set('Authorization', `Bearer ${reg.body.refreshToken}`)
      .expect(401);

    const meRes = await request(app.getHttpServer())
      .get('/api/v1/users/me')
      .set('Authorization', `Bearer ${reg.body.accessToken}`)
      .expect(200);

    expect(meRes.body).toMatchObject({
      userId: reg.body.user.userId,
      username: 'keira_user',
      email: 'keira@example.com',
      name: 'Keira Najmi',
      role: 'USER',
    });
    expect(meRes.body.passwordHash).toBeUndefined();
    expect(meRes.body.refreshTokenHash).toBeUndefined();
  });

  it('GET /api/v1/users/:id is public and omits email, dateOfBirth, role, passwordHash, and refreshTokenHash', async () => {
    const reg = await request(app.getHttpServer())
      .post('/api/v1/auth/register')
      .send({
        username: 'michelle_seller',
        email: 'michelle@example.com',
        password: 'Password123',
        name: 'Michelle Seller',
        dateOfBirth: '2004-03-10',
      })
      .expect(201);

    const pubRes = await request(app.getHttpServer())
      .get(`/api/v1/users/${reg.body.user.userId}`)
      .expect(200);

    expect(pubRes.body).toEqual({
      userId: reg.body.user.userId,
      username: 'michelle_seller',
      name: 'Michelle Seller',
      createdAt: '2026-12-01T00:00:00.000Z',
    });
    expect(pubRes.body.email).toBeUndefined();
    expect(pubRes.body.dateOfBirth).toBeUndefined();
    expect(pubRes.body.role).toBeUndefined();
    expect(pubRes.body.passwordHash).toBeUndefined();
    expect(pubRes.body.refreshTokenHash).toBeUndefined();
  });

  it('PATCH /api/v1/users/me updates profile and PATCH /api/v1/users/me/password invalidates refresh tokens', async () => {
    const reg = await request(app.getHttpServer())
      .post('/api/v1/auth/register')
      .send({
        username: 'syakira_user',
        email: 'syakira@example.com',
        password: 'Password123',
        name: 'Syakira',
      })
      .expect(201);

    const updated = await request(app.getHttpServer())
      .patch('/api/v1/users/me')
      .set('Authorization', `Bearer ${reg.body.accessToken}`)
      .send({ name: 'Syakira Putri' })
      .expect(200);

    expect(updated.body.name).toBe('Syakira Putri');

    await request(app.getHttpServer())
      .patch('/api/v1/users/me/password')
      .set('Authorization', `Bearer ${reg.body.accessToken}`)
      .send({
        currentPassword: 'Password123',
        newPassword: 'NewPassword456',
      })
      .expect(204);

    // Refresh token issued before password change is revoked
    await request(app.getHttpServer())
      .post('/api/v1/auth/refresh')
      .send({ refreshToken: reg.body.refreshToken })
      .expect(401);

    // Can log in with new password
    await request(app.getHttpServer())
      .post('/api/v1/auth/login')
      .send({ identifier: 'syakira_user', password: 'NewPassword456' })
      .expect(200);
  });

  it('PATCH /api/v1/users/me rejects explicit null on non-nullable fields and invalid/future dateOfBirth with 400', async () => {
    const reg = await request(app.getHttpServer())
      .post('/api/v1/auth/register')
      .send({
        username: 'nullcheck_user',
        email: 'nullcheck@example.com',
        password: 'Password123',
        name: 'Null Check',
        dateOfBirth: '2004-05-15',
      })
      .expect(201);

    const token = reg.body.accessToken as string;

    await request(app.getHttpServer())
      .patch('/api/v1/users/me')
      .set('Authorization', `Bearer ${token}`)
      .send({ name: null })
      .expect(400);

    await request(app.getHttpServer())
      .patch('/api/v1/users/me')
      .set('Authorization', `Bearer ${token}`)
      .send({ email: null })
      .expect(400);

    await request(app.getHttpServer())
      .patch('/api/v1/users/me')
      .set('Authorization', `Bearer ${token}`)
      .send({ username: null })
      .expect(400);

    await request(app.getHttpServer())
      .patch('/api/v1/users/me')
      .set('Authorization', `Bearer ${token}`)
      .send({ dateOfBirth: '2004-02-31' })
      .expect(400);

    await request(app.getHttpServer())
      .patch('/api/v1/users/me')
      .set('Authorization', `Bearer ${token}`)
      .send({ dateOfBirth: '2099-01-01' })
      .expect(400);

    // Nullable dateOfBirth can still be cleared with null
    const cleared = await request(app.getHttpServer())
      .patch('/api/v1/users/me')
      .set('Authorization', `Bearer ${token}`)
      .send({ dateOfBirth: null })
      .expect(200);

    expect(cleared.body.dateOfBirth).toBeNull();
  });
});
