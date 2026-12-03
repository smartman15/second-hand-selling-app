import { Transform, Type } from 'class-transformer';
import {
  IsString,
  IsUUID,
  MaxLength,
  MinLength,
  ValidateIf,
  ValidateNested,
} from 'class-validator';
import { ProposeMeetupDto } from '../../meetup/dto/meetup.dto.js';

export class CreateOrderDto {
  @IsUUID('4')
  itemId: string;

  @ValidateIf((_obj, value) => value !== undefined)
  @IsUUID('4')
  addressId?: string;

  @ValidateIf((_obj, value) => value !== undefined)
  @Transform(({ value }: { value: unknown }) =>
    typeof value === 'string' ? value.trim() : value,
  )
  @IsString()
  @MinLength(5)
  @MaxLength(500)
  shippingAddress?: string;

  @ValidateIf((_obj, value) => value !== undefined)
  @ValidateNested()
  @Type(() => ProposeMeetupDto)
  meetupLocation?: ProposeMeetupDto;
}
