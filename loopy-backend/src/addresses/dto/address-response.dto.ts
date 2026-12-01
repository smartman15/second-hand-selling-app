import { Exclude, Expose } from 'class-transformer';

export interface AddressEntityShape {
  addressId: string;
  userId: string;
  addressValue: string;
  latitude: unknown;
  longitude: unknown;
  placeId: string | null;
  isDefault: boolean;
}

function toNullableNumber(value: unknown): number | null {
  if (value === null || value === undefined) {
    return null;
  }
  return Number(value);
}

@Exclude()
export class AddressResponseDto {
  @Expose()
  addressId: string;

  @Expose()
  userId: string;

  @Expose()
  addressValue: string;

  @Expose()
  latitude: number | null;

  @Expose()
  longitude: number | null;

  @Expose()
  placeId: string | null;

  @Expose()
  isDefault: boolean;

  constructor(partial: Partial<AddressResponseDto>) {
    Object.assign(this, partial);
  }

  static fromEntity(address: AddressEntityShape): AddressResponseDto {
    return new AddressResponseDto({
      addressId: address.addressId,
      userId: address.userId,
      addressValue: address.addressValue,
      latitude: toNullableNumber(address.latitude),
      longitude: toNullableNumber(address.longitude),
      placeId: address.placeId,
      isDefault: address.isDefault,
    });
  }
}
