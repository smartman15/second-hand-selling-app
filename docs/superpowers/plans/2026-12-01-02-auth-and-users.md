# Authentication & Users Modules Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Implement secure user registration, login (by email or username), token refresh, server-side logout, global JWT + RBAC route protection, and user profile viewing/updating/password changes.

**Architecture:** `UsersModule` owns user persistence and profile endpoints (`GET/PATCH /users/me`, `PATCH /users/me/password`, public `GET /users/:id`) and exports `UsersService` without importing `AuthModule` (zero circular dependencies). `AuthModule` imports `UsersModule`, `PassportModule`, and `JwtModule`, issues short-lived access JWTs (`15m`) plus rotated refresh JWTs (`7d`, SHA-256 + bcrypt hashed in `Users.refresh_token_hash`), and registers global `JwtAuthGuard` and `RolesGuard` via `APP_GUARD` in `AppModule`.

**Tech Stack:** NestJS 12, `@nestjs/jwt`, `@nestjs/passport`, `passport`, `passport-jwt`, `bcrypt`, `class-validator`, `class-transformer`, Prisma 7, Vitest 4 + Supertest.

**Spec:** `MTS AoL Sem 5.md` (Process 1.1 Registration & Login lines 61–95, `Users` table lines 698–711, Auth endpoints lines 1095–1102, Implementation Notes line 1343)

## Global Constraints

- Prerequisite: Plan 1 (`docs/superpowers/plans/2026-12-01-01-categories.md`) is completed (`Role`, `@Public()`, `@Roles()`, `RolesGuard`, `setupApp`, and `User.role` / `User.refreshTokenHash` in Prisma Client exist).
- Working directory for all `npm`, `npx`, and `vitest` commands is `loopy-backend/`.
- Every relative TypeScript import MUST end in `.js` (`"module": "nodenext"`).
- Passwords MUST be hashed with `bcrypt` (cost factor 12) and NEVER returned in any API response; `refreshTokenHash` MUST also NEVER be returned in any API response.
- Refresh tokens MUST be pre-hashed with SHA-256 before `bcrypt.hash` / `bcrypt.compare` so JWT strings >72 bytes are never truncated by `bcrypt`.
- Login accepts either `email` or `username` (`MTS AoL Sem 5.md` line 79) via `identifier: string` and returns generic `401 Unauthorized ("Invalid credentials")` on failure.
- Global `APP_GUARD` order in `AppModule`: `JwtAuthGuard` first (populates `request.user` or allows `@Public()`), `RolesGuard` second (enforces `@Roles(...)`).

## Review Focus

1. Refresh token >72 bytes truncation in `bcrypt` — pre-hash refresh tokens with SHA-256 (`createHash('sha256')`) before `bcrypt.hash` / `bcrypt.compare` so distinct tokens with identical JWT prefixes never collide.
2. Token type confusion (using a `refresh` JWT as a `Bearer` access token or an `access` JWT on `/auth/refresh`) — embed `type: 'access' | 'refresh'` in JWT payloads and reject mismatched token types with `401 Unauthorized`.
3. Replaying a refresh token after `POST /api/v1/auth/logout` or `PATCH /api/v1/users/me/password` — both clear `refreshTokenHash` in `Users`, causing subsequent `/auth/refresh` calls to return `401 Unauthorized`.
4. Route shadowing & data leakage on `UsersController` — declare `/me` routes before `/:id`, and serialize `GET /api/v1/users/:id` through `PublicUserResponseDto` (exposing only `userId`, `username`, `name`, `createdAt`, hiding `email`, `dateOfBirth`, `role`, `passwordHash`, `refreshTokenHash`).
5. Email case sensitivity across register/login/profile update — normalize emails with `.trim().toLowerCase()` in DTO transforms and service lookups.

---

## File Structure

