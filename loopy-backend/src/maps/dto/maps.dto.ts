import { Exclude, Expose, Transform, Type } from 'class-transformer';
import {
  IsNotEmpty,
  IsNumber,
  IsOptional,
  IsString,
  IsUUID,
  Max,
  MaxLength,
  Min,
  MinLength,
  ValidateIf,
} from 'class-validator';

export class AutocompleteQueryDto {
  @Transform(({ value }: { value: unknown }) =>
    typeof value === 'string' ? value.trim() : value,
  )
  @IsString()
  @IsNotEmpty()
  @MinLength(3)
  @MaxLength(200)
  input: string;

  @IsOptional()
  @IsString()
  @MaxLength(128)
  sessionToken?: string;
}

export class PlaceDetailsQueryDto {
  @IsOptional()
  @IsString()
  @MaxLength(128)
  sessionToken?: string;
}

export class GeocodeQueryDto {
  @ValidateIf((_obj, value) => value !== undefined)
  @Transform(({ value }: { value: unknown }) =>
    typeof value === 'string' ? value.trim() : value,
  )
  @IsString()
  @IsNotEmpty()
  @MaxLength(500)
  address?: string;

  @ValidateIf((_obj, value) => value !== undefined)
  @Type(() => Number)
  @IsNumber()
  @Min(-90)
  @Max(90)
  latitude?: number;

  @ValidateIf((_obj, value) => value !== undefined)
  @Type(() => Number)
  @IsNumber()
  @Min(-180)
  @Max(180)
  longitude?: number;
}

export class DistanceQueryDto {
  @IsOptional()
  @IsUUID('4')
  originAddressId?: string;

  @IsOptional()
  @IsUUID('4')
  destinationAddressId?: string;

  @ValidateIf((_obj, value) => value !== undefined)
  @Type(() => Number)
  @IsNumber()
  @Min(-90)
  @Max(90)
  originLat?: number;

  @ValidateIf((_obj, value) => value !== undefined)
  @Type(() => Number)
  @IsNumber()
  @Min(-180)
  @Max(180)
  originLng?: number;

  @ValidateIf((_obj, value) => value !== undefined)
  @Type(() => Number)
  @IsNumber()
  @Min(-90)
  @Max(90)
  destLat?: number;

  @ValidateIf((_obj, value) => value !== undefined)
  @Type(() => Number)
  @IsNumber()
  @Min(-180)
  @Max(180)
  destLng?: number;
}

export class ShippingDistanceQueryDto {
  @IsUUID('4')
  addressId: string;
}

@Exclude()
export class PlaceAutocompleteItemDto {
  @Expose()
  placeId: string | null;

  @Expose()
  description: string;

  @Expose()
  mainText: string;

  @Expose()
  secondaryText: string;

  constructor(partial: Partial<PlaceAutocompleteItemDto>) {
    Object.assign(this, partial);
  }
}

@Exclude()
export class ResolvedPlaceDto {
  @Expose()
  placeId: string | null;

  @Expose()
  formattedAddress: string;

  @Expose()
  latitude: number;

  @Expose()
  longitude: number;

  constructor(partial: Partial<ResolvedPlaceDto>) {
    Object.assign(this, partial);
  }
}

@Exclude()
export class DistanceEstimateDto {
  @Expose()
  distanceMeters: number;

  @Expose()
  distanceText: string;

  @Expose()
  durationSeconds: number;

  @Expose()
  durationText: string;

  @Expose()
  origin: { latitude: number; longitude: number };

  @Expose()
  destination: { latitude: number; longitude: number };

  constructor(partial: Partial<DistanceEstimateDto>) {
    Object.assign(this, partial);
  }
}
