import { BadRequestException } from '@nestjs/common';
import type { AddressesService } from '../../addresses/addresses.service.js';

export async function resolveShippingAddress(
  addressesService: AddressesService,
  userId: string,
  addressId?: string,
  shippingAddress?: string,
): Promise<string> {
  if (addressId) {
    const address = await addressesService.findOneForUser(userId, addressId);
    return address.addressValue;
  }

  const trimmed = shippingAddress?.trim();
  if (trimmed && trimmed.length >= 5) {
    return trimmed;
  }

  throw new BadRequestException(
    'Either addressId or shippingAddress (min 5 characters) is required',
  );
}