- Modify: `loopy-backend/package.json` — add `@nestjs/jwt`, `@nestjs/passport`, `passport`, `passport-jwt`, `bcrypt`, and dev types `@types/bcrypt`, `@types/passport-jwt`.
- Create: `loopy-backend/src/common/interfaces/authenticated-user.interface.ts` — `AuthenticatedUser` shape attached to `request.user`.
- Create: `loopy-backend/src/common/decorators/current-user.decorator.ts` — `@CurrentUser()` parameter decorator.
- Create: `loopy-backend/src/users/dto/user-response.dto.ts` — `UserResponseDto` (owner view) and `PublicUserResponseDto` (marketplace seller view).
- Create: `loopy-backend/src/users/dto/update-profile.dto.ts` — validated DTO for `PATCH /api/v1/users/me`.
- Create: `loopy-backend/src/users/dto/change-password.dto.ts` — validated DTO for `PATCH /api/v1/users/me/password`.
- Create: `loopy-backend/src/users/users.service.ts` & `users.service.spec.ts` — user persistence, uniqueness handling, profile updates, and password rotation.
- Create: `loopy-backend/src/users/users.controller.ts` & `users.controller.spec.ts` — `/users/me`, `/users/me/password`, and public `/users/:id` endpoints.
- Create: `loopy-backend/src/users/users.module.ts` — exports `UsersService`.
- Create: `loopy-backend/src/auth/dto/register.dto.ts`, `login.dto.ts`, `refresh-token.dto.ts`, `auth-response.dto.ts` — validated Auth DTOs.
- Create: `loopy-backend/src/auth/interfaces/jwt-payload.interface.ts` — `AccessJwtPayload` and `RefreshJwtPayload`.
- Create: `loopy-backend/src/auth/strategies/jwt.strategy.ts` — Passport JWT strategy validating `type === 'access'` and active user existence.
- Create: `loopy-backend/src/auth/guards/jwt-auth.guard.ts` — global-ready guard honoring `@Public()`.
- Create: `loopy-backend/src/auth/auth.service.ts` & `auth.service.spec.ts` — register, login, refresh rotation, logout, SHA-256 + bcrypt hashing.
- Create: `loopy-backend/src/auth/auth.controller.ts` & `auth.controller.spec.ts` — `/auth/register`, `/auth/login`, `/auth/refresh`, `/auth/logout` + end-to-end guard integration test (including Categories RBAC check).
- Create: `loopy-backend/src/auth/auth.module.ts` — wires `JwtModule`, `PassportModule`, `UsersModule`.
- Modify: `loopy-backend/src/app.module.ts` — imports `UsersModule` and `AuthModule`, registers global `APP_GUARD` for `JwtAuthGuard` and `RolesGuard`.

---

### Task 1: Auth Dependencies, `AuthenticatedUser` Decorator, and `UsersService`

**Files:**
- Modify: `loopy-backend/package.json`
- Create: `loopy-backend/src/common/interfaces/authenticated-user.interface.ts`
- Create: `loopy-backend/src/common/decorators/current-user.decorator.ts`
- Create: `loopy-backend/src/users/dto/user-response.dto.ts`
- Create: `loopy-backend/src/users/dto/update-profile.dto.ts`
- Create: `loopy-backend/src/users/dto/change-password.dto.ts`
- Create: `loopy-backend/src/users/users.service.ts`
- Create: `loopy-backend/src/users/users.service.spec.ts`

