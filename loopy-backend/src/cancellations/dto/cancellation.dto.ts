import { Exclude, Expose, Transform } from 'class-transformer';
import {
  IsIn,
  IsNotEmpty,
  IsString,
  IsUUID,
  MaxLength,
  MinLength,
  ValidateIf,
} from 'class-validator';
import { CancellationRequestStatus } from '../../common/enums/domain.enum.js';

export class CreateCancellationDto {
  @ValidateIf((_obj, value) => value !== undefined)
  @IsUUID('4')
  orderId?: string;

  @ValidateIf((_obj, value) => value !== undefined)
  @IsUUID('4')
  rentalId?: string;

  @Transform(({ value }: { value: unknown }) =>
    typeof value === 'string' ? value.trim() : value,
  )
  @IsString()
  @IsNotEmpty()
  @MinLength(5)
  @MaxLength(1000)
  cancellationReason: string;
}

export class DecideCancellationDto {
  @IsIn([
    CancellationRequestStatus.APPROVED,
    CancellationRequestStatus.REJECTED,
  ])
  decision:
    | CancellationRequestStatus.APPROVED
    | CancellationRequestStatus.REJECTED;
}

export interface CancellationEntityShape {
  cancellationId: string;
  orderId: string | null;
  rentalId: string | null;
  userId: string;
  cancellationReason: string;
  requestStatus: string;
  createdAt: Date;
}

@Exclude()
export class CancellationResponseDto {
  @Expose()
  cancellationId: string;

  @Expose()
  orderId: string | null;

  @Expose()
  rentalId: string | null;

  @Expose()
  userId: string;

  @Expose()
  cancellationReason: string;

  @Expose()
  requestStatus: string;

  @Expose()
  createdAt: Date;

  constructor(partial: Partial<CancellationResponseDto>) {
    Object.assign(this, partial);
  }

  static fromEntity(
    entity: CancellationEntityShape,
  ): CancellationResponseDto {
    return new CancellationResponseDto({
      cancellationId: entity.cancellationId,
      orderId: entity.orderId,
      rentalId: entity.rentalId,
      userId: entity.userId,
      cancellationReason: entity.cancellationReason,
      requestStatus: entity.requestStatus,
      createdAt: entity.createdAt,
    });
  }
}
