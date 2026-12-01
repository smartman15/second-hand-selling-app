import {
  BadRequestException,
  ConflictException,
  Injectable,
  NotFoundException,
  UnauthorizedException,
} from '@nestjs/common';
import bcrypt from 'bcrypt';
import type { User } from '../generated/prisma/client.js';
import { PrismaService } from '../prisma/prisma.service.js';
import { ChangePasswordDto } from './dto/change-password.dto.js';
import { UpdateProfileDto } from './dto/update-profile.dto.js';
import {
  PublicUserResponseDto,
  UserResponseDto,
} from './dto/user-response.dto.js';

const BCRYPT_ROUNDS = 12;

function isPrismaErrorCode(error: unknown, code: string): boolean {
  return (
    typeof error === 'object' &&
    error !== null &&
    'code' in error &&
    (error as { code?: unknown }).code === code
  );
}

@Injectable()
export class UsersService {
  constructor(private readonly prisma: PrismaService) {}

  async findByIdRecord(userId: string): Promise<User | null> {
    return this.prisma.user.findUnique({
      where: { userId },
    });
  }

  async findByEmailOrUsername(identifier: string): Promise<User | null> {
    const trimmed = identifier.trim();
    if (trimmed.includes('@')) {
      return this.prisma.user.findFirst({
        where: {
          email: {
            equals: trimmed.toLowerCase(),
            mode: 'insensitive',
          },
        },
      });
    }

    return this.prisma.user.findFirst({
      where: {
        username: {
          equals: trimmed,
          mode: 'insensitive',
        },
      },
    });
  }

  async createUser(data: {
    username: string;
    email: string;
    passwordHash: string;
    name: string;
    dateOfBirth?: Date | null;
  }): Promise<User> {
    const normalizedEmail = data.email.trim().toLowerCase();
    const trimmedUsername = data.username.trim();

    const existing = await this.prisma.user.findFirst({
      where: {
        OR: [
          { email: { equals: normalizedEmail, mode: 'insensitive' } },
          { username: { equals: trimmedUsername, mode: 'insensitive' } },
        ],
      },
    });
    if (existing) {
      throw new ConflictException('Username or email already in use');
    }

    try {
      return await this.prisma.user.create({
        data: {
          username: trimmedUsername,
          email: normalizedEmail,
          passwordHash: data.passwordHash,
          name: data.name.trim(),
          ...(data.dateOfBirth !== undefined
            ? { dateOfBirth: data.dateOfBirth }
            : {}),
        },
      });
    } catch (error) {
      if (isPrismaErrorCode(error, 'P2002')) {
        throw new ConflictException('Username or email already in use');
      }
      throw error;
    }
  }

  async updateRefreshTokenHash(
    userId: string,
    refreshTokenHash: string | null,
  ): Promise<void> {
    await this.prisma.user.update({
      where: { userId },
      data: { refreshTokenHash },
    });
  }

  async getOwnProfile(userId: string): Promise<UserResponseDto> {
    const user = await this.findByIdRecord(userId);
    if (!user) {
      throw new NotFoundException('User not found');
    }
    return UserResponseDto.fromEntity(user);
  }

  async getPublicProfile(userId: string): Promise<PublicUserResponseDto> {
    const user = await this.findByIdRecord(userId);
    if (!user) {
      throw new NotFoundException('User not found');
    }
    return PublicUserResponseDto.fromEntity(user);
  }

  async updateOwnProfile(
    userId: string,
    dto: UpdateProfileDto,
  ): Promise<UserResponseDto> {
    const existingUser = await this.findByIdRecord(userId);
    if (!existingUser) {
      throw new NotFoundException('User not found');
    }

    const normalizedEmail = dto.email?.trim().toLowerCase();
    const trimmedUsername = dto.username?.trim();

    if (normalizedEmail || trimmedUsername) {
      const orClauses: Array<Record<string, unknown>> = [];
      if (normalizedEmail) {
        orClauses.push({
          email: { equals: normalizedEmail, mode: 'insensitive' },
        });
      }
      if (trimmedUsername) {
        orClauses.push({
          username: { equals: trimmedUsername, mode: 'insensitive' },
        });
      }

      const conflict = await this.prisma.user.findFirst({
        where: {
          OR: orClauses,
          NOT: { userId },
        },
      });
      if (conflict) {
        throw new ConflictException('Username or email already in use');
      }
    }

    const updateData: {
      username?: string;
      email?: string;
      name?: string;
      dateOfBirth?: Date | null;
    } = {};

    if (trimmedUsername !== undefined) {
      updateData.username = trimmedUsername;
    }
    if (normalizedEmail !== undefined) {
      updateData.email = normalizedEmail;
    }
    if (dto.name !== undefined) {
      updateData.name = dto.name.trim();
    }
    if (dto.dateOfBirth !== undefined) {
      updateData.dateOfBirth =
        dto.dateOfBirth === null ? null : new Date(dto.dateOfBirth);
    }

    try {
      const updated = await this.prisma.user.update({
        where: { userId },
        data: updateData,
      });
      return UserResponseDto.fromEntity(updated);
    } catch (error) {
      if (isPrismaErrorCode(error, 'P2002')) {
        throw new ConflictException('Username or email already in use');
      }
      throw error;
    }
  }

  async changePassword(userId: string, dto: ChangePasswordDto): Promise<void> {
    const user = await this.findByIdRecord(userId);
    if (!user) {
      throw new NotFoundException('User not found');
    }

    const matchesCurrent = await bcrypt.compare(
      dto.currentPassword,
      user.passwordHash,
    );
    if (!matchesCurrent) {
      throw new UnauthorizedException('Current password is incorrect');
    }

    if (dto.newPassword === dto.currentPassword) {
      throw new BadRequestException(
        'New password must be different from current password',
      );
    }

    const newHash = await bcrypt.hash(dto.newPassword, BCRYPT_ROUNDS);
    await this.prisma.user.update({
      where: { userId },
      data: {
        passwordHash: newHash,
        refreshTokenHash: null,
      },
    });
  }
}
