# Loopy Backend — Team Handoff & Developer Guide

This document summarizes everything implemented so far on `loopy-backend`, how to set up and run the backend locally, the API contracts ready for the Kotlin Android app, and the exact conventions for continuing the remaining backend modules.

---

## 1. Current Progress Snapshot

### Completed Modules
- **Global Backend Foundation (`src/common/`, `src/main.ts`):**
  - Global `/api/v1` route prefix (`setupApp` in `src/common/setup-app.ts`).
  - Global `ValidationPipe` (`whitelist: true`, `forbidNonWhitelisted: true`, `transform: true`).
  - Global `ClassSerializerInterceptor` (strips non-exposed/secret fields like `passwordHash` and `refreshTokenHash` from every response).
  - Global `JwtAuthGuard` + `RolesGuard` registered via `APP_GUARD` in `AppModule`.
- **Categories (`src/categories/`):** Full CRUD, UUID v4 validation, case-insensitive duplicate protection, foreign-key item deletion protection, public reads, and Admin-only writes.
- **Authentication (`src/auth/`):** Registration, login (by email or username), short-lived access JWT (`15m`) + rotated refresh JWT (`7d`, SHA-256 + `bcrypt` hashed in DB), and server-side logout.
- **Users (`src/users/`):** View own profile, edit own profile, change password (with automatic refresh token revocation), and view public seller profile.
- **Addresses (`src/addresses/`):** List, view, create, edit, delete, and select primary (`isDefault`) shipping address with strict user-ownership (IDOR) checks and PostgreSQL transactional row locking.

### Test & Build Status
- **54/54** unit & Supertest HTTP integration tests passing (`npm test`)
- **2/2** e2e tests passing (`npm run test:e2e`)
- **0** lint warnings/errors (`npm run lint` via `oxlint`)
- Clean production build (`npm run build`)

---

## 2. Local Setup Guide (After Pulling the Branch)

### Step 1: Install Dependencies
Run inside `loopy-backend/`:
```bash
cd loopy-backend
npm install --legacy-peer-deps
```

### Step 2: Create `loopy-backend/.env`
Create a `.env` file inside `loopy-backend/` with your Supabase connection string and JWT secrets:
```env
DATABASE_URL="postgresql://postgres.<project-ref>:<password>@aws-0-<region>.pooler.supabase.com:5432/postgres"
JWT_SECRET="replace-with-random-access-secret-at-least-32-chars"
JWT_REFRESH_SECRET="replace-with-different-refresh-secret-at-least-32-chars"
JWT_EXPIRES_IN="15m"
JWT_REFRESH_EXPIRES_IN="7d"
PORT=3000
```

### Step 3: Generate Prisma Client & Apply Migrations
Because this project uses **Prisma 7** with `prisma7.config.ts`, always pass `--config prisma7.config.ts`:
```bash
# Generate TypeScript Prisma Client into src/generated/prisma
npx prisma generate --config prisma7.config.ts

# Apply pending SQL migrations to Supabase PostgreSQL
npx prisma migrate deploy --config prisma7.config.ts
```

### Step 4: Run, Test, and Lint
```bash
# Start NestJS in watch mode (http://localhost:3000/api/v1)
npm run start:dev

# Run unit + HTTP controller integration tests (mocked Prisma, works offline)
npm test

# Run e2e tests
npm run test:e2e

# Run linter and TypeScript build
npm run lint
npm run build
```

---

## 3. Database & Schema Updates Made

In `prisma/schema.prisma` and `prisma/migrations/20261201140000_add_user_role_and_refresh_token/migration.sql`:
1. **`enum Role { USER, ADMIN }`** and **`Users.role`** (defaults to `USER`): Enables Admin-only endpoints (`@Roles(Role.ADMIN)`) for category management and upcoming manual payment verification.
2. **`Users.refresh_token_hash`** (nullable `VARCHAR`): Stores the SHA-256 + `bcrypt` hash of the user's active refresh token so `POST /api/v1/auth/logout` and password changes revoke sessions server-side.
3. **`Addresses_one_default_per_user_idx`**: Partial unique index (`ON "Addresses"("user_id") WHERE "is_default" = true`) guaranteeing at most one primary address per user at the database level.

> **How to make an account an Admin for testing:**
> Register a normal user via `POST /api/v1/auth/register`, then run in the Supabase SQL Editor:
> ```sql
> UPDATE "Users" SET "role" = 'ADMIN' WHERE "email" = 'admin@example.com';
> ```

---

## 4. Implemented API Reference (For Android & Backend)

Base URL: `/api/v1`  
Authenticated routes require header: `Authorization: Bearer <accessToken>`

### 4.1 Categories (`/api/v1/categories`)

