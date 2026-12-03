import { Exclude, Expose } from 'class-transformer';
import { toNullableNumber, toNumber } from '../../common/utils/decimal.util.js';

export interface RentalEntityShape {
  rentalId: string;
  itemId: string;
  renterId: string;
  ownerId: string;
  startDate: Date;
  endDate: Date;
  rentalPrice: unknown;
  totalPayment: unknown;
  shippingAddress: string;
  rentalStatus: string;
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
export class RentalResponseDto {
  @Expose()
  rentalId: string;

  @Expose()
  itemId: string;

  @Expose()
  renterId: string;

  @Expose()
  ownerId: string;

  @Expose()
  startDate: Date;

  @Expose()
  endDate: Date;

  @Expose()
  rentalPrice: number;

  @Expose()
  totalPayment: number;

  @Expose()
  shippingAddress: string;

  @Expose()
  rentalStatus: string;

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

  constructor(partial: Partial<RentalResponseDto>) {
    Object.assign(this, partial);
  }

  static fromEntity(entity: RentalEntityShape): RentalResponseDto {
    return new RentalResponseDto({
      rentalId: entity.rentalId,
      itemId: entity.itemId,
      renterId: entity.renterId,
      ownerId: entity.ownerId,
      startDate: entity.startDate,
      endDate: entity.endDate,
      rentalPrice: toNumber(entity.rentalPrice),
      totalPayment: toNumber(entity.totalPayment),
      shippingAddress: entity.shippingAddress,
      rentalStatus: entity.rentalStatus,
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

@Exclude()
export class RentalAvailabilityResponseDto {
  @Expose()
  itemId: string;

  @Expose()
  available: boolean;

  @Expose()
  startDate: Date;

  @Expose()
  endDate: Date;

  @Expose()
  days: number;

  @Expose()
  dailyRate: number;

  @Expose()
  estimatedRentalPrice: number;

  @Expose()
  conflictingPeriods: Array<{
    rentalId: string;
    startDate: Date;
    endDate: Date;
    rentalStatus: string;
  }>;

  constructor(partial: Partial<RentalAvailabilityResponseDto>) {
    Object.assign(this, partial);
  }
}
