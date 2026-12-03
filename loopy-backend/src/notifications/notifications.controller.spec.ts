import {
  CanActivate,
  ExecutionContext,
  INestApplication,
  NotFoundException,
  UnauthorizedException,
} from '@nestjs/common';
import { APP_GUARD } from '@nestjs/core';
import { Test, TestingModule } from '@nestjs/testing';
import request from 'supertest';
import { App } from 'supertest/types';
import { Role } from '../common/enums/role.enum.js';
import { setupApp } from '../common/setup-app.js';
import { NotificationResponseDto } from './dto/notification-response.dto.js';
import { NotificationsController } from './notifications.controller.js';
import { NotificationsService } from './notifications.service.js';

class TestAuthGuard implements CanActivate {
  canActivate(context: ExecutionContext): boolean {
    const req = context.switchToHttp().getRequest<{ user?: unknown }>();
    if (!req.user) {
      throw new UnauthorizedException();
    }
    return true;
  }
}

describe('NotificationsController (HTTP)', () => {
  let app: INestApplication<App>;
  let service: {
    findAllForUser: ReturnType<typeof vi.fn>;
    markAllAsRead: ReturnType<typeof vi.fn>;
    markAsRead: ReturnType<typeof vi.fn>;
  };

  const userAId = '11111111-1111-4111-8111-111111111111';
  const userBId = '22222222-2222-4222-8222-222222222222';
  const notificationId = '33333333-3333-4333-8333-333333333333';
  const txId = '44444444-4444-4444-8444-444444444444';

  beforeEach(async () => {
    service = {
      findAllForUser: vi.fn(),
      markAllAsRead: vi.fn(),
      markAsRead: vi.fn(),
    };

    const module: TestingModule = await Test.createTestingModule({
      controllers: [NotificationsController],
      providers: [
        { provide: NotificationsService, useValue: service },
        { provide: APP_GUARD, useClass: TestAuthGuard },
      ],
    }).compile();

    app = module.createNestApplication();
    app.use(
      (
        req: {
          headers: Record<string, string | undefined>;
          user?: { userId: string; email: string; role: Role };
        },
        _res: unknown,
        next: () => void,
      ) => {
        const testUserId = req.headers['x-test-user-id'];
        if (testUserId) {
          req.user = {
            userId: testUserId,
            email: `${testUserId}@example.com`,
            role: Role.USER,
          };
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

  it('GET /api/v1/notifications returns 401 without JWT', async () => {
    await request(app.getHttpServer())
      .get('/api/v1/notifications')
      .expect(401);
  });

  it('GET /api/v1/notifications supports default, unreadOnly=true, and rejects invalid boolean with 400', async () => {
    const dto = NotificationResponseDto.fromEntity({
      notificationId,
      userId: userAId,
      title: 'Payment Verified',
      message: 'Your payment has been verified.',
      relatedTransactionId: txId,
      isRead: false,
      createdAt: new Date('2026-12-03T10:00:00.000Z'),
    });
    service.findAllForUser.mockResolvedValue([dto]);

    const resAll = await request(app.getHttpServer())
      .get('/api/v1/notifications')
      .set('x-test-user-id', userAId)
      .expect(200);

    expect(service.findAllForUser).toHaveBeenLastCalledWith(userAId, false);
    expect(resAll.body).toHaveLength(1);
    expect(resAll.body[0].notificationId).toBe(notificationId);

    await request(app.getHttpServer())
      .get('/api/v1/notifications?unreadOnly=true')
      .set('x-test-user-id', userAId)
      .expect(200);

    expect(service.findAllForUser).toHaveBeenLastCalledWith(userAId, true);

    await request(app.getHttpServer())
      .get('/api/v1/notifications?unreadOnly=invalid')
      .set('x-test-user-id', userAId)
      .expect(400);
  });

  it('PATCH /api/v1/notifications/read-all routes to markAllAsRead and is not shadowed by :notificationId/read', async () => {
    service.markAllAsRead.mockResolvedValue({ updatedCount: 2 });

    const res = await request(app.getHttpServer())
      .patch('/api/v1/notifications/read-all')
      .set('x-test-user-id', userAId)
      .expect(200);

    expect(service.markAllAsRead).toHaveBeenCalledWith(userAId);
    expect(service.markAsRead).not.toHaveBeenCalled();
    expect(res.body).toEqual({ updatedCount: 2 });
  });

  it('PATCH /api/v1/notifications/:notificationId/read returns 404 when User B targets User A notification', async () => {
    service.markAsRead.mockRejectedValue(
      new NotFoundException('Notification not found'),
    );

    await request(app.getHttpServer())
      .patch(`/api/v1/notifications/${notificationId}/read`)
      .set('x-test-user-id', userBId)
      .expect(404);

    expect(service.markAsRead).toHaveBeenCalledWith(userBId, notificationId);
  });
});
