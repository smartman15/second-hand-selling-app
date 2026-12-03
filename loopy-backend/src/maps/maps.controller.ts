import {
  BadRequestException,
  Controller,
  Get,
  NotFoundException,
  Param,
  ParseUUIDPipe,
  Query,
} from '@nestjs/common';
import { AddressesService } from '../addresses/addresses.service.js';
import { CurrentUser } from '../common/decorators/current-user.decorator.js';
import type { AuthenticatedUser } from '../common/interfaces/authenticated-user.interface.js';
import { toNullableNumber } from '../common/utils/decimal.util.js';
import { PrismaService } from '../prisma/prisma.service.js';
import {
  AutocompleteQueryDto,
  DistanceEstimateDto,
  DistanceQueryDto,
  GeocodeQueryDto,
  PlaceAutocompleteItemDto,
  PlaceDetailsQueryDto,
  ResolvedPlaceDto,
  ShippingDistanceQueryDto,
} from './dto/maps.dto.js';
import { MapsService } from './maps.service.js';

@Controller('maps')
export class MapsController {
  constructor(
    private readonly mapsService: MapsService,
    private readonly addressesService: AddressesService,
    private readonly prisma: PrismaService,
  ) {}

  /**
   * Explicit user-triggered address search (debounced on client; not for per-keystroke polling
   * against public Nominatim due to 1 req/sec usage policy).
   */
  @Get('search')
  search(
    @Query() query: AutocompleteQueryDto,
  ): Promise<PlaceAutocompleteItemDto[]> {
    return this.mapsService.autocomplete(query.input, query.sessionToken);
  }

  /**
   * Legacy alias for `/maps/search`. Intended for explicit/debounced search only.
   */
  @Get('autocomplete')
  autocomplete(
    @Query() query: AutocompleteQueryDto,
  ): Promise<PlaceAutocompleteItemDto[]> {
    return this.mapsService.autocomplete(query.input, query.sessionToken);
  }

  @Get('places/:placeId')
  getPlaceDetails(
    @Param('placeId') placeId: string,
    @Query() query: PlaceDetailsQueryDto,
  ): Promise<ResolvedPlaceDto> {
    return this.mapsService.getPlaceDetails(placeId, query.sessionToken);
  }

  @Get('geocode')
  geocode(@Query() query: GeocodeQueryDto): Promise<ResolvedPlaceDto> {
    return this.mapsService.geocode({
      address: query.address,
      latitude: query.latitude,
      longitude: query.longitude,
    });
  }

  @Get('distance')
  async distance(
    @CurrentUser() user: AuthenticatedUser,
    @Query() query: DistanceQueryDto,
  ): Promise<DistanceEstimateDto> {
    let origin: { latitude: number; longitude: number };
    if (query.originAddressId) {
      const addr = await this.addressesService.findOneForUser(
        user.userId,
        query.originAddressId,
      );
      if (addr.latitude === null || addr.longitude === null) {
        throw new BadRequestException(
          'Origin address does not have coordinates',
        );
      }
      origin = { latitude: addr.latitude, longitude: addr.longitude };
    } else if (query.originLat !== undefined && query.originLng !== undefined) {
      origin = { latitude: query.originLat, longitude: query.originLng };
    } else {
      throw new BadRequestException(
        'Provide originAddressId or both originLat and originLng',
      );
    }

    let destination: { latitude: number; longitude: number };
    if (query.destinationAddressId) {
      const addr = await this.addressesService.findOneForUser(
        user.userId,
        query.destinationAddressId,
      );
      if (addr.latitude === null || addr.longitude === null) {
        throw new BadRequestException(
          'Destination address does not have coordinates',
        );
      }
      destination = { latitude: addr.latitude, longitude: addr.longitude };
    } else if (query.destLat !== undefined && query.destLng !== undefined) {
      destination = { latitude: query.destLat, longitude: query.destLng };
    } else {
      throw new BadRequestException(
        'Provide destinationAddressId or both destLat and destLng',
      );
    }

    return this.mapsService.getDistanceMatrix(origin, destination);
  }

  @Get('items/:itemId/shipping-distance')
  async estimateItemShippingDistance(
    @CurrentUser() user: AuthenticatedUser,
    @Param('itemId', new ParseUUIDPipe({ version: '4' })) itemId: string,
    @Query() query: ShippingDistanceQueryDto,
  ): Promise<DistanceEstimateDto> {
    const buyerAddress = await this.addressesService.findOneForUser(
      user.userId,
      query.addressId,
    );
    if (buyerAddress.latitude === null || buyerAddress.longitude === null) {
      throw new BadRequestException(
        'Selected delivery address does not have coordinates',
      );
    }

    const item = await this.prisma.item.findUnique({
      where: { itemId },
      select: { ownerId: true },
    });
    if (!item) {
      throw new NotFoundException('Item not found');
    }

    const ownerAddress = await this.prisma.address.findFirst({
      where: { userId: item.ownerId },
      orderBy: [{ isDefault: 'desc' }, { addressId: 'asc' }],
    });
    const ownerLat = toNullableNumber(ownerAddress?.latitude);
    const ownerLng = toNullableNumber(ownerAddress?.longitude);

    if (ownerLat === null || ownerLng === null) {
      throw new BadRequestException(
        'Item owner does not have an address with coordinates',
      );
    }

    return this.mapsService.getDistanceMatrix(
      { latitude: ownerLat, longitude: ownerLng },
      { latitude: buyerAddress.latitude, longitude: buyerAddress.longitude },
    );
  }
}