**Interfaces:**
- Consumes: `PrismaService` (`this.prisma.user`), `Role` (`src/common/enums/role.enum.ts`).
- Produces:
  - `AuthenticatedUser { userId: string; username: string; email: string; role: Role }`
  - `CurrentUser()` decorator (`src/common/decorators/current-user.decorator.ts`)
  - `UserResponseDto` (`userId`, `username`, `email`, `name`, `dateOfBirth`, `role`, `createdAt`; static `fromEntity(user)`)
  - `PublicUserResponseDto` (`userId`, `username`, `name`, `createdAt`; static `fromEntity(user)`)
  - `UpdateProfileDto { username?: string; email?: string; name?: string; dateOfBirth?: string | null }`
  - `ChangePasswordDto { currentPassword: string; newPassword: string }`
  - `UsersService`:
    - `findByIdRecord(userId: string): Promise<User | null>`
    - `findByEmailOrUsername(identifier: string): Promise<User | null>`
    - `createUser(data: { username: string; email: string; passwordHash: string; name: string; dateOfBirth?: Date | null }): Promise<User>`
    - `updateRefreshTokenHash(userId: string, refreshTokenHash: string | null): Promise<void>`
    - `getOwnProfile(userId: string): Promise<UserResponseDto>`
    - `getPublicProfile(userId: string): Promise<PublicUserResponseDto>`
    - `updateOwnProfile(userId: string, dto: UpdateProfileDto): Promise<UserResponseDto>`
    - `changePassword(userId: string, dto: ChangePasswordDto): Promise<void>`

- [ ] **Step 1: Install JWT, Passport, and bcrypt packages**

Run (in `loopy-backend/`):
`npm install @nestjs/jwt @nestjs/passport passport passport-jwt bcrypt && npm install -D @types/bcrypt @types/passport-jwt`
*(If npm reports a peerDependency conflict against `@nestjs/common@^12`, rerun with `--legacy-peer-deps`.)*
Expected: packages install with exit code 0.

- [ ] **Step 2: Write failing unit tests in `loopy-backend/src/users/users.service.spec.ts`**

Test cases with mocked `PrismaService`:
1. `createUser` normalizes email to lowercase, stores record, and maps Prisma `P2002` or existing email/username to `ConflictException('Username or email already in use')`.
2. `findByEmailOrUsername` matches email case-insensitively (`'User@Mail.com'`) when input contains `'@'`, or matches username case-insensitively when input has no `'@'`.
3. `getOwnProfile` returns `UserResponseDto` without `passwordHash` or `refreshTokenHash`; throws `NotFoundException('User not found')` if missing.
4. `getPublicProfile` returns `PublicUserResponseDto` containing only `userId`, `username`, `name`, `createdAt` (no `email`, `dateOfBirth`, `role`, `passwordHash`, `refreshTokenHash`).
5. `updateOwnProfile` updates allowed fields, converts `dateOfBirth` ISO string to `Date`, and throws `ConflictException('Username or email already in use')` on `P2002`.
6. `changePassword` throws `UnauthorizedException('Current password is incorrect')` when `bcrypt.compare` fails, throws `BadRequestException('New password must be different from current password')` when identical, and when valid hashes `newPassword` with `bcrypt` and sets `refreshTokenHash: null`.

- [ ] **Step 3: Run unit tests to verify they fail**

Run (in `loopy-backend/`): `npx vitest run src/users/users.service.spec.ts`
Expected: FAIL (`users.service.js` not found).

- [ ] **Step 4: Implement `AuthenticatedUser`, `@CurrentUser()`, User DTOs, and `UsersService`**

Implement:
- `AuthenticatedUser` interface and `@CurrentUser()` decorator reading `ctx.switchToHttp().getRequest().user`.
- `UserResponseDto` and `PublicUserResponseDto` with class-level `@Exclude()` and property-level `@Expose()`.
- `UpdateProfileDto`:
  - `username?`: trimmed, 3–30 chars, `/^[a-zA-Z0-9_]+$/`
  - `email?`: trimmed + lowercased, `@IsEmail()`, max 255
  - `name?`: trimmed, 2–100 chars
  - `dateOfBirth?`: `@ValidateIf((_, v) => v !== null)` + `@IsDateString()`
- `ChangePasswordDto`:
  - `currentPassword`: `@IsString()`, `@IsNotEmpty()`, `@MaxLength(72)`
  - `newPassword`: `@IsString()`, `@MinLength(8)`, `@MaxLength(72)`, `@Matches(/^(?=.*[a-z])(?=.*[A-Z])(?=.*\d)/, { message: 'Password must contain uppercase, lowercase, and number' })`
