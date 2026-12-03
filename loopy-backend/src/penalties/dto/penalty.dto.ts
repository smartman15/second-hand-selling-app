import { Exclude, Expose, Type } from 'class-transformer';
import { Transform } from 'class-transformer';
import { IsNotEmpty, IsString, IsUUID, MaxLength, ValidateIf } from 'class-validator';
import { toNumber } from '../../common/utils/decimal.util.js';

export class PayPenaltyDto {
  @ValidateIf((_obj, value) => value !== undefined)
  @IsUUID('4')
  penaltyId?: string;

  @Transform(({ value }: { value: unknown }) =>
    typeof value === 'string' ? value.trim() : value,
  )
  @IsString()
  @IsNotEmpty()
  @MaxLength(50)
  paymentMethod: string;

  @Transform(({ value }: { value: unknown }) =>
    typeof value === 'string' ? value.trim() : value,
  )
  @IsString()
  @IsNotEmpty()
  @MaxLength(2000)
  proofUrl: string;
}

export interface PenaltyEntityShape {
  penaltyId: string;
  rentalId: string;
  lateHours: number;
  penaltyPercentage: unknown;
  penaltyAmount: unknown;
  paymentStatus: string;
  paidAt: Date | null;
}

@Exclude()
export class PenaltyResponseDto {
  @Expose()
  penaltyId: string;

  @Expose()
  rentalId: string;

  @Expose()
  lateHours: number;

  @Expose()
  penaltyPercentage: number;

  @Expose()
  penaltyAmount: number;

  @Expose()
  paymentStatus: string;

  @Expose()
  paidAt: Date | null;

  constructor(partial: Partial<PenaltyResponseDto>) {
    Object.assign(this, partial);
  }

  static fromEntity(entity: PenaltyEntityShape): PenaltyResponseDto {
    return new PenaltyResponseDto({
      penaltyId: entity.penaltyId,
      rentalId: entity.rentalId,
      lateHours: entity.lateHours,
      penaltyPercentage: toNumber(entity.penaltyPercentage),
      penaltyAmount: toNumber(entity.penaltyAmount),
      paymentStatus: entity.paymentStatus,
      paidAt: entity.paidAt,
    });
  }
}

@Exclude()
export class RentalPenaltySummaryDto {
  @Expose()
  rentalId: string;

  @Expose()
  rentalStatus: string;

  @Expose()
  isCurrentlyOverdue: boolean;

  @Expose()
  estimatedLateHours: number;

  @Expose()
  estimatedPenaltyAmount: number;

  @Expose()
  totalUnpaidAmount: number;

  @Expose()
  @Type(() => PenaltyResponseDto)
  penalties: PenaltyResponseDto[];

  constructor(partial: Partial<RentalPenaltySummaryDto>) {
    Object.assign(this, partial);
  }
}
