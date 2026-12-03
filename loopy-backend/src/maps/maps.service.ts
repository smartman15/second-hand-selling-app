import {
  BadGatewayException,
  BadRequestException,
  Injectable,
  NotFoundException,
} from '@nestjs/common';
import { ConfigService } from '@nestjs/config';
import {
  DistanceEstimateDto,
  PlaceAutocompleteItemDto,
  ResolvedPlaceDto,
} from './dto/maps.dto.js';

const DEFAULT_NOMINATIM_BASE_URL = 'https://nominatim.openstreetmap.org';
const DEFAULT_OSRM_BASE_URL = 'https://router.project-osrm.org';
const DEFAULT_USER_AGENT = 'LoopyApp/1.0 (contact@loopy.local)';
const DEFAULT_TIMEOUT_MS = 8000;

interface NominatimPlaceResult {
  place_id: number;
  osm_type?: string;
  osm_id?: number;
  display_name: string;
  lat: string;
  lon: string;
  name?: string;
}

interface OsrmRouteResponse {
  code: string;
  message?: string;
  routes?: Array<{
    distance: number;
    duration: number;
  }>;
}

function toOsmPlaceIdentifier(item: NominatimPlaceResult): string | null {
  if (item.osm_type && item.osm_id !== undefined) {
    const prefix = item.osm_type.charAt(0).toUpperCase();
    if (prefix === 'N' || prefix === 'W' || prefix === 'R') {
      return `${prefix}${item.osm_id}`;
    }
  }
  return null;
}

function formatDistanceText(meters: number): string {
  if (meters >= 1000) {
    return `${(meters / 1000).toFixed(1)} km`;
  }
  return `${Math.round(meters)} m`;
}

function formatDurationText(seconds: number): string {
  const mins = Math.max(1, Math.round(seconds / 60));
  if (mins >= 60) {
    const hours = Math.floor(mins / 60);
    const remMins = mins % 60;
    return remMins > 0 ? `${hours} hr ${remMins} mins` : `${hours} hr`;
  }
  return `${mins} mins`;
}

@Injectable()
export class MapsService {
  constructor(private readonly configService: ConfigService) {}

  isConfigured(): boolean {
    return true;
  }

  private getNominatimBaseUrl(): string {
    return (
      this.configService.get<string>('NOMINATIM_BASE_URL')?.trim() ||
      DEFAULT_NOMINATIM_BASE_URL
    ).replace(/\/+$/, '');
  }

  private getOsrmBaseUrl(): string {
    return (
      this.configService.get<string>('OSRM_BASE_URL')?.trim() ||
      DEFAULT_OSRM_BASE_URL
    ).replace(/\/+$/, '');
  }

  private getUserAgent(): string {
    return (
      this.configService.get<string>('NOMINATIM_USER_AGENT')?.trim() ||
      DEFAULT_USER_AGENT
    );
  }

  private getTimeoutMs(): number {
    const raw = this.configService.get<string>('MAPS_REQUEST_TIMEOUT_MS');
    const parsed = raw ? Number(raw) : NaN;
    return Number.isFinite(parsed) && parsed > 0 ? parsed : DEFAULT_TIMEOUT_MS;
  }

  private async fetchJson<T>(
    url: string,
    providerName: 'Nominatim' | 'OSRM',
  ): Promise<T> {
    let response: Response;
    try {
      response = await fetch(url, {
        headers: {
          Accept: 'application/json',
          ...(providerName === 'Nominatim'
            ? { 'User-Agent': this.getUserAgent() }
            : {}),
        },
        signal: AbortSignal.timeout(this.getTimeoutMs()),
      });
    } catch {
      throw new BadGatewayException(`Failed to reach ${providerName} service`);
    }

    if (!response.ok) {
      throw new BadGatewayException(
        `${providerName} API responded with HTTP ${response.status}`,
      );
    }

    return (await response.json()) as T;
  }

  private toResolvedPlace(item: NominatimPlaceResult): ResolvedPlaceDto {
    const latitude = Number(item.lat);
    const longitude = Number(item.lon);
    if (!Number.isFinite(latitude) || !Number.isFinite(longitude)) {
      throw new BadGatewayException('Invalid coordinates returned by Nominatim');
    }

    return new ResolvedPlaceDto({
      placeId: toOsmPlaceIdentifier(item),
      formattedAddress: item.display_name,
      latitude,
      longitude,
    });
  }