- `UsersService` implementing all 8 methods from the Interfaces block (`bcrypt.hash(dto.newPassword, 12)`).

- [ ] **Step 5: Run unit tests to verify they pass**

Run (in `loopy-backend/`): `npx vitest run src/users/users.service.spec.ts`
Expected: PASS.

- [ ] **Step 6: Commit**

```bash
git add loopy-backend/package.json loopy-backend/package-lock.json loopy-backend/src/common/interfaces/ loopy-backend/src/common/decorators/current-user.decorator.ts loopy-backend/src/users/dto/ loopy-backend/src/users/users.service.ts loopy-backend/src/users/users.service.spec.ts
git commit -m "feat(users): add user DTOs, profile service, and password rotation"
```

---

### Task 2: `AuthService`, JWT Strategy, and `JwtAuthGuard`

**Files:**
- Create: `loopy-backend/src/auth/interfaces/jwt-payload.interface.ts`
- Create: `loopy-backend/src/auth/dto/register.dto.ts`
- Create: `loopy-backend/src/auth/dto/login.dto.ts`
- Create: `loopy-backend/src/auth/dto/refresh-token.dto.ts`
- Create: `loopy-backend/src/auth/dto/auth-response.dto.ts`
- Create: `loopy-backend/src/auth/strategies/jwt.strategy.ts`
- Create: `loopy-backend/src/auth/guards/jwt-auth.guard.ts`
- Create: `loopy-backend/src/auth/auth.service.ts`
- Create: `loopy-backend/src/auth/auth.service.spec.ts`

**Interfaces:**
- Consumes: `UsersService`, `UserResponseDto`, `AuthenticatedUser`, `IS_PUBLIC_KEY`, `ConfigService`, `JwtService`.
- Produces:
  - `AccessJwtPayload { sub: string; username: string; role: Role; type: 'access' }`
  - `RefreshJwtPayload { sub: string; jti: string; type: 'refresh' }`
  - `RegisterDto { username: string; email: string; password: string; name: string; dateOfBirth?: string }`
  - `LoginDto { identifier: string; password: string }`
  - `RefreshTokenDto { refreshToken: string }`
  - `AuthTokensDto { accessToken: string; refreshToken: string }`
  - `AuthResponseDto { accessToken: string; refreshToken: string; user: UserResponseDto }`
  - `JwtStrategy` (`validate(payload: AccessJwtPayload): Promise<AuthenticatedUser>`)
  - `JwtAuthGuard` (`canActivate(context: ExecutionContext)`)
  - `AuthService`:
    - `register(dto: RegisterDto): Promise<AuthResponseDto>`
    - `login(dto: LoginDto): Promise<AuthResponseDto>`
    - `refresh(dto: RefreshTokenDto): Promise<AuthTokensDto>`
    - `logout(userId: string): Promise<void>`

- [ ] **Step 1: Write failing unit tests in `loopy-backend/src/auth/auth.service.spec.ts`**

Test cases using real `JwtService` + mocked `UsersService` + `ConfigService` (`JWT_SECRET`, `JWT_REFRESH_SECRET`):
1. `register` hashes password with `bcrypt`, creates user, stores SHA-256+bcrypt hash of refresh token, and returns `{ accessToken, refreshToken, user }` without `passwordHash` or `refreshTokenHash`.
2. `login` succeeds with either email (mixed case) or username, rotates `refreshTokenHash`, and throws `UnauthorizedException('Invalid credentials')` for unknown user or wrong password.
3. Two long (>120-char) refresh tokens sharing identical first 80 characters do NOT match each other's stored `refreshTokenHash` (proves SHA-256 pre-hash prevents `bcrypt` 72-byte truncation).
4. `refresh` issues new `{ accessToken, refreshToken }` and rotates `refreshTokenHash`; rejects an `access` token passed as `refreshToken` (`type !== 'refresh'`) with `UnauthorizedException`; rejects a refresh token after `logout(userId)` sets `refreshTokenHash = null`.
5. `JwtStrategy.validate` rejects payload with `type !== 'access'` or deleted user with `UnauthorizedException`, and returns `AuthenticatedUser` when valid.

