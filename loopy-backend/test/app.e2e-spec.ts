import request from 'supertest';
import { Role } from '../src/common/enums/role.enum.js';
import {
  BackendTestHarness,
  createInMemoryBackendHarness,
} from './helpers/in-memory-backend.harness.js';

describe('AppController & Module Mounting (e2e)', () => {
  let harness: BackendTestHarness;

  beforeEach(async () => {
    harness = await createInMemoryBackendHarness();
  });

  afterEach(async () => {
    await harness.close();
  });

  it('/api/v1 (GET) returns Hello World!', () => {
    return request(harness.app.getHttpServer())
      .get('/api/v1')
      .expect(200)
      .expect('Hello World!');
  });

  it('/ (GET) without /api/v1 prefix returns 404', () => {
    return request(harness.app.getHttpServer()).get('/').expect(404);
  });

  it('mounts merged modules (items, orders, notifications) under /api/v1 and supports promoteToAdmin', async () => {
    await request(harness.app.getHttpServer()).get('/api/v1/items').expect(200);
    await request(harness.app.getHttpServer())
      .post('/api/v1/orders')
      .expect(401);
    await request(harness.app.getHttpServer())
      .get('/api/v1/notifications')
      .expect(401);

    const reg = await request(harness.app.getHttpServer())
      .post('/api/v1/auth/register')
      .send({
        username: 'smoke_admin',
        email: 'smoke.admin@example.com',
        password: 'Password1!',
        name: 'Smoke Admin',
      })
      .expect(201);

    const userId = reg.body.user.userId as string;
    harness.promoteToAdmin(userId);
    expect(harness.stores.users.get(userId)?.role).toBe(Role.ADMIN);
  });
});
