import { Exclude, Expose, Transform, Type } from 'class-transformer';
import {
  IsNotEmpty,
  IsNumber,
  IsString,
  Max,
  MaxLength,
  Min,
  MinLength,
  ValidateIf,
} from 'class-validator';
import { toNumber } from '../../common/utils/decimal.util.js';

export class ProposeMeetupDto {
  @Transform(({ value }: { value: unknown }) =>
    typeof value === 'string' ? value.trim() : value,
  )
  @IsString()
  @IsNotEmpty()
  @MinLength(5)
  @MaxLength(500)
  addressValue: string;

  @Type(() => Number)
  @IsNumber({ maxDecimalPlaces: 7 })
  @Min(-90)
  @Max(90)
  latitude: number;

  @Type(() => Number)
  @IsNumber({ maxDecimalPlaces: 7 })
  @Min(-180)
  @Max(180)
  longitude: number;

  @ValidateIf((_obj, value) => value !== undefined && value !== null)
  @Transform(({ value }: { value: unknown }) =>
    typeof value === 'string' ? value.trim() : value,
  )
  @IsString()
  @MaxLength(255)
  placeId?: string | null;

  @ValidateIf((_obj, value) => value !== undefined && value !== null)
  @Transform(({ value }: { value: unknown }) =>
    typeof value === 'string' ? value.trim() : value,
  )
  @IsString()
  @MaxLength(1000)
  notes?: string | null;
}

export interface MeetupProposalEntityShape {
  proposalId: string;
  orderId: string | null;
  rentalId: string | null;
  proposedBy: string;
  addressValue: string;
  latitude: unknown;
  longitude: unknown;
  placeId: string | null;
  notes: string | null;
  proposalStatus: string;
  respondedBy: string | null;
  respondedAt: Date | null;
  createdAt: Date;
}

@Exclude()
export class MeetupProposalResponseDto {
  @Expose()
  proposalId: string;

  @Expose()
  orderId: string | null;

  @Expose()
  rentalId: string | null;

  @Expose()
  proposedBy: string;

  @Expose()
  addressValue: string;

  @Expose()
  latitude: number;

  @Expose()
  longitude: number;

  @Expose()
  placeId: string | null;

  @Expose()
  notes: string | null;

  @Expose()
  proposalStatus: string;

  @Expose()
  respondedBy: string | null;

  @Expose()
  respondedAt: Date | null;

  @Expose()
  createdAt: Date;

  constructor(partial: Partial<MeetupProposalResponseDto>) {
    Object.assign(this, partial);
  }

  static fromEntity(
    entity: MeetupProposalEntityShape,
  ): MeetupProposalResponseDto {
    return new MeetupProposalResponseDto({
      proposalId: entity.proposalId,
      orderId: entity.orderId,
      rentalId: entity.rentalId,
      proposedBy: entity.proposedBy,
      addressValue: entity.addressValue,
      latitude: toNumber(entity.latitude),
      longitude: toNumber(entity.longitude),
      placeId: entity.placeId,
      notes: entity.notes,
      proposalStatus: entity.proposalStatus,
      respondedBy: entity.respondedBy,
      respondedAt: entity.respondedAt,
      createdAt: entity.createdAt,
    });
  }
}