- [ ] **Step 2: Run unit tests to verify they fail**

Run (in `loopy-backend/`): `npx vitest run src/auth/auth.service.spec.ts`
Expected: FAIL (`auth.service.js` not found).

- [ ] **Step 3: Implement Auth DTOs, `JwtStrategy`, `JwtAuthGuard`, and `AuthService`**

Key implementation details:
- Helper `sha256(token: string): string` using `node:crypto` `createHash('sha256').update(token).digest('hex')` prior to `bcrypt.hash(..., 10)` and `bcrypt.compare(...)`.
- `ConfigService` keys with safe test/dev fallbacks only if `ConfigService.get` is used, OR `getOrThrow<string>('JWT_SECRET')` and `getOrThrow<string>('JWT_REFRESH_SECRET')` (`JWT_EXPIRES_IN` default `'15m'`, `JWT_REFRESH_EXPIRES_IN` default `'7d'`). Use `getOrThrow` for secrets so production never runs with a hardcoded secret (`security-auth-jwt`).
- `LoginDto`: `identifier` (`@Transform` trim, `@IsString()`, `@IsNotEmpty()`, `@MaxLength(255)`), `password` (`@IsString()`, `@IsNotEmpty()`, `@MaxLength(72)`).
- `RegisterDto`: `username` (3–30 `/^[a-zA-Z0-9_]+$/`), `email` (lowercased `@IsEmail()`), `password` (8–72 chars, uppercase + lowercase + digit), `name` (2–100 chars), optional `dateOfBirth` (`@IsDateString()`).
- `JwtAuthGuard`: checks `Reflector.getAllAndOverride<boolean>(IS_PUBLIC_KEY, ...)`; if `true`, returns `true`; else calls `super.canActivate(context)`.

- [ ] **Step 4: Run unit tests to verify they pass**

Run (in `loopy-backend/`): `npx vitest run src/auth/auth.service.spec.ts`
Expected: PASS.

- [ ] **Step 5: Commit**

```bash
git add loopy-backend/src/auth/interfaces/ loopy-backend/src/auth/dto/ loopy-backend/src/auth/strategies/ loopy-backend/src/auth/guards/ loopy-backend/src/auth/auth.service.ts loopy-backend/src/auth/auth.service.spec.ts
git commit -m "feat(auth): implement JWT access/refresh service, strategy, and guard"
```

---

### Task 3: `UsersController`, `AuthController`, Module Wiring, and Global Guard Integration

**Files:**
- Create: `loopy-backend/src/users/users.controller.ts`
- Create: `loopy-backend/src/users/users.module.ts`
- Create: `loopy-backend/src/users/users.controller.spec.ts`
- Create: `loopy-backend/src/auth/auth.controller.ts`
- Create: `loopy-backend/src/auth/auth.module.ts`
- Create: `loopy-backend/src/auth/auth.controller.spec.ts`
- Modify: `loopy-backend/src/app.module.ts`
- Modify: `loopy-backend/test/app.e2e-spec.ts`

**Interfaces:**
- Consumes: `UsersService`, `AuthService`, `JwtStrategy`, `JwtAuthGuard`, `RolesGuard`, `setupApp`.
- Produces:
  - `POST /api/v1/auth/register` (`@Public()`, `201 AuthResponseDto`)
  - `POST /api/v1/auth/login` (`@Public()`, `200 AuthResponseDto`)
  - `POST /api/v1/auth/refresh` (`@Public()`, `200 AuthTokensDto`)
  - `POST /api/v1/auth/logout` (Bearer JWT, `204`)
  - `GET /api/v1/users/me` (Bearer JWT, `200 UserResponseDto`)
  - `PATCH /api/v1/users/me` (Bearer JWT, `200 UserResponseDto`)
  - `PATCH /api/v1/users/me/password` (Bearer JWT, `204`)
  - `GET /api/v1/users/:id` (`@Public()`, `200 PublicUserResponseDto`)
  - Global `APP_GUARD` enforcement of `JwtAuthGuard` + `RolesGuard` in `AppModule`

