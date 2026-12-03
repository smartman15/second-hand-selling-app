import {
  BadRequestException,
  ConflictException,
  NotFoundException,
  UnauthorizedException,
} from '@nestjs/common';
import { Test, TestingModule } from '@nestjs/testing';
import bcrypt from 'bcrypt';
import { Role } from '../common/enums/role.enum.js';
import { PrismaService } from '../prisma/prisma.service.js';
import {
  PublicUserResponseDto,
  UserResponseDto,
} from './dto/user-response.dto.js';
import { UsersService } from './users.service.js';

describe('UsersService', () => {
  let service: UsersService;
  let prisma: {
    user: {
      findUnique: ReturnType<typeof vi.fn>;
      findFirst: ReturnType<typeof vi.fn>;
      create: ReturnType<typeof vi.fn>;
      update: ReturnType<typeof vi.fn>;
    };
  };

  const baseUser = {
    userId: 'aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa',
    username: 'khayri_dev',
    email: 'khayri@example.com',
    passwordHash: '$2b$12$hashedpasswordvalue',
    name: 'Khayri Ramzy',
    dateOfBirth: new Date('2004-05-15T00:00:00.000Z'),
    role: Role.USER,
    refreshTokenHash: '$2b$10$hashedrefreshtoken',
    createdAt: new Date('2026-12-01T00:00:00.000Z'),
  };

  beforeEach(async () => {
    prisma = {
      user: {
        findUnique: vi.fn(),
        findFirst: vi.fn(),
        create: vi.fn(),
        update: vi.fn(),
      },
    };

    const module: TestingModule = await Test.createTestingModule({
      providers: [UsersService, { provide: PrismaService, useValue: prisma }],
    }).compile();

    service = module.get<UsersService>(UsersService);
  });

  it('createUser normalizes email to lowercase and maps P2002 to ConflictException', async () => {
    prisma.user.findFirst.mockResolvedValue(null);
    prisma.user.create.mockResolvedValue(baseUser);

    const created = await service.createUser({
      username: 'khayri_dev',
      email: 'Khayri@Example.COM',
      passwordHash: baseUser.passwordHash,
      name: 'Khayri Ramzy',
      dateOfBirth: baseUser.dateOfBirth,
    });

    expect(prisma.user.create).toHaveBeenCalledWith({
      data: {
        username: 'khayri_dev',
        email: 'khayri@example.com',
        passwordHash: baseUser.passwordHash,
        name: 'Khayri Ramzy',
        dateOfBirth: baseUser.dateOfBirth,
      },
    });
    expect(created.email).toBe('khayri@example.com');

    prisma.user.findFirst.mockResolvedValue(null);
    prisma.user.create.mockRejectedValue({ code: 'P2002' });

    await expect(
      service.createUser({
        username: 'khayri_dev',
        email: 'khayri@example.com',
        passwordHash: baseUser.passwordHash,
        name: 'Khayri Ramzy',
      }),
    ).rejects.toThrow(new ConflictException('Username or email already in use'));
  });

  it('findByEmailOrUsername searches case-insensitively by email or username', async () => {
    prisma.user.findFirst.mockResolvedValue(baseUser);

    await service.findByEmailOrUsername('Khayri@Example.com');
    expect(prisma.user.findFirst).toHaveBeenLastCalledWith({
      where: {
        email: { equals: 'khayri@example.com', mode: 'insensitive' },
      },
    });

    await service.findByEmailOrUsername('Khayri_Dev');
    expect(prisma.user.findFirst).toHaveBeenLastCalledWith({
      where: {
        username: { equals: 'Khayri_Dev', mode: 'insensitive' },
      },
    });
  });

  it('getOwnProfile returns UserResponseDto without passwordHash or refreshTokenHash, and throws NotFoundException when missing', async () => {
    prisma.user.findUnique.mockResolvedValue(baseUser);

    const profile = await service.getOwnProfile(baseUser.userId);

    expect(profile).toBeInstanceOf(UserResponseDto);
    expect(profile).toEqual({
      userId: baseUser.userId,
      username: baseUser.username,
      email: baseUser.email,
      name: baseUser.name,
      dateOfBirth: baseUser.dateOfBirth,
      role: Role.USER,
      createdAt: baseUser.createdAt,
    });
    expect('passwordHash' in profile).toBe(false);
    expect('refreshTokenHash' in profile).toBe(false);

    prisma.user.findUnique.mockResolvedValue(null);
    await expect(service.getOwnProfile(baseUser.userId)).rejects.toThrow(
      new NotFoundException('User not found'),
    );
  });

  it('getPublicProfile returns PublicUserResponseDto omitting private fields', async () => {
    prisma.user.findUnique.mockResolvedValue(baseUser);

    const publicProfile = await service.getPublicProfile(baseUser.userId);

    expect(publicProfile).toBeInstanceOf(PublicUserResponseDto);
    expect(publicProfile).toEqual({
      userId: baseUser.userId,
      username: baseUser.username,
      name: baseUser.name,
      createdAt: baseUser.createdAt,
    });
    expect('email' in publicProfile).toBe(false);
    expect('dateOfBirth' in publicProfile).toBe(false);
    expect('role' in publicProfile).toBe(false);
    expect('passwordHash' in publicProfile).toBe(false);
    expect('refreshTokenHash' in publicProfile).toBe(false);
  });

  it('updateOwnProfile updates allowed fields, parses dateOfBirth, and maps P2002 to ConflictException', async () => {
    prisma.user.findUnique.mockResolvedValue(baseUser);
    prisma.user.findFirst.mockResolvedValue(null);
    prisma.user.update.mockResolvedValue({
      ...baseUser,
      name: 'Khayri Updated',
      dateOfBirth: new Date('2004-06-01T00:00:00.000Z'),
    });

    const updated = await service.updateOwnProfile(baseUser.userId, {
      name: 'Khayri Updated',
      dateOfBirth: '2004-06-01',
    });

    expect(prisma.user.update).toHaveBeenCalledWith({
      where: { userId: baseUser.userId },
      data: {
        name: 'Khayri Updated',
        dateOfBirth: new Date('2004-06-01'),
      },
    });
    expect(updated.name).toBe('Khayri Updated');

    prisma.user.update.mockRejectedValue({ code: 'P2002' });
    await expect(
      service.updateOwnProfile(baseUser.userId, { username: 'taken_user' }),
    ).rejects.toThrow(new ConflictException('Username or email already in use'));
  });

  it('changePassword verifies currentPassword, rejects identical password, hashes newPassword, and clears refreshTokenHash', async () => {
    const currentHash = await bcrypt.hash('OldPass123', 4);
    prisma.user.findUnique.mockResolvedValue({
      ...baseUser,
      passwordHash: currentHash,
    });

    await expect(
      service.changePassword(baseUser.userId, {
        currentPassword: 'WrongPassword1',
        newPassword: 'NewPass456',
      }),
    ).rejects.toThrow(
      new UnauthorizedException('Current password is incorrect'),
    );

    await expect(
      service.changePassword(baseUser.userId, {
        currentPassword: 'OldPass123',
        newPassword: 'OldPass123',
      }),
    ).rejects.toThrow(
      new BadRequestException(
        'New password must be different from current password',
      ),
    );

    prisma.user.update.mockResolvedValue(baseUser);
    await service.changePassword(baseUser.userId, {
      currentPassword: 'OldPass123',
      newPassword: 'NewPass456',
    });

    expect(prisma.user.update).toHaveBeenCalledTimes(1);
    const updateArg = prisma.user.update.mock.calls[0][0] as {
      where: { userId: string };
      data: { passwordHash: string; refreshTokenHash: null };
    };
    expect(updateArg.where).toEqual({ userId: baseUser.userId });
    expect(updateArg.data.refreshTokenHash).toBeNull();
    expect(
      await bcrypt.compare('NewPass456', updateArg.data.passwordHash),
    ).toBe(true);
  });
});
