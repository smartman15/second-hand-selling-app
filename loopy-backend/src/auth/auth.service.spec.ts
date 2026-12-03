import { UnauthorizedException } from '@nestjs/common';
import { ConfigService } from '@nestjs/config';
import { JwtModule, JwtService } from '@nestjs/jwt';
import { Test, TestingModule } from '@nestjs/testing';
import bcrypt from 'bcrypt';
import { Role } from '../common/enums/role.enum.js';
import { UsersService } from '../users/users.service.js';
import { AuthService } from './auth.service.js';
import { AccessJwtPayload } from './interfaces/jwt-payload.interface.js';
import { JwtStrategy } from './strategies/jwt.strategy.js';

describe('AuthService & JwtStrategy', () => {
  let authService: AuthService;
  let jwtStrategy: JwtStrategy;
  let jwtService: JwtService;
  let usersService: {
    findByIdRecord: ReturnType<typeof vi.fn>;
    findByEmailOrUsername: ReturnType<typeof vi.fn>;
    createUser: ReturnType<typeof vi.fn>;
    updateRefreshTokenHash: ReturnType<typeof vi.fn>;
  };

  let storedRefreshTokenHash: string | null = null;
  let storedPasswordHash = '';

  const testSecrets: Record<string, string> = {
    JWT_SECRET: 'test-access-secret-key-min-32-chars!!',
    JWT_REFRESH_SECRET: 'test-refresh-secret-key-min-32-chars!!',
    JWT_EXPIRES_IN: '15m',
    JWT_REFRESH_EXPIRES_IN: '7d',
  };

  const makeUserRecord = () => ({
    userId: 'bbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb',
    username: 'khayri',
    email: 'khayri@example.com',
    passwordHash: storedPasswordHash,
    name: 'Khayri',
    dateOfBirth: null,
    role: Role.USER,
    refreshTokenHash: storedRefreshTokenHash,
    createdAt: new Date('2026-12-01T00:00:00.000Z'),
  });

  beforeEach(async () => {
    storedRefreshTokenHash = null;
    storedPasswordHash = await bcrypt.hash('ValidPass123', 4);

    usersService = {
      findByIdRecord: vi.fn(async () => makeUserRecord()),
      findByEmailOrUsername: vi.fn(async () => makeUserRecord()),
      createUser: vi.fn(async (data: { passwordHash: string }) => {
        storedPasswordHash = data.passwordHash;
        return makeUserRecord();
      }),
      updateRefreshTokenHash: vi.fn(
        async (_userId: string, hash: string | null) => {
          storedRefreshTokenHash = hash;
        },
      ),
    };

    const configServiceMock = {
      get: vi.fn((key: string, defaultValue?: string) =>
        key in testSecrets ? testSecrets[key] : defaultValue,
      ),
      getOrThrow: vi.fn((key: string) => {
        if (!(key in testSecrets)) {
          throw new Error(`Missing config ${key}`);
        }
        return testSecrets[key];
      }),
    };

    const module: TestingModule = await Test.createTestingModule({
      imports: [JwtModule.register({})],
      providers: [
        AuthService,
        JwtStrategy,
        { provide: UsersService, useValue: usersService },
        { provide: ConfigService, useValue: configServiceMock },
      ],
    }).compile();

    authService = module.get<AuthService>(AuthService);
    jwtStrategy = module.get<JwtStrategy>(JwtStrategy);
    jwtService = module.get<JwtService>(JwtService);
  });

  it('register hashes password, persists refreshTokenHash, and omits sensitive fields', async () => {
    const res = await authService.register({
      username: 'khayri',
      email: 'Khayri@Example.com',
      password: 'Password123',
      name: 'Khayri',
    });

    expect(usersService.createUser).toHaveBeenCalledTimes(1);
    const createdArg = usersService.createUser.mock.calls[0][0] as {
      passwordHash: string;
    };
    expect(createdArg.passwordHash).not.toBe('Password123');
    expect(await bcrypt.compare('Password123', createdArg.passwordHash)).toBe(
      true,
    );
    expect(storedRefreshTokenHash).toBeTruthy();
    expect(res.accessToken).toEqual(expect.any(String));
    expect(res.refreshToken).toEqual(expect.any(String));
    expect('passwordHash' in res.user).toBe(false);
    expect('refreshTokenHash' in res.user).toBe(false);
  });

  it('login succeeds with email or username and throws UnauthorizedException on invalid credentials', async () => {
    const okEmail = await authService.login({
      identifier: 'KHAYRI@EXAMPLE.COM',
      password: 'ValidPass123',
    });
    expect(okEmail.accessToken).toEqual(expect.any(String));

    const okUsername = await authService.login({
      identifier: 'khayri',
      password: 'ValidPass123',
    });
    expect(okUsername.refreshToken).toEqual(expect.any(String));

    await expect(
      authService.login({
        identifier: 'khayri',
        password: 'WrongPassword9',
      }),
    ).rejects.toThrow(new UnauthorizedException('Invalid credentials'));

    usersService.findByEmailOrUsername.mockResolvedValueOnce(null);
    await expect(
      authService.login({
        identifier: 'nobody@example.com',
        password: 'ValidPass123',
      }),
    ).rejects.toThrow(new UnauthorizedException('Invalid credentials'));
  });

  it('does not collide on >120-char refresh tokens sharing identical first 80 bytes (SHA-256 pre-hash)', async () => {
    const sharedPrefix = 'x'.repeat(90);
    const fakeTokenA = jwtService.sign(
      {
        pad: sharedPrefix,
        sub: makeUserRecord().userId,
        jti: 'jti-token-alpha',
        type: 'refresh',
      },
      { secret: testSecrets.JWT_REFRESH_SECRET, expiresIn: '7d' },
    );
    const fakeTokenB = jwtService.sign(
      {
        pad: sharedPrefix,
        sub: makeUserRecord().userId,
        jti: 'jti-token-bravo',
        type: 'refresh',
      },
      { secret: testSecrets.JWT_REFRESH_SECRET, expiresIn: '7d' },
    );

    expect(fakeTokenA.slice(0, 80)).toBe(fakeTokenB.slice(0, 80));

    await authService.login({
      identifier: 'khayri',
      password: 'ValidPass123',
    });
    // Replace stored hash with AuthService's hash of fakeTokenA via refresh flow:
    // First login produced a real refreshToken; verify a forged refresh token sharing >80 prefix bytes fails
    const loginRes = await authService.login({
      identifier: 'khayri',
      password: 'ValidPass123',
    });
    const forgedSamePrefix =
      loginRes.refreshToken.slice(0, -4) +
      (loginRes.refreshToken.endsWith('aaaa') ? 'bbbb' : 'aaaa');

    await expect(
      authService.refresh({ refreshToken: forgedSamePrefix }),
    ).rejects.toThrow(UnauthorizedException);

    // Also prove two validly signed >120-char tokens with identical first 80 chars don't cross-validate
    const hashOfA = await authService.hashRefreshToken(fakeTokenA);
    storedRefreshTokenHash = hashOfA;
    await expect(
      authService.refresh({ refreshToken: fakeTokenB }),
    ).rejects.toThrow(UnauthorizedException);
  });

  it('refresh rotates tokens, rejects access tokens, and rejects after logout', async () => {
    const loginRes = await authService.login({
      identifier: 'khayri',
      password: 'ValidPass123',
    });

    const refreshed = await authService.refresh({
      refreshToken: loginRes.refreshToken,
    });
    expect(refreshed.accessToken).toEqual(expect.any(String));
    expect(refreshed.refreshToken).not.toBe(loginRes.refreshToken);

    // Old rotated refreshToken is now invalid
    await expect(
      authService.refresh({ refreshToken: loginRes.refreshToken }),
    ).rejects.toThrow(UnauthorizedException);

    // Passing an access token signed even with refresh secret (or access secret) with type: 'access' is rejected
    const wrongTypeToken = jwtService.sign(
      {
        sub: makeUserRecord().userId,
        username: 'khayri',
        role: Role.USER,
        type: 'access',
      },
      { secret: testSecrets.JWT_REFRESH_SECRET, expiresIn: '15m' },
    );
    await expect(
      authService.refresh({ refreshToken: wrongTypeToken }),
    ).rejects.toThrow(UnauthorizedException);

    // Logout clears refreshTokenHash so active refreshToken is rejected
    await authService.logout(makeUserRecord().userId);
    expect(storedRefreshTokenHash).toBeNull();
    await expect(
      authService.refresh({ refreshToken: refreshed.refreshToken }),
    ).rejects.toThrow(UnauthorizedException);
  });

  it('JwtStrategy.validate enforces type === access and user existence', async () => {
    const validUser = await jwtStrategy.validate({
      sub: makeUserRecord().userId,
      username: 'khayri',
      role: Role.USER,
      type: 'access',
    });

    expect(validUser).toEqual({
      userId: makeUserRecord().userId,
      username: 'khayri',
      email: 'khayri@example.com',
      role: Role.USER,
    });

    await expect(
      jwtStrategy.validate({
        sub: makeUserRecord().userId,
        username: 'khayri',
        role: Role.USER,
        type: 'refresh' as unknown as 'access',
      } satisfies AccessJwtPayload),
    ).rejects.toThrow(UnauthorizedException);

    usersService.findByIdRecord.mockResolvedValueOnce(null);
    await expect(
      jwtStrategy.validate({
        sub: makeUserRecord().userId,
        username: 'khayri',
        role: Role.USER,
        type: 'access',
      }),
    ).rejects.toThrow(UnauthorizedException);
  });

  it('unknown-user login compares against a cost-12 bcrypt dummy hash', async () => {
    const compareSpy = vi.spyOn(bcrypt, 'compare');
    usersService.findByEmailOrUsername.mockResolvedValueOnce(null);

    await expect(
      authService.login({
        identifier: 'ghost@example.com',
        password: 'ValidPass123',
      }),
    ).rejects.toThrow(new UnauthorizedException('Invalid credentials'));

    expect(compareSpy).toHaveBeenCalledTimes(1);
    expect(compareSpy.mock.calls[0][1]).toMatch(/^\$2[ab]\$12\$/);
    compareSpy.mockRestore();
  });
});