| Method | Endpoint | Auth | Request Body | Success Response | Error Codes |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `GET` | `/api/v1/categories` | Public | — | `200` `[{ categoryId, categoryName }]` (sorted A–Z) | — |
| `GET` | `/api/v1/categories/:id` | Public | — | `200` `{ categoryId, categoryName }` | `400` invalid UUID, `404` not found |
| `POST` | `/api/v1/categories` | `ADMIN` | `{ "categoryName": "Shoes" }` (2–100 chars, trimmed) | `201` `{ categoryId, categoryName }` | `400` invalid input, `401`/`403` auth, `409` duplicate |
| `PATCH` | `/api/v1/categories/:id` | `ADMIN` | `{ "categoryName": "Sneakers" }` | `200` `{ categoryId, categoryName }` | `400`, `401`/`403`, `404`, `409` |
| `DELETE` | `/api/v1/categories/:id` | `ADMIN` | — | `204` No Content | `401`/`403`, `404`, `409` (if items still reference it) |

### 4.2 Authentication (`/api/v1/auth`)

| Method | Endpoint | Auth | Request Body | Success Response | Error Codes |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `POST` | `/api/v1/auth/register` | Public | `{ "username", "email", "password", "name", "dateOfBirth"? }` | `201` `{ accessToken, refreshToken, user }` | `400` validation, `409` username/email taken |
| `POST` | `/api/v1/auth/login` | Public | `{ "identifier", "password" }` (`identifier` = email **or** username) | `200` `{ accessToken, refreshToken, user }` | `400` validation, `401` invalid credentials |
| `POST` | `/api/v1/auth/refresh` | Public | `{ "refreshToken" }` | `200` `{ accessToken, refreshToken }` (rotates refresh token) | `400` validation, `401` invalid/revoked/expired |
| `POST` | `/api/v1/auth/logout` | Bearer JWT | — | `204` No Content (clears `refresh_token_hash`) | `401` unauthorized |

**Validation rules on Registration / Password:**
- `username`: 3–30 chars, letters/numbers/underscores only (`/^[a-zA-Z0-9_]+$/`).
- `email`: valid email, normalized to lowercase.
- `password`: 8–72 chars, must contain at least 1 uppercase letter, 1 lowercase letter, and 1 digit.
- `dateOfBirth` (optional): valid calendar ISO date (`YYYY-MM-DD`), cannot be a future date or invalid date (e.g., `2004-02-31` is rejected).

### 4.3 Users (`/api/v1/users`)

| Method | Endpoint | Auth | Request Body | Success Response | Error Codes |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `GET` | `/api/v1/users/me` | Bearer JWT | — | `200` `{ userId, username, email, name, dateOfBirth, role, createdAt }` | `401`, `404` |
| `PATCH` | `/api/v1/users/me` | Bearer JWT | `{ "username"?, "email"?, "name"?, "dateOfBirth"? }` (`dateOfBirth` accepts `null` to clear) | `200` updated `UserResponseDto` | `400` validation, `401`, `409` duplicate |
| `PATCH` | `/api/v1/users/me/password` | Bearer JWT | `{ "currentPassword", "newPassword" }` | `204` No Content (also revokes refresh token) | `400` same/weak password, `401` wrong current password |
| `GET` | `/api/v1/users/:id` | Public | — | `200` `{ userId, username, name, createdAt }` (hides private fields) | `400` invalid UUID, `404` |

### 4.4 Addresses (`/api/v1/users/me/addresses`)