  async autocomplete(
    input: string,
    _sessionToken?: string,
  ): Promise<PlaceAutocompleteItemDto[]> {
    const url = new URL(`${this.getNominatimBaseUrl()}/search`);
    url.searchParams.set('q', input);
    url.searchParams.set('format', 'jsonv2');
    url.searchParams.set('addressdetails', '1');
    url.searchParams.set('countrycodes', 'id');
    url.searchParams.set('limit', '5');

    const results = await this.fetchJson<NominatimPlaceResult[]>(
      url.toString(),
      'Nominatim',
    );

    return results.map((item) => {
      const parts = item.display_name.split(',').map((p) => p.trim());
      const mainText = item.name || parts[0] || item.display_name;
      const secondaryText = parts.slice(1).join(', ');
      return new PlaceAutocompleteItemDto({
        placeId: toOsmPlaceIdentifier(item),
        description: item.display_name,
        mainText,
        secondaryText,
      });
    });
  }

  async getPlaceDetails(
    placeId: string,
    _sessionToken?: string,
  ): Promise<ResolvedPlaceDto> {
    const trimmed = placeId.trim();
    const normalizedOsmId = /^[NWR]\d+$/i.test(trimmed)
      ? trimmed.toUpperCase()
      : null;

    if (!normalizedOsmId) {
      throw new BadRequestException(
        'placeId must be a valid OSM identifier (e.g., N12345, W12345, R12345)',
      );
    }

    const url = new URL(`${this.getNominatimBaseUrl()}/lookup`);
    url.searchParams.set('osm_ids', normalizedOsmId);
    url.searchParams.set('format', 'jsonv2');

    const results = await this.fetchJson<NominatimPlaceResult[]>(
      url.toString(),
      'Nominatim',
    );

    const first = results[0];
    if (!first) {
      throw new NotFoundException('Place details not found on OpenStreetMap');
    }

    return this.toResolvedPlace(first);
  }

  async geocode(params: {
    address?: string;
    latitude?: number;
    longitude?: number;
  }): Promise<ResolvedPlaceDto> {
    if (params.address) {
      const url = new URL(`${this.getNominatimBaseUrl()}/search`);
      url.searchParams.set('q', params.address);
      url.searchParams.set('format', 'jsonv2');
      url.searchParams.set('limit', '1');

      const results = await this.fetchJson<NominatimPlaceResult[]>(
        url.toString(),
        'Nominatim',
      );
      const first = results[0];
      if (!first) {
        throw new NotFoundException('Geocoding returned no results');
      }
      return this.toResolvedPlace(first);
    }

    if (params.latitude !== undefined && params.longitude !== undefined) {
      const url = new URL(`${this.getNominatimBaseUrl()}/reverse`);
      url.searchParams.set('lat', String(params.latitude));
      url.searchParams.set('lon', String(params.longitude));
      url.searchParams.set('format', 'jsonv2');

      const result = await this.fetchJson<
        NominatimPlaceResult | { error?: string }
      >(url.toString(), 'Nominatim');

      if (!('lat' in result) || !('lon' in result)) {
        throw new NotFoundException('Reverse geocoding returned no results');
      }
      return this.toResolvedPlace(result);
    }

    throw new BadRequestException(
      'Provide either address or both latitude and longitude',
    );
  }

  async getDistanceMatrix(
    origin: { latitude: number; longitude: number },
    destination: { latitude: number; longitude: number },
  ): Promise<DistanceEstimateDto> {
    const url = `${this.getOsrmBaseUrl()}/route/v1/driving/${origin.longitude},${origin.latitude};${destination.longitude},${destination.latitude}?overview=false`;

    const data = await this.fetchJson<OsrmRouteResponse>(url, 'OSRM');
    const route = data.routes?.[0];
    if (data.code !== 'Ok' || !route) {
      throw new NotFoundException(
        'Unable to calculate route distance between coordinates',
      );
    }

    const distanceMeters = Math.round(route.distance);
    const durationSeconds = Math.round(route.duration);

    return new DistanceEstimateDto({
      distanceMeters,
      distanceText: formatDistanceText(distanceMeters),
      durationSeconds,
      durationText: formatDurationText(durationSeconds),
      origin,
      destination,
    });
  }
}