- [ ] **Step 1: Write failing HTTP integration tests in `users.controller.spec.ts` and `auth.controller.spec.ts`**

In `loopy-backend/src/auth/auth.controller.spec.ts` and `loopy-backend/src/users/users.controller.spec.ts` (booting `AppModule` with test `JWT_SECRET` / `JWT_REFRESH_SECRET` env vars and an in-memory mocked `PrismaService`):
1. `POST /api/v1/auth/register` validates weak password / bad email (`400`), registers valid user (`201`), and omits `passwordHash`/`refreshTokenHash`.
2. `POST /api/v1/auth/login` returns `200` with uppercase email `"USER@EXAMPLE.COM"` or username, and `401` on wrong password.
3. `GET /api/v1/users/me` returns `401` without token, `401` when given a `refreshToken` as Bearer token, and `200` with valid `accessToken`.
4. `GET /api/v1/users/:id` works without token (`200`) and omits `email`, `dateOfBirth`, `role`, `passwordHash`, `refreshTokenHash`.
5. `PATCH /api/v1/users/me` updates `name`/`username` (`200`); `PATCH /api/v1/users/me/password` returns `204` and invalidates existing `refreshToken` (`POST /api/v1/auth/refresh` -> `401`).
6. `POST /api/v1/auth/logout` returns `204` and subsequent `POST /api/v1/auth/refresh` returns `401`.
7. With global guards active in `AppModule`, `POST /api/v1/categories` returns `401` unauthenticated, `403` for `Role.USER` JWT, and `201` for `Role.ADMIN` JWT, while `GET /api/v1/categories` stays `200` unauthenticated.

- [ ] **Step 2: Run integration tests to verify they fail**

Run (in `loopy-backend/`): `npx vitest run src/auth/auth.controller.spec.ts src/users/users.controller.spec.ts`
Expected: FAIL (`auth.controller.js` and `users.controller.js` not found).

- [ ] **Step 3: Implement `UsersController`, `UsersModule`, `AuthController`, `AuthModule`, and wire `AppModule`**

- In `UsersController` (`@Controller('users')`): declare `@Get('me')`, `@Patch('me')`, `@Patch('me/password')` BEFORE `@Public() @Get(':id')` (`ParseUUIDPipe({ version: '4' })`).
- In `AuthController` (`@Controller('auth')`): implement `register`, `login` (`@HttpCode(HttpStatus.OK)`), `refresh` (`@HttpCode(HttpStatus.OK)`), `logout` (`@HttpCode(HttpStatus.NO_CONTENT)`).
- In `AuthModule`: configure `PassportModule.register({ defaultStrategy: 'jwt' })` and `JwtModule.register({})` (signing uses explicit secrets in `AuthService`), export `AuthService`.
- In `AppModule`: import `UsersModule` and `AuthModule`, register `{ provide: APP_GUARD, useClass: JwtAuthGuard }` and `{ provide: APP_GUARD, useClass: RolesGuard }`.
- In `test/app.e2e-spec.ts`: ensure `process.env.JWT_SECRET` and `process.env.JWT_REFRESH_SECRET` are set in test setup so `JwtStrategy` initializes cleanly without `.env`.

- [ ] **Step 4: Run full test, lint, and build suite to verify everything passes**

Run (in `loopy-backend/`): `npm test && npm run test:e2e && npm run lint && npm run build`
Expected: PASS (all unit/integration/e2e suites, oxlint, and `nest build` green).

- [ ] **Step 5: Commit**

```bash
git add loopy-backend/src/users/ loopy-backend/src/auth/ loopy-backend/src/app.module.ts loopy-backend/test/app.e2e-spec.ts
git commit -m "feat(auth,users): wire controllers, profile routes, and global JWT/RBAC guards"
```
