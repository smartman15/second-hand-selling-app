import { Exclude, Expose } from 'class-transformer';

export interface NotificationEntityShape {
  notificationId: string;
  userId: string;
  title: string;
  message: string;
  relatedTransactionId: string;
  isRead: boolean;
  createdAt: Date;
}

@Exclude()
export class NotificationResponseDto {
  @Expose()
  notificationId: string;

  @Expose()
  userId: string;

  @Expose()
  title: string;

  @Expose()
  message: string;

  @Expose()
  relatedTransactionId: string;

  @Expose()
  isRead: boolean;

  @Expose()
  createdAt: Date;

  constructor(partial: Partial<NotificationResponseDto>) {
    Object.assign(this, partial);
  }

  static fromEntity(
    entity: NotificationEntityShape,
  ): NotificationResponseDto {
    return new NotificationResponseDto({
      notificationId: entity.notificationId,
      userId: entity.userId,
      title: entity.title,
      message: entity.message,
      relatedTransactionId: entity.relatedTransactionId,
      isRead: entity.isRead,
      createdAt: entity.createdAt,
    });
  }
}
