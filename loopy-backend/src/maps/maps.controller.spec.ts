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

describe('MapsController (HTTP)', () => {
  let app: INestApplication<App>;
  let fetchSpy: ReturnType<typeof vi.spyOn>;
  let usersStore: Map<string, User>;

  beforeAll(() => {
    process.env.JWT_SECRET = 'test-access-secret-for-maps-http';
    process.env.JWT_REFRESH_SECRET = 'test-refresh-secret-for-maps-http';
    process.env.GOOGLE_MAPS_API_KEY = 'test-google-maps-key';
  });

  beforeEach(async () => {
    usersStore = new Map<string, User>();
    fetchSpy = vi.spyOn(globalThis, 'fetch');

    const prismaMock = {
      $connect: vi.fn(),
      $disconnect: vi.fn(),
      user: {
        findUnique: vi.fn(
          async ({ where }: { where: { userId: string } }) =>
            usersStore.get(where.userId) ?? null,
        ),
        findFirst: vi.fn(async () => null),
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
            const created: User = {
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
            usersStore.set(created.userId, created);
            return created;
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
            const current = usersStore.get(where.userId)!;
            const updated = { ...current, ...data };
            usersStore.set(where.userId, updated);
            return updated;
          },
        ),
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
    fetchSpy.mockRestore();
    await app.close();
  });

  it('requires Bearer JWT and proxies Google Places autocomplete when authenticated', async () => {
    await request(app.getHttpServer())
      .get('/api/v1/maps/autocomplete?input=Jakarta')
      .expect(401);

    const registerRes = await request(app.getHttpServer())
      .post('/api/v1/auth/register')
      .send({
        username: 'mapuser1',
        email: 'mapuser1@example.com',
        password: 'Password123',
        name: 'Map User',
      })
      .expect(201);

    const accessToken = registerRes.body.accessToken as string;

    fetchSpy.mockResolvedValue(
      new Response(
        JSON.stringify([
          {
            place_id: 1001,
            osm_type: 'node',
            osm_id: 2002,
            display_name: 'Monas, Central Jakarta',
            lat: '-6.175392',
            lon: '106.827153',
            name: 'Monas',
          },
        ]),
        { status: 200 },
      ),
    );

    const res = await request(app.getHttpServer())
      .get('/api/v1/maps/autocomplete?input=Monas')
      .set('Authorization', `Bearer ${accessToken}`)
      .expect(200);

    expect(res.body).toEqual([
      {
        placeId: 'N2002',
        description: 'Monas, Central Jakarta',
        mainText: 'Monas',
        secondaryText: 'Central Jakarta',
      },
    ]);
  });
});