| Method | Endpoint | Auth | Request Body | Success Response | Error Codes |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `GET` | `/api/v1/users/me/addresses` | Bearer JWT | — | `200` `[AddressResponseDto]` (primary first) | `401` |
| `GET` | `/api/v1/users/me/addresses/:addressId` | Bearer JWT | — | `200` `{ addressId, userId, addressValue, latitude, longitude, placeId, isDefault }` | `400`, `401`, `404` (if missing or another user's) |
| `POST` | `/api/v1/users/me/addresses` | Bearer JWT | `{ "addressValue", "latitude"?, "longitude"?, "placeId"?, "isDefault"? }` | `201` `AddressResponseDto` (1st address auto-becomes `isDefault: true`) | `400` (e.g., lone lat without lng), `401` |
| `PATCH` | `/api/v1/users/me/addresses/:addressId` | Bearer JWT | `{ "addressValue"?, "latitude"?, "longitude"?, "placeId"?, "isDefault"? }` | `200` `AddressResponseDto` | `400` (e.g., unsetting active primary), `401`, `404` |
| `PATCH` | `/api/v1/users/me/addresses/:addressId/default` | Bearer JWT | — | `200` `AddressResponseDto` (`isDefault: true`) | `400`, `401`, `404` |
| `DELETE` | `/api/v1/users/me/addresses/:addressId` | Bearer JWT | — | `204` No Content (promotes remaining address if primary was deleted) | `400`, `401`, `404` |

---

## 5. Conventions for Building Upcoming Modules

When adding new modules (`src/items/`, `src/orders/`, `src/rentals/`, `src/payments/`, etc.), follow these project patterns so everything integrates seamlessly:

### 1. Always Use `.js` Extensions on Relative Imports
`package.json` uses `"type": "module"` and `tsconfig.json` uses `"module": "nodenext"`. Every relative import in TypeScript **must** end with `.js`:
```ts
// Correct
import { PrismaService } from '../prisma/prisma.service.js';
```

### 2. Using Auth & Role Decorators (`src/common/`)
Because `JwtAuthGuard` and `RolesGuard` are registered globally in `AppModule`, **all endpoints require a valid Bearer JWT automatically**.
- **Public endpoint** (e.g., marketplace search/item detail):
  ```ts
  import { Public } from '../common/decorators/public.decorator.js';

  @Public()
  @Get()
  findAll() { ... }
  ```
- **Authenticated user info** inside any controller:
  ```ts
  import { CurrentUser } from '../common/decorators/current-user.decorator.js';
  import type { AuthenticatedUser } from '../common/interfaces/authenticated-user.interface.js';

  @Post()
  create(@CurrentUser() user: AuthenticatedUser, @Body() dto: CreateItemDto) {
    // user = { userId, username, email, role }
  }
  ```
- **Admin-only endpoint** (e.g., verifying manual payment proofs):
  ```ts
  import { Roles } from '../common/decorators/roles.decorator.js';
  import { Role } from '../common/enums/role.enum.js';

  @Roles(Role.ADMIN)
  @Patch(':paymentId/verify')
  verify(@CurrentUser() admin: AuthenticatedUser, ...) { ... }
  ```

### 3. Input & Response DTO Best Practices
- **Input DTOs:** On optional **non-nullable** `PATCH` fields, use `@ValidateIf((_obj, value) => value !== undefined)` instead of `@IsOptional()` so explicit `null` values from mobile clients return `400 Bad Request` rather than bypassing validation and crashing Prisma.
- **Response DTOs:** Never return raw Prisma models directly from controllers. Wrap responses in a class decorated with `@Exclude()` and `@Expose()` (convert Prisma `Decimal` columns with `Number(val)` so JSON responses emit clean numbers).

### 4. Reusing Existing Services
- `PrismaModule` is `@Global()`, so `PrismaService` can be injected into any service without importing `PrismaModule`.
- `UsersModule` exports `UsersService` and `AddressesModule` exports `AddressesService` — import those modules into `OrdersModule` / `RentalsModule` when snapshotting buyer/renter addresses.

---

## 6. Roadmap: Where to Continue Next

Suggested order for the remaining backend modules based on `MTS AoL Sem 5.md`:

1. **Marketplace & Item Management (`src/items/`)**
   - Create/update/deactivate listings (`SALE`, `RENT`, `BOTH`), manage `Item_Images` (Supabase Storage URLs) and `Specifications`.
   - Auto-calculate daily `rental_price = 10%` of `original_price` when `RENT` or `BOTH` is selected.
   - Public search & filter (`name`, `category`, `minPrice`, `maxPrice`, `transactionType`) + item detail view.
   - Block destructive edits/deactivation when an item has active orders or rentals.
2. **Orders & Rentals (`src/orders/`, `src/rentals/`)**
   - Purchase checkout (`POST /api/v1/orders`) and Rental checkout (`GET /api/v1/items/:itemId/availability`, `POST /api/v1/rentals`).
   - Enforce non-overlapping rental date checks and set `payment_deadline = now + 24 hours` (`PENDING_PAYMENT`).
   - Include **Seller/Owner incoming views** (e.g., `GET /api/v1/orders/incoming` and `GET /api/v1/rentals/incoming`) alongside buyer/renter `/me` history routes.
3. **Payments (`src/payments/`)**
   - Manual payment proof submission (`POST /api/v1/payments` with `proofUrl`) transitioning status to `PENDING_VERIFICATION`.
   - Admin endpoints (`GET /api/v1/payments?status=PENDING_VERIFICATION`, `PATCH /api/v1/payments/:paymentId/verify`, `PATCH /api/v1/payments/:paymentId/reject`) protected with `@Roles(Role.ADMIN)`.
   - Scheduled job (`@nestjs/schedule`) to auto-cancel unpaid orders/rentals past their 24-hour `payment_deadline`.
4. **Shipments (`src/shipments/`)**
   - Seller outgoing shipment tracking input (`PAID`/`PROCESSING` → `SHIPPED`), buyer/renter `confirm-received` (`DELIVERED` / `ACTIVE`), renter `return-shipment`, and owner `confirm-return` (`RETURNED`).
5. **Rental Extensions & Penalties (`src/extensions/`, `src/penalties/`)**
   - Renter extension request + schedule conflict check + owner approve/reject + extension payment.
   - Late return calculation (`5%` of rental price per late hour) and damaged/lost item obligation (`original_price`), blocking rental `COMPLETED` until paid.
6. **Cancellations, Refunds, Reviews, & Notifications (`src/cancellations/`, `src/refunds/`, `src/reviews/`, `src/notifications/`)**
   - Cancellation eligibility & refund tracking, completed-transaction review validation (`Reviews` linked to item/order/rental), and in-app transaction notifications.
