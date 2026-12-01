import { BadRequestException, NotFoundException } from '@nestjs/common';
import { Test, TestingModule } from '@nestjs/testing';
import { PrismaService } from '../prisma/prisma.service.js';
import { AddressesService } from './addresses.service.js';
import { AddressResponseDto } from './dto/address-response.dto.js';

describe('AddressesService', () => {
  let service: AddressesService;
  let addressRepo: {
    findMany: ReturnType<typeof vi.fn>;
    findFirst: ReturnType<typeof vi.fn>;
    count: ReturnType<typeof vi.fn>;
    create: ReturnType<typeof vi.fn>;
    update: ReturnType<typeof vi.fn>;
    updateMany: ReturnType<typeof vi.fn>;
    delete: ReturnType<typeof vi.fn>;
  };
  let prisma: {
    address: typeof addressRepo;
    $executeRaw: ReturnType<typeof vi.fn>;
    $transaction: ReturnType<typeof vi.fn>;
  };

  const userA = 'aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa';
  const addr1Id = '11111111-1111-4111-8111-111111111111';
  const addr2Id = '22222222-2222-4222-8222-222222222222';

  const sampleAddress = {
    addressId: addr1Id,
    userId: userA,
    addressValue: 'Jl. Kebon Jeruk Raya No. 27, Jakarta Barat',
    latitude: { toString: () => '-6.2019000', valueOf: () => -6.2019 },
    longitude: { toString: () => '106.7816000', valueOf: () => 106.7816 },
    placeId: 'ChIJ12345',
    isDefault: true,
  };

  beforeEach(async () => {
    addressRepo = {
      findMany: vi.fn(),
      findFirst: vi.fn(),
      count: vi.fn(),
      create: vi.fn(),
      update: vi.fn(),
      updateMany: vi.fn(),
      delete: vi.fn(),
    };

    const executeRawMock = vi.fn().mockResolvedValue(1);
    prisma = {
      address: addressRepo,
      $executeRaw: executeRawMock,
      $transaction: vi.fn(
        async (
          cb: (tx: {
            address: typeof addressRepo;
            $executeRaw: typeof executeRawMock;
          }) => unknown,
        ) => cb({ address: addressRepo, $executeRaw: executeRawMock }),
      ),
    };

    const module: TestingModule = await Test.createTestingModule({
      providers: [
        AddressesService,
        { provide: PrismaService, useValue: prisma },
      ],
    }).compile();

    service = module.get<AddressesService>(AddressesService);
  });

  it('findAllForUser scopes by userId, orders default first, and converts Decimal coords to numbers', async () => {
    addressRepo.findMany.mockResolvedValue([sampleAddress]);

    const result = await service.findAllForUser(userA);

    expect(addressRepo.findMany).toHaveBeenCalledWith({
      where: { userId: userA },
      orderBy: [{ isDefault: 'desc' }, { addressId: 'asc' }],
    });
    expect(result).toHaveLength(1);
    expect(result[0]).toBeInstanceOf(AddressResponseDto);
    expect(result[0]).toEqual({
      addressId: addr1Id,
      userId: userA,
      addressValue: sampleAddress.addressValue,
      latitude: -6.2019,
      longitude: 106.7816,
      placeId: 'ChIJ12345',
      isDefault: true,
    });
  });

  it('findOneForUser throws NotFoundException when address is missing or owned by another user', async () => {
    addressRepo.findFirst.mockResolvedValue(null);

    await expect(service.findOneForUser(userA, addr1Id)).rejects.toThrow(
      new NotFoundException('Address not found'),
    );
    expect(addressRepo.findFirst).toHaveBeenCalledWith({
      where: { addressId: addr1Id, userId: userA },
    });
  });

  it('createForUser forces isDefault=true when user has 0 existing addresses', async () => {
    addressRepo.count.mockResolvedValue(0);
    addressRepo.create.mockResolvedValue(sampleAddress);

    const res = await service.createForUser(userA, {
      addressValue: sampleAddress.addressValue,
      latitude: -6.2019,
      longitude: 106.7816,
      isDefault: false,
    });

    expect(prisma.$transaction).toHaveBeenCalledTimes(1);
    expect(addressRepo.updateMany).not.toHaveBeenCalled();
    expect(addressRepo.create).toHaveBeenCalledWith({
      data: {
        userId: userA,
        addressValue: sampleAddress.addressValue,
        latitude: -6.2019,
        longitude: 106.7816,
        placeId: null,
        isDefault: true,
      },
    });
    expect(res.isDefault).toBe(true);
  });

  it('createForUser with isDefault=true unsets previous defaults inside $transaction', async () => {
    addressRepo.count.mockResolvedValue(2);
    addressRepo.create.mockResolvedValue({
      ...sampleAddress,
      addressId: addr2Id,
      isDefault: true,
    });

    await service.createForUser(userA, {
      addressValue: 'Kost Binus Anggrek, Jakarta Barat',
      isDefault: true,
    });

    expect(prisma.$transaction).toHaveBeenCalledTimes(1);
    expect(addressRepo.updateMany).toHaveBeenCalledWith({
      where: { userId: userA, isDefault: true },
      data: { isDefault: false },
    });
    expect(addressRepo.create).toHaveBeenCalledWith({
      data: {
        userId: userA,
        addressValue: 'Kost Binus Anggrek, Jakarta Barat',
        latitude: null,
        longitude: null,
        placeId: null,
        isDefault: true,
      },
    });
  });

  it('createForUser and updateForUser reject half-specified coordinates with BadRequestException', async () => {
    await expect(
      service.createForUser(userA, {
        addressValue: 'Jl. Kebon Jeruk Raya No. 27',
        latitude: -6.2,
      }),
    ).rejects.toThrow(
      new BadRequestException(
        'Latitude and longitude must both be provided together',
      ),
    );

    addressRepo.findFirst.mockResolvedValue({
      ...sampleAddress,
      latitude: null,
      longitude: null,
    });

    await expect(
      service.updateForUser(userA, addr1Id, {
        longitude: 106.78,
      }),
    ).rejects.toThrow(
      new BadRequestException(
        'Latitude and longitude must both be provided together',
      ),
    );
  });

  it('updateForUser rejects unsetting isDefault=false on the current primary address', async () => {
    addressRepo.findFirst.mockResolvedValue(sampleAddress);

    await expect(
      service.updateForUser(userA, addr1Id, { isDefault: false }),
    ).rejects.toThrow(
      new BadRequestException(
        'Select another address as primary instead of unsetting the current primary address',
      ),
    );
  });

  it('setDefaultForUser unsets previous primary and sets target primary inside $transaction', async () => {
    addressRepo.findFirst.mockResolvedValue({
      ...sampleAddress,
      addressId: addr2Id,
      isDefault: false,
    });
    addressRepo.update.mockResolvedValue({
      ...sampleAddress,
      addressId: addr2Id,
      isDefault: true,
    });

    const updated = await service.setDefaultForUser(userA, addr2Id);

    expect(prisma.$transaction).toHaveBeenCalledTimes(1);
    expect(addressRepo.updateMany).toHaveBeenCalledWith({
      where: { userId: userA, isDefault: true },
      data: { isDefault: false },
    });
    expect(addressRepo.update).toHaveBeenCalledWith({
      where: { addressId: addr2Id },
      data: { isDefault: true },
    });
    expect(updated.isDefault).toBe(true);
  });

  it('removeForUser promotes remaining address to primary when deleting the active primary address', async () => {
    addressRepo.findFirst
      .mockResolvedValueOnce(sampleAddress)
      .mockResolvedValueOnce({
        ...sampleAddress,
        addressId: addr2Id,
        isDefault: false,
      });
    addressRepo.delete.mockResolvedValue(sampleAddress);
    addressRepo.update.mockResolvedValue({
      ...sampleAddress,
      addressId: addr2Id,
      isDefault: true,
    });

    await service.removeForUser(userA, addr1Id);

    expect(prisma.$transaction).toHaveBeenCalledTimes(1);
    expect(addressRepo.delete).toHaveBeenCalledWith({
      where: { addressId: addr1Id },
    });
    expect(addressRepo.update).toHaveBeenCalledWith({
      where: { addressId: addr2Id },
      data: { isDefault: true },
    });
  });

  it('acquires per-user FOR UPDATE row lock inside $transaction before mutating addresses', async () => {
    addressRepo.count.mockResolvedValue(0);
    addressRepo.create.mockResolvedValue(sampleAddress);

    await service.createForUser(userA, {
      addressValue: sampleAddress.addressValue,
    });

    expect(prisma.$executeRaw).toHaveBeenCalledTimes(1);
  });
});
