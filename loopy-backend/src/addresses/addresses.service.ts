import {
  BadRequestException,
  Injectable,
  NotFoundException,
  Optional,
} from '@nestjs/common';
import { MapsService } from '../maps/maps.service.js';
import { PrismaService } from '../prisma/prisma.service.js';
import { AddressResponseDto } from './dto/address-response.dto.js';
import { CreateAddressDto } from './dto/create-address.dto.js';
import { UpdateAddressDto } from './dto/update-address.dto.js';

@Injectable()
export class AddressesService {
  constructor(
    private readonly prisma: PrismaService,
    @Optional() private readonly mapsService?: MapsService,
  ) {}

  private async lockUserForAddressUpdate(
    tx: { $executeRaw: PrismaService['$executeRaw'] },
    userId: string,
  ): Promise<void> {
    await tx.$executeRaw`SELECT 1 FROM "Users" WHERE "user_id" = ${userId}::uuid FOR UPDATE`;
  }

  async findAllForUser(userId: string): Promise<AddressResponseDto[]> {
    const addresses = await this.prisma.address.findMany({
      where: { userId },
      orderBy: [{ isDefault: 'desc' }, { addressId: 'asc' }],
    });
    return addresses.map((address) => AddressResponseDto.fromEntity(address));
  }

  async findOneForUser(
    userId: string,
    addressId: string,
  ): Promise<AddressResponseDto> {
    const address = await this.prisma.address.findFirst({
      where: { addressId, userId },
    });
    if (!address) {
      throw new NotFoundException('Address not found');
    }
    return AddressResponseDto.fromEntity(address);
  }

  async createForUser(
    userId: string,
    dto: CreateAddressDto,
  ): Promise<AddressResponseDto> {
    let lat = dto.latitude ?? null;
    let lng = dto.longitude ?? null;
    let resolvedPlaceId = dto.placeId ?? null;

    if (
      resolvedPlaceId &&
      lat === null &&
      lng === null &&
      this.mapsService?.isConfigured()
    ) {
      const place = await this.mapsService.getPlaceDetails(resolvedPlaceId);
      lat = place.latitude;
      lng = place.longitude;
      resolvedPlaceId = place.placeId;
    }

    if ((lat === null) !== (lng === null)) {
      throw new BadRequestException(
        'Latitude and longitude must both be provided together',
      );
    }

    const created = await this.prisma.$transaction(async (tx) => {
      await this.lockUserForAddressUpdate(tx, userId);
      const existingCount = await tx.address.count({ where: { userId } });
      const shouldBeDefault = existingCount === 0 ? true : Boolean(dto.isDefault);

      if (shouldBeDefault && existingCount > 0) {
        await tx.address.updateMany({
          where: { userId, isDefault: true },
          data: { isDefault: false },
        });
      }

      return tx.address.create({
        data: {
          userId,
          addressValue: dto.addressValue,
          latitude: lat,
          longitude: lng,
          placeId: resolvedPlaceId,
          isDefault: shouldBeDefault,
        },
      });
    });

    return AddressResponseDto.fromEntity(created);
  }

  async updateForUser(
    userId: string,
    addressId: string,
    dto: UpdateAddressDto,
  ): Promise<AddressResponseDto> {
    const updated = await this.prisma.$transaction(async (tx) => {
      await this.lockUserForAddressUpdate(tx, userId);
      const existing = await tx.address.findFirst({
        where: { addressId, userId },
      });
      if (!existing) {
        throw new NotFoundException('Address not found');
      }

      if (dto.isDefault === false && existing.isDefault) {
        throw new BadRequestException(
          'Select another address as primary instead of unsetting the current primary address',
        );
      }

      const finalLat =
        dto.latitude !== undefined
          ? dto.latitude
          : existing.latitude !== null
            ? Number(existing.latitude)
            : null;
      const finalLng =
        dto.longitude !== undefined
          ? dto.longitude
          : existing.longitude !== null
            ? Number(existing.longitude)
            : null;

      if ((finalLat === null) !== (finalLng === null)) {
        throw new BadRequestException(
          'Latitude and longitude must both be provided together',
        );
      }

      if (dto.isDefault === true && !existing.isDefault) {
        await tx.address.updateMany({
          where: { userId, isDefault: true },
          data: { isDefault: false },
        });
      }

      return tx.address.update({
        where: { addressId },
        data: {
          ...(dto.addressValue !== undefined
            ? { addressValue: dto.addressValue }
            : {}),
          ...(dto.latitude !== undefined ? { latitude: dto.latitude } : {}),
          ...(dto.longitude !== undefined ? { longitude: dto.longitude } : {}),
          ...(dto.placeId !== undefined ? { placeId: dto.placeId } : {}),
          ...(dto.isDefault !== undefined ? { isDefault: dto.isDefault } : {}),
        },
      });
    });

    return AddressResponseDto.fromEntity(updated);
  }

  async setDefaultForUser(
    userId: string,
    addressId: string,
  ): Promise<AddressResponseDto> {
    const updated = await this.prisma.$transaction(async (tx) => {
      await this.lockUserForAddressUpdate(tx, userId);
      const existing = await tx.address.findFirst({
        where: { addressId, userId },
      });
      if (!existing) {
        throw new NotFoundException('Address not found');
      }

      await tx.address.updateMany({
        where: { userId, isDefault: true },
        data: { isDefault: false },
      });

      return tx.address.update({
        where: { addressId },
        data: { isDefault: true },
      });
    });

    return AddressResponseDto.fromEntity(updated);
  }

  async removeForUser(userId: string, addressId: string): Promise<void> {
    await this.prisma.$transaction(async (tx) => {
      await this.lockUserForAddressUpdate(tx, userId);
      const existing = await tx.address.findFirst({
        where: { addressId, userId },
      });
      if (!existing) {
        throw new NotFoundException('Address not found');
      }

      await tx.address.delete({
        where: { addressId },
      });

      if (existing.isDefault) {
        const nextAddress = await tx.address.findFirst({
          where: { userId },
          orderBy: { addressId: 'asc' },
        });
        if (nextAddress) {
          await tx.address.update({
            where: { addressId: nextAddress.addressId },
            data: { isDefault: true },
          });
        }
      }
    });
  }
}
