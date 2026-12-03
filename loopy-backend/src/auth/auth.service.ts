import { createHash, randomUUID } from 'node:crypto';
import { Injectable, UnauthorizedException } from '@nestjs/common';
import { ConfigService } from '@nestjs/config';
import { JwtService, JwtSignOptions } from '@nestjs/jwt';
import bcrypt from 'bcrypt';
import { Role } from '../common/enums/role.enum.js';
import type { User } from '../generated/prisma/client.js';
import { UserResponseDto } from '../users/dto/user-response.dto.js';
import { UsersService } from '../users/users.service.js';
import { AuthResponseDto, AuthTokensDto } from './dto/auth-response.dto.js';
import { LoginDto } from './dto/login.dto.js';
import { RefreshTokenDto } from './dto/refresh-token.dto.js';
import { RegisterDto } from './dto/register.dto.js';
import {
  AccessJwtPayload,
  RefreshJwtPayload,
} from './interfaces/jwt-payload.interface.js';

const PASSWORD_BCRYPT_ROUNDS = 12;
const REFRESH_BCRYPT_ROUNDS = 10;
const DUMMY_PASSWORD_HASH =
  '$2b$12$XwErENnZEdUpWQfFCWpvC.ux2bpAi5Y.XRnbN6zW8f2ufLVP9KmG6';

function sha256Hex(input: string): string {
  return createHash('sha256').update(input).digest('hex');
}

@Injectable()
export class AuthService {
  constructor(
    private readonly usersService: UsersService,
    private readonly jwtService: JwtService,
    private readonly configService: ConfigService,
  ) {}

  async hashRefreshToken(refreshToken: string): Promise<string> {
    return bcrypt.hash(sha256Hex(refreshToken), REFRESH_BCRYPT_ROUNDS);
  }

  private async verifyRefreshTokenHash(
    refreshToken: string,
    storedHash: string,
  ): Promise<boolean> {
    return bcrypt.compare(sha256Hex(refreshToken), storedHash);
  }

  private async issueTokensForUser(user: User): Promise<AuthTokensDto> {
    const accessSecret = this.configService.getOrThrow<string>('JWT_SECRET');
    const refreshSecret =
      this.configService.getOrThrow<string>('JWT_REFRESH_SECRET');
    const accessExpiresIn = this.configService.get<string>(
      'JWT_EXPIRES_IN',
      '15m',
    ) as JwtSignOptions['expiresIn'];
    const refreshExpiresIn = this.configService.get<string>(
      'JWT_REFRESH_EXPIRES_IN',
      '7d',
    ) as JwtSignOptions['expiresIn'];

    const accessPayload: AccessJwtPayload = {
      sub: user.userId,
      username: user.username,
      role: user.role as Role,
      type: 'access',
    };
    const refreshPayload: RefreshJwtPayload = {
      sub: user.userId,
      jti: randomUUID(),
      type: 'refresh',
    };

    const [accessToken, refreshToken] = await Promise.all([
      this.jwtService.signAsync(accessPayload, {
        secret: accessSecret,
        expiresIn: accessExpiresIn,
      }),
      this.jwtService.signAsync(refreshPayload, {
        secret: refreshSecret,
        expiresIn: refreshExpiresIn,
      }),
    ]);

    const refreshTokenHash = await this.hashRefreshToken(refreshToken);
    await this.usersService.updateRefreshTokenHash(
      user.userId,
      refreshTokenHash,
    );

    return new AuthTokensDto({ accessToken, refreshToken });
  }

  async register(dto: RegisterDto): Promise<AuthResponseDto> {
    const passwordHash = await bcrypt.hash(dto.password, PASSWORD_BCRYPT_ROUNDS);
    const createdUser = await this.usersService.createUser({
      username: dto.username,
      email: dto.email,
      passwordHash,
      name: dto.name,
      dateOfBirth: dto.dateOfBirth ? new Date(dto.dateOfBirth) : undefined,
    });

    const tokens = await this.issueTokensForUser(createdUser);
    return new AuthResponseDto({
      accessToken: tokens.accessToken,
      refreshToken: tokens.refreshToken,
      user: UserResponseDto.fromEntity(createdUser),
    });
  }

  async login(dto: LoginDto): Promise<AuthResponseDto> {
    const user = await this.usersService.findByEmailOrUsername(dto.identifier);
    if (!user) {
      await bcrypt.compare(dto.password, DUMMY_PASSWORD_HASH);
      throw new UnauthorizedException('Invalid credentials');
    }

    const passwordMatches = await bcrypt.compare(
      dto.password,
      user.passwordHash,
    );
    if (!passwordMatches) {
      throw new UnauthorizedException('Invalid credentials');
    }

    const tokens = await this.issueTokensForUser(user);
    return new AuthResponseDto({
      accessToken: tokens.accessToken,
      refreshToken: tokens.refreshToken,
      user: UserResponseDto.fromEntity(user),
    });
  }

  async refresh(dto: RefreshTokenDto): Promise<AuthTokensDto> {
    const refreshSecret =
      this.configService.getOrThrow<string>('JWT_REFRESH_SECRET');

    let payload: RefreshJwtPayload;
    try {
      payload = await this.jwtService.verifyAsync<RefreshJwtPayload>(
        dto.refreshToken,
        { secret: refreshSecret },
      );
    } catch {
      throw new UnauthorizedException('Invalid or expired refresh token');
    }

    if (!payload || payload.type !== 'refresh' || !payload.sub) {
      throw new UnauthorizedException('Invalid refresh token');
    }

    const user = await this.usersService.findByIdRecord(payload.sub);
    if (!user || !user.refreshTokenHash) {
      throw new UnauthorizedException('Refresh token revoked');
    }

    const matches = await this.verifyRefreshTokenHash(
      dto.refreshToken,
      user.refreshTokenHash,
    );
    if (!matches) {
      throw new UnauthorizedException('Invalid refresh token');
    }

    return this.issueTokensForUser(user);
  }

  async logout(userId: string): Promise<void> {
    await this.usersService.updateRefreshTokenHash(userId, null);
  }
}
