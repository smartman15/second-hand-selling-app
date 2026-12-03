import { NotFoundException } from '@nestjs/common';
import { PrismaService } from '../prisma/prisma.service.js';
import { NotificationsService } from './notifications.service.js';

describe('NotificationsService', () => {
  const userId = '11111111-1111-4111-8111-111111111111';
  const notificationId = '22222222-2222-4222-8222-222222222222';
  const txId = '33333333-3333-4333-8333-333333333333';

  let prisma: {
    notification: {
      create: ReturnType<typeof vi.fn>;
      findMany: ReturnType<typeof vi.fn>;
      findFirst: ReturnType<typeof vi.fn>;
      update: ReturnType<typeof vi.fn>;
      updateMany: ReturnType<typeof vi.fn>;
    };
  };
  let service: NotificationsService;

  const sampleEntity = {
    notificationId,
    userId,
    title: 'Order Created',
    message: 'Your order is ready for payment.',
    relatedTransactionId: txId,
    isRead: false,
    createdAt: new Date('2026-12-03T10:00:00.000Z'),
  };

  beforeEach(() => {
    prisma = {
      notification: {
        create: vi.fn(),
        findMany: vi.fn(),
        findFirst: vi.fn(),
        update: vi.fn(),
        updateMany: vi.fn(),
      },
    };
    service = new NotificationsService(prisma as unknown as PrismaService);
  });

  it('createForUser uses default prisma client when no tx client is provided', async () => {
    prisma.notification.create.mockResolvedValue(sampleEntity);

    const result = await service.createForUser({
      userId,
      title: sampleEntity.title,
      message: sampleEntity.message,
      relatedTransactionId: txId,
    });

    expect(prisma.notification.create).toHaveBeenCalledWith({
      data: {
        userId,
        title: sampleEntity.title,
        message: sampleEntity.message,
        relatedTransactionId: txId,
      },
    });
    expect(result.notificationId).toBe(notificationId);
    expect(result.isRead).toBe(false);
  });

  it('createForUser uses provided transactional tx client when passed', async () => {
    const txClient = {
      notification: {
        create: vi.fn().mockResolvedValue(sampleEntity),
      },
    };

    const result = await service.createForUser(
      {
        userId,
        title: sampleEntity.title,
        message: sampleEntity.message,
        relatedTransactionId: txId,
      },
      txClient as unknown as Parameters<NotificationsService['createForUser']>[1],
    );

    expect(txClient.notification.create).toHaveBeenCalledTimes(1);
    expect(prisma.notification.create).not.toHaveBeenCalled();
    expect(result.userId).toBe(userId);
  });

  it('findAllForUser supports unreadOnly=false and unreadOnly=true', async () => {
    prisma.notification.findMany.mockResolvedValue([sampleEntity]);

    const all = await service.findAllForUser(userId, false);
    expect(all).toHaveLength(1);
    expect(prisma.notification.findMany).toHaveBeenLastCalledWith({
      where: { userId },
      orderBy: { createdAt: 'desc' },
    });

    const unread = await service.findAllForUser(userId, true);
    expect(unread).toHaveLength(1);
    expect(prisma.notification.findMany).toHaveBeenLastCalledWith({
      where: { userId, isRead: false },
      orderBy: { createdAt: 'desc' },
    });
  });

  it('markAsRead throws NotFoundException when notification is missing or belongs to another user', async () => {
    prisma.notification.findFirst.mockResolvedValue(null);

    await expect(service.markAsRead(userId, notificationId)).rejects.toThrow(
      NotFoundException,
    );
    expect(prisma.notification.update).not.toHaveBeenCalled();
  });

  it('markAsRead marks owned notification as read and returns DTO', async () => {
    prisma.notification.findFirst.mockResolvedValue(sampleEntity);
    prisma.notification.update.mockResolvedValue({
      ...sampleEntity,
      isRead: true,
    });

    const result = await service.markAsRead(userId, notificationId);

    expect(prisma.notification.update).toHaveBeenCalledWith({
      where: { notificationId },
      data: { isRead: true },
    });
    expect(result.isRead).toBe(true);
  });

  it('markAllAsRead updates unread notifications and returns updatedCount', async () => {
    prisma.notification.updateMany.mockResolvedValue({ count: 3 });

    const result = await service.markAllAsRead(userId);

    expect(prisma.notification.updateMany).toHaveBeenCalledWith({
      where: { userId, isRead: false },
      data: { isRead: true },
    });
    expect(result).toEqual({ updatedCount: 3 });
  });
});
