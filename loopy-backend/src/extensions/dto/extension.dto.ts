import { Transform } from 'class-transformer';
import {
  IsDateString,
  IsIn,
  IsNotEmpty,
  IsString,
  MaxLength,
} from 'class-validator';
import { ExtensionStatus } from '../../common/enums/domain.enum.js';

export class CreateExtensionDto {
  @IsDateString({ strict: true })
  requestedEndDate: string;
}

export class DecideExtensionDto {
  @IsIn([ExtensionStatus.APPROVED, ExtensionStatus.REJECTED])
  decision: ExtensionStatus.APPROVED | ExtensionStatus.REJECTED;
}

export class PayExtensionDto {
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
