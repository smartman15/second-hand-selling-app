import { Exclude, Expose, Type } from 'class-transformer';
import {
  IsBoolean,
  IsNumber,
  IsObject,
  IsPositive,
  IsUUID,
  ValidateIf,
} from 'class-validator';
import { toNumber } from '../../common/utils/decimal.util.js';

export class CreateRefundDto {
  @IsUUID('4')
  cancellationId: string;

  @ValidateIf((_obj, value) => value !== undefined)
  @Type(() => Number)
  @IsNumber({ maxDecimalPlaces: 2 })
  @IsPositive()
  refundAmount?: number;

  @ValidateIf((_obj, value) => value !== null && value !== undefined)
  @IsObject()
  refundDetails?: Record<string, unknown> | null;

  @ValidateIf((_obj, value) => value !== undefined)
  @IsBoolean()
  markCompleted?: boolean;
}

export interface RefundEntityShape {
  refundId: string;
  paymentId: string;
  cancellationId: string;
  refundAmount: unknown;
  refundStatus: string;
  refundDetails: unknown;
  processedAt: Date | null;
}

@Exclude()
export class RefundResponseDto {
  @Expose()
  refundId: string;

  @Expose()
  paymentId: string;

  @Expose()
  cancellationId: string;

  @Expose()
  refundAmount: number;

  @Expose()
  refundStatus: string;

  @Expose()
  refundDetails: unknown;

  @Expose()
  processedAt: Date | null;

  constructor(partial: Partial<RefundResponseDto>) {
    Object.assign(this, partial);
  }

  static fromEntity(entity: RefundEntityShape): RefundResponseDto {
    return new RefundResponseDto({
      refundId: entity.refundId,
      paymentId: entity.paymentId,
      cancellationId: entity.cancellationId,
      refundAmount: toNumber(entity.refundAmount),
      refundStatus: entity.refundStatus,
      refundDetails: entity.refundDetails ?? null,
      processedAt: entity.processedAt,
    });
  }
}
