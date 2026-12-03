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
import { AddressesController } from './addresses.controller.js';

interface StoredAddress {
  addressId: string;
  userId: string;
  addressValue: string;
  latitude: number | null;
  longitude: number | null;
  placeId: string | null;
  isDefault: boolean;
}

describe('AddressesController (HTTP)', () => {
  let app: INestApplication<App>;
  let usersStore: Map<string, User>;
  let addressesStore: Map<string, StoredAddress>;

  beforeAll(() => {
    process.env.JWT_SECRET = 'test-access-secret-for-addresses-http';
    process.env.JWT_REFRESH_SECRET = 'test-refresh-secret-for-addresses-http';
  });

  beforeEach(async () => {
    usersStore = new Map<string, User>();
    addressesStore = new Map<string, StoredAddress>();

    const addressRepoMock = {
      findMany: vi.fn(
        async ({ where }: { where: { userId: string } }) =>
          [...addressesStore.values()]
            .filter((a) => a.userId === where.userId)
            .sort((a, b) =>
              a.isDefault === b.isDefault
                ? a.addressId.localeCompare(b.addressId)
                : a.isDefault
                  ? -1
                  : 1,
            ),
      ),
      findFirst: vi.fn(
        async ({
          where,
        }: {
          where: { addressId?: string; userId: string };
        }) => {
          const matches = [...addressesStore.values()]
            .filter(
              (a) =>
                a.userId === where.userId &&
                (where.addressId === undefined ||
                  a.addressId === where.addressId),
            )
            .sort((a, b) => a.addressId.localeCompare(b.addressId));
          return matches[0] ?? null;
        },
      ),
      count: vi.fn(
        async ({ where }: { where: { userId: string } }) =>
          [...addressesStore.values()].filter((a) => a.userId === where.userId)
            .length,
      ),
      create: vi.fn(
        async ({
          data,
        }: {
          data: Omit<StoredAddress, 'addressId'>;
        }) => {
          const created: StoredAddress = {
            addressId: randomUUID(),
            ...data,
          };
          addressesStore.set(created.addressId, created);
          return created;
        },
      ),
      update: vi.fn(
        async ({
          where,
          data,
        }: {
          where: { addressId: string };
          data: Partial<StoredAddress>;
        }) => {
          const current = addressesStore.get(where.addressId)!;
          const updated: StoredAddress = { ...current, ...data };
          addressesStore.set(where.addressId, updated);
          return updated;
        },
      ),
      updateMany: vi.fn(
        async ({
          where,
          data,
        }: {
          where: { userId: string; isDefault?: boolean };
          data: Partial<StoredAddress>;
        }) => {
          let count = 0;
          for (const [id, addr] of addressesStore.entries()) {
            if (
              addr.userId === where.userId &&
              (where.isDefault === undefined ||
                addr.isDefault === where.isDefault)
            ) {
              addressesStore.set(id, { ...addr, ...data });
              count++;
            }
          }
          return { count };
        },
      ),
      delete: vi.fn(async ({ where }: { where: { addressId: string } }) => {
        const current = addressesStore.get(where.addressId)!;
        addressesStore.delete(where.addressId);
        return current;
      }),
    };

    const executeRawMock = vi.fn().mockResolvedValue(1);
    const prismaMock = {
      $connect: vi.fn(),
      $disconnect: vi.fn(),
      $executeRaw: executeRawMock,
      $transaction: vi.fn(
        async (
          cb: (tx: {
            address: typeof addressRepoMock;
            $executeRaw: typeof executeRawMock;
          }) => unknown,
        ) => cb({ address: addressRepoMock, $executeRaw: executeRawMock }),
      ),
      address: addressRepoMock,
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
            };
          }) => {
            const user: User = {
              userId: randomUUID(),
              username: data.username,
              email: data.email,
              passwordHash: data.passwordHash,
              name: data.name,
              dateOfBirth: null,
              role: Role.USER,
              refreshTokenHash: null,
              createdAt: new Date(),
            };
            usersStore.set(user.userId, user);
            return user;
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

    expect(moduleFixture.get(AddressesController)).toBeDefined();

    app = moduleFixture.createNestApplication();
    setupApp(app);
    await app.init();
  });

  afterEach(async () => {
    if (app) {
      await app.close();
    }
  });

  it('rejects unauthenticated requests and validates coordinate bounds & pairing', async () => {
    await request(app.getHttpServer())
      .get('/api/v1/users/me/addresses')
      .expect(401);

    const regA = await request(app.getHttpServer())
      .post('/api/v1/auth/register')
      .send({
        username: 'user_addr_a',
        email: 'addra@example.com',
        password: 'Password123',
        name: 'User A',
      })
      .expect(201);

    const tokenA = regA.body.accessToken as string;

    await request(app.getHttpServer())
      .post('/api/v1/users/me/addresses')
      .set('Authorization', `Bearer ${tokenA}`)
      .send({ addressValue: 'abc' })
      .expect(400);

    await request(app.getHttpServer())
      .post('/api/v1/users/me/addresses')
      .set('Authorization', `Bearer ${tokenA}`)
      .send({
        addressValue: 'Jl. Kebon Jeruk Raya No. 27',
        latitude: 95,
        longitude: 106.78,
      })
      .expect(400);

    await request(app.getHttpServer())
      .post('/api/v1/users/me/addresses')
      .set('Authorization', `Bearer ${tokenA}`)
      .send({
        addressValue: 'Jl. Kebon Jeruk Raya No. 27',
        latitude: -6.2,
      })
      .expect(400);
  });

  it('manages CRUD, primary selection, IDOR isolation, and primary promotion on delete', async () => {
    const regA = await request(app.getHttpServer())
      .post('/api/v1/auth/register')
      .send({
        username: 'owner_a',
        email: 'ownera@example.com',
        password: 'Password123',
        name: 'Owner A',
      })
      .expect(201);
    const tokenA = regA.body.accessToken as string;

    const regB = await request(app.getHttpServer())
      .post('/api/v1/auth/register')
      .send({
        username: 'owner_b',
        email: 'ownerb@example.com',
        password: 'Password123',
        name: 'Owner B',
      })
      .expect(201);
    const tokenB = regB.body.accessToken as string;

    // 1. First address becomes primary automatically
    const addr1Res = await request(app.getHttpServer())
      .post('/api/v1/users/me/addresses')
      .set('Authorization', `Bearer ${tokenA}`)
      .send({
        addressValue: 'Kost Anggrek No. 10, Kemanggisan',
        latitude: -6.2019,
        longitude: 106.7816,
        isDefault: false,
      })
      .expect(201);

    expect(addr1Res.body.isDefault).toBe(true);
    expect(addr1Res.body.latitude).toBe(-6.2019);
    const addr1Id = addr1Res.body.addressId as string;

    // 2. Second address added with isDefault: false stays non-primary
    const addr2Res = await request(app.getHttpServer())
      .post('/api/v1/users/me/addresses')
      .set('Authorization', `Bearer ${tokenA}`)
      .send({
        addressValue: 'Kost Syahdan No. 5, Kemanggisan',
        isDefault: false,
      })
      .expect(201);

    expect(addr2Res.body.isDefault).toBe(false);
    const addr2Id = addr2Res.body.addressId as string;

    // 3. Switch primary to second address via PATCH :addressId/default
    const defaultRes = await request(app.getHttpServer())
      .patch(`/api/v1/users/me/addresses/${addr2Id}/default`)
      .set('Authorization', `Bearer ${tokenA}`)
      .expect(200);

    expect(defaultRes.body.isDefault).toBe(true);

    // 4. Attempting to unset isDefault=false on current primary returns 400
    await request(app.getHttpServer())
      .patch(`/api/v1/users/me/addresses/${addr2Id}`)
      .set('Authorization', `Bearer ${tokenA}`)
      .send({ isDefault: false })
      .expect(400);

    // 4b. Explicit null on non-nullable PATCH fields (addressValue, isDefault) returns 400
    await request(app.getHttpServer())
      .patch(`/api/v1/users/me/addresses/${addr2Id}`)
      .set('Authorization', `Bearer ${tokenA}`)
      .send({ addressValue: null })
      .expect(400);

    await request(app.getHttpServer())
      .patch(`/api/v1/users/me/addresses/${addr2Id}`)
      .set('Authorization', `Bearer ${tokenA}`)
      .send({ isDefault: null })
      .expect(400);

    // 5. User B gets 404 on GET, PATCH, PATCH /default, and DELETE of User A's address
    await request(app.getHttpServer())
      .get(`/api/v1/users/me/addresses/${addr2Id}`)
      .set('Authorization', `Bearer ${tokenB}`)
      .expect(404);

    await request(app.getHttpServer())
      .patch(`/api/v1/users/me/addresses/${addr2Id}`)
      .set('Authorization', `Bearer ${tokenB}`)
      .send({ addressValue: 'Hijacked Address Text' })
      .expect(404);

    await request(app.getHttpServer())
      .patch(`/api/v1/users/me/addresses/${addr1Id}/default`)
      .set('Authorization', `Bearer ${tokenB}`)
      .expect(404);

    await request(app.getHttpServer())
      .delete(`/api/v1/users/me/addresses/${addr2Id}`)
      .set('Authorization', `Bearer ${tokenB}`)
      .expect(404);

    // 6. User A deletes active primary (addr2Id) -> addr1Id is promoted back to primary
    await request(app.getHttpServer())
      .delete(`/api/v1/users/me/addresses/${addr2Id}`)
      .set('Authorization', `Bearer ${tokenA}`)
      .expect(204);

    const listRes = await request(app.getHttpServer())
      .get('/api/v1/users/me/addresses')
      .set('Authorization', `Bearer ${tokenA}`)
      .expect(200);

    expect(listRes.body).toHaveLength(1);
    expect(listRes.body[0].addressId).toBe(addr1Id);
    expect(listRes.body[0].isDefault).toBe(true);
  });
});
