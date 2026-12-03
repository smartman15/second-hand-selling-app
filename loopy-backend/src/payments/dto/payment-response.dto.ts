import { Exclude, Expose } from 'class-transformer';
import { IsEnum, IsOptional } from 'class-validator';
import { PaymentStatus } from '../../common/enums/domain.enum.js';
import { toNumber } from '../../common/utils/decimal.util.js';

export class QueryPaymentsDto {
  @IsOptional()
  @IsEnum(PaymentStatus)
  status?: PaymentStatus;
}

export interface PaymentEntityShape {
  paymentId: string;
  orderId: string | null;
  rentalId: string | null;
  rentalExtensionId: string | null;
  penaltyId: string | null;
  userId: string;
  paymentMethod: string;
  paymentAmount: unknown;
  proofUrl: string | null;
  paymentStatus: string;
  verifiedBy: string | null;
  verifiedAt: Date | null;
  createdAt: Date;
}

@Exclude()
export class PaymentResponseDto {
  @Expose()
  paymentId: string;

  @Expose()
  orderId: string | null;

  @Expose()
  rentalId: string | null;

  @Expose()
  rentalExtensionId: string | null;

  @Expose()
  penaltyId: string | null;

  @Expose()
  userId: string;

  @Expose()
  paymentMethod: string;

  @Expose()
  paymentAmount: number;

  @Expose()
  proofUrl: string | null;

  @Expose()
  paymentStatus: string;

  @Expose()
  verifiedBy: string | null;

  @Expose()
  verifiedAt: Date | null;

  @Expose()
  createdAt: Date;

  constructor(partial: Partial<PaymentResponseDto>) {
    Object.assign(this, partial);
  }

  static fromEntity(entity: PaymentEntityShape): PaymentResponseDto {
    return new PaymentResponseDto({
      paymentId: entity.paymentId,
      orderId: entity.orderId,
      rentalId: entity.rentalId,
      rentalExtensionId: entity.rentalExtensionId,
      penaltyId: entity.penaltyId,
      userId: entity.userId,
      paymentMethod: entity.paymentMethod,
      paymentAmount: toNumber(entity.paymentAmount),
      proofUrl: entity.proofUrl,
      paymentStatus: entity.paymentStatus,
      verifiedBy: entity.verifiedBy,
      verifiedAt: entity.verifiedAt,
      createdAt: entity.createdAt,
    });
  }
}
