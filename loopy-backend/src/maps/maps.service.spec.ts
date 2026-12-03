import {
  BadGatewayException,
  BadRequestException,
} from '@nestjs/common';
import { ConfigService } from '@nestjs/config';
import { Test, TestingModule } from '@nestjs/testing';
import { MapsService } from './maps.service.js';

describe('MapsService (Nominatim & OSRM)', () => {
  let service: MapsService;
  let fetchSpy: ReturnType<typeof vi.spyOn>;

  beforeEach(async () => {
    const module: TestingModule = await Test.createTestingModule({
      providers: [
        MapsService,
        {
          provide: ConfigService,
          useValue: {
            get: vi.fn((key: string) => {
              if (key === 'NOMINATIM_BASE_URL')
                return 'https://nominatim.openstreetmap.org';
              if (key === 'OSRM_BASE_URL')
                return 'https://router.project-osrm.org';
              if (key === 'NOMINATIM_USER_AGENT')
                return 'LoopyTest/1.0 (test@loopy.local)';
              return undefined;
            }),
          },
        },
      ],
    }).compile();

    service = module.get<MapsService>(MapsService);
    fetchSpy = vi.spyOn(globalThis, 'fetch');
  });

  afterEach(() => {
    fetchSpy.mockRestore();
  });

  it('autocomplete queries Nominatim /search with User-Agent and returns OSM placeId', async () => {
    fetchSpy.mockResolvedValue(
      new Response(
        JSON.stringify([
          {
            place_id: 987654,
            osm_type: 'way',
            osm_id: 123456,
            display_name: 'BINUS University, Palmerah, West Jakarta, Indonesia',
            lat: '-6.201758',
            lon: '106.782238',
            name: 'BINUS University',
          },
        ]),
        { status: 200 },
      ),
    );

    const results = await service.autocomplete('BINUS');

    expect(fetchSpy).toHaveBeenCalledWith(
      expect.stringContaining('nominatim.openstreetmap.org/search'),
      expect.objectContaining({
        headers: expect.objectContaining({
          'User-Agent': 'LoopyTest/1.0 (test@loopy.local)',
        }),
      }),
    );
    expect(results).toEqual([
      {
        placeId: 'W123456',
        description: 'BINUS University, Palmerah, West Jakarta, Indonesia',
        mainText: 'BINUS University',
        secondaryText: 'Palmerah, West Jakarta, Indonesia',
      },
    ]);
  });

  it('getPlaceDetails validates OSM identifier and calls Nominatim /lookup', async () => {
    await expect(service.getPlaceDetails('invalid-id')).rejects.toThrow(
      BadRequestException,
    );

    fetchSpy.mockResolvedValue(
      new Response(
        JSON.stringify([
          {
            place_id: 111,
            osm_type: 'node',
            osm_id: 555666,
            display_name: 'Monas, Gambir, Central Jakarta',
            lat: '-6.175392',
            lon: '106.827153',
          },
        ]),
        { status: 200 },
      ),
    );

    const place = await service.getPlaceDetails('n555666');

    expect(place).toEqual({
      placeId: 'N555666',
      formattedAddress: 'Monas, Gambir, Central Jakarta',
      latitude: -6.175392,
      longitude: 106.827153,
    });
  });

  it('geocode supports reverse geocoding via Nominatim /reverse', async () => {
    fetchSpy.mockResolvedValue(
      new Response(
        JSON.stringify({
          place_id: 222,
          osm_type: 'relation',
          osm_id: 777888,
          display_name: 'Gelora Bung Karno, Jakarta',
          lat: '-6.218567',
          lon: '106.802488',
        }),
        { status: 200 },
      ),
    );

    const place = await service.geocode({
      latitude: -6.218567,
      longitude: 106.802488,
    });

    expect(place.placeId).toBe('R777888');
    expect(place.formattedAddress).toBe('Gelora Bung Karno, Jakarta');
  });

  it('getDistanceMatrix calls OSRM /route/v1/driving with lng,lat order', async () => {
    fetchSpy.mockResolvedValue(
      new Response(
        JSON.stringify({
          code: 'Ok',
          routes: [{ distance: 7420.4, duration: 1210.2 }],
        }),
        { status: 200 },
      ),
    );

    const dist = await service.getDistanceMatrix(
      { latitude: -6.2, longitude: 106.78 },
      { latitude: -6.24, longitude: 106.82 },
    );

    expect(fetchSpy).toHaveBeenCalledWith(
      'https://router.project-osrm.org/route/v1/driving/106.78,-6.2;106.82,-6.24?overview=false',
      expect.any(Object),
    );
    expect(dist.distanceMeters).toBe(7420);
    expect(dist.distanceText).toBe('7.4 km');
    expect(dist.durationSeconds).toBe(1210);
    expect(dist.durationText).toBe('20 mins');
  });

  it('throws BadGatewayException when Nominatim/OSRM HTTP request fails', async () => {
    fetchSpy.mockResolvedValue(new Response('Server Error', { status: 500 }));

    await expect(service.geocode({ address: 'Jakarta' })).rejects.toThrow(
      BadGatewayException,
    );
  });
});
