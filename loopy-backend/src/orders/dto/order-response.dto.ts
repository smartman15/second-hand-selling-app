import { Exclude, Expose } from 'class-transformer';
import { toNullableNumber, toNumber } from '../../common/utils/decimal.util.js';

export interface OrderEntityShape {
  orderId: string;
  itemId: string;
  buyerId: string;
  ownerId: string;
  shippingAddress: string;
  orderPrice: unknown;
  totalPayment: unknown;
  orderStatus: string;
  paymentDeadline: Date;
  meetupAddress?: string | null;
  meetupLatitude?: unknown;
  meetupLongitude?: unknown;
  meetupPlaceId?: string | null;
  meetupStatus?: string;
  meetupAgreedAt?: Date | null;
  meetupDeadline?: Date | null;
  createdAt: Date;
  item?: {
    itemId: string;
    itemName: string;
    condition: string;
    transactionType: string;
  };
}

@Exclude()
export class OrderResponseDto {
  @Expose()
  orderId: string;

  @Expose()
  itemId: string;

  @Expose()
  buyerId: string;

  @Expose()
  ownerId: string;

  @Expose()
  shippingAddress: string;

  @Expose()
  orderPrice: number;

  @Expose()
  totalPayment: number;

  @Expose()
  orderStatus: string;

  @Expose()
  paymentDeadline: Date;

  @Expose()
  meetupAddress: string | null;

  @Expose()
  meetupLatitude: number | null;

  @Expose()
  meetupLongitude: number | null;

  @Expose()
  meetupPlaceId: string | null;

  @Expose()
  meetupStatus: string;

  @Expose()
  meetupAgreedAt: Date | null;

  @Expose()
  meetupDeadline: Date | null;

  @Expose()
  createdAt: Date;

  @Expose()
  item?: {
    itemId: string;
    itemName: string;
    condition: string;
    transactionType: string;
  };

  constructor(partial: Partial<OrderResponseDto>) {
    Object.assign(this, partial);
  }

  static fromEntity(entity: OrderEntityShape): OrderResponseDto {
    return new OrderResponseDto({
      orderId: entity.orderId,
      itemId: entity.itemId,
      buyerId: entity.buyerId,
      ownerId: entity.ownerId,
      shippingAddress: entity.shippingAddress,
      orderPrice: toNumber(entity.orderPrice),
      totalPayment: toNumber(entity.totalPayment),
      orderStatus: entity.orderStatus,
      paymentDeadline: entity.paymentDeadline,
      meetupAddress: entity.meetupAddress ?? null,
      meetupLatitude: toNullableNumber(entity.meetupLatitude),
      meetupLongitude: toNullableNumber(entity.meetupLongitude),
      meetupPlaceId: entity.meetupPlaceId ?? null,
      meetupStatus: entity.meetupStatus ?? 'PENDING',
      meetupAgreedAt: entity.meetupAgreedAt ?? null,
      meetupDeadline: entity.meetupDeadline ?? null,
      createdAt: entity.createdAt,
      ...(entity.item ? { item: entity.item } : {}),
    });
  }
}
