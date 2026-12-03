import { Injectable, NotFoundException } from '@nestjs/common';
import { PrismaService } from '../prisma/prisma.service.js';
import { NotificationResponseDto } from './dto/notification-response.dto.js';

export interface CreateNotificationInput {
  userId: string;
  title: string;
  message: string;
  relatedTransactionId: string;
}

interface NotificationWriter {
  notification: {
    create: PrismaService['notification']['create'];
  };
}

@Injectable()
export class NotificationsService {
  constructor(private readonly prisma: PrismaService) {}

  async createForUser(
    input: CreateNotificationInput,
    tx?: NotificationWriter,
  ): Promise<NotificationResponseDto> {
    const client = tx ?? this.prisma;
    const created = await client.notification.create({
      data: {
        userId: input.userId,
        title: input.title,
        message: input.message,
        relatedTransactionId: input.relatedTransactionId,
      },
    });
    return NotificationResponseDto.fromEntity(created);
  }

  async findAllForUser(
    userId: string,
    unreadOnly = false,
  ): Promise<NotificationResponseDto[]> {
    const notifications = await this.prisma.notification.findMany({
      where: {
        userId,
        ...(unreadOnly ? { isRead: false } : {}),
      },
      orderBy: { createdAt: 'desc' },
    });
    return notifications.map((n) => NotificationResponseDto.fromEntity(n));
  }

  async markAsRead(
    userId: string,
    notificationId: string,
  ): Promise<NotificationResponseDto> {
    const existing = await this.prisma.notification.findFirst({
      where: { notificationId, userId },
    });
    if (!existing) {
      throw new NotFoundException('Notification not found');
    }

    const updated = await this.prisma.notification.update({
      where: { notificationId },
      data: { isRead: true },
    });
    return NotificationResponseDto.fromEntity(updated);
  }

  async markAllAsRead(userId: string): Promise<{ updatedCount: number }> {
    const result = await this.prisma.notification.updateMany({
      where: { userId, isRead: false },
      data: { isRead: true },
    });
    return { updatedCount: result.count };
  }
}
