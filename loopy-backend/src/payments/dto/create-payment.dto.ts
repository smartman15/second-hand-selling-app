import { Transform, Type } from 'class-transformer';
import {
  IsNotEmpty,
  IsNumber,
  IsPositive,
  IsString,
  IsUUID,
  MaxLength,
  ValidateIf,
} from 'class-validator';

export class CreatePaymentDto {
  @ValidateIf((_obj, value) => value !== undefined)
  @IsUUID('4')
  orderId?: string;

  @ValidateIf((_obj, value) => value !== undefined)
  @IsUUID('4')
  rentalId?: string;

  @ValidateIf((_obj, value) => value !== undefined)
  @IsUUID('4')
  rentalExtensionId?: string;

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

  @Type(() => Number)
  @IsNumber({ maxDecimalPlaces: 2 })
  @IsPositive()
  paymentAmount: number;

  @Transform(({ value }: { value: unknown }) =>
    typeof value === 'string' ? value.trim() : value,
  )
  @IsString()
  @IsNotEmpty()
  @MaxLength(2000)
  proofUrl: string;
}

export class RejectPaymentDto {
  @ValidateIf((_obj, value) => value !== undefined)
  @Transform(({ value }: { value: unknown }) =>
    typeof value === 'string' ? value.trim() : value,
  )
  @IsString()
  @MaxLength(500)
  reason?: string;
}
