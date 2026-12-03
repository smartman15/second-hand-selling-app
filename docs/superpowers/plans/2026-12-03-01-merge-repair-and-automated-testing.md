# Merge Repair, Storage Hardening & Automated Unit Testing Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Restore full compilation and module registration lost during the `2885b55` merge, harden item-image deletion and private payment-proof storage security, and close automated unit/controller test gaps (`NotificationsModule`, `PenaltiesModule`, `PaymentsExpirationService`) per Section 3 of `loopy_backend_testing_plan_checklist.md`.

**Architecture:** Reconcile `package.json`, `prisma/schema.prisma`, and `src/app.module.ts` with all 20 NestJS modules and the `20261202170000_add_meetup_and_cod_fields` SQL migration, regenerate the Prisma 7 client, and fix storage path extraction/authorization defects in `StorageService`, `ItemsService`, and `PaymentsService`. Add dedicated Vitest unit and Supertest controller specs for every untested module before running full lint, build, and coverage verification.

**Tech Stack:** NestJS 12 (ESM `nodenext`), TypeScript 6, Prisma ORM 7 (`prisma7.config.ts`), `@supabase/supabase-js`, `class-validator`, `class-transformer`, Vitest 4 + `@vitest/coverage-v8` + Supertest, `oxlint`.

**Spec:** `loopy-backend/loopy_backend_testing_plan_checklist.md` (Sections 2, 3, 7 Priorities 1–4, Section 8 Rules) & `MTS AoL Sem 5.md`

## Global Constraints

- Working directory for all `npm`, `npx`, and `vitest` commands is `loopy-backend/` (git root is repository root `..`).
- Every relative TypeScript import in `loopy-backend/` MUST end with `.js` (`"type": "module"`, `"module": "nodenext"`).
- Always pass `--config prisma7.config.ts` to `npx prisma` commands.
- Never modify production data or share secrets/JWTs/service-role keys in logs, tests, or commits (Checklist Section 8 Rules 2 & 4).
- All unit and Supertest specs in this plan MUST mock `PrismaService`, `StorageService`, and external `fetch` calls so `npm test` runs deterministically offline without a `.env` file.

## Review Focus

1. Item image URLs containing query strings or URL-encoded characters (e.g., `https://.../storage/v1/object/public/item-images/items/<itemId>/pic%201.jpg?t=123`) passed to `DELETE /api/v1/items/:itemId/images/:imageId` — `StorageService.deleteItemImageByUrl` must strip `?query`/`#hash` and decode URI segments before calling `supabase.storage.from(bucket).remove([objectPath])`.
2. Relative storage path confirmed in `POST /api/v1/items/:itemId/images` (e.g., `{ imageUrl: "items/<otherItemId>/x.jpg" }` or `{ imageUrl: "items/<itemId>/../secret.jpg" }`) — reject cross-item or `..` traversal paths with `400 Bad Request`, and convert valid `items/<itemId>/...` paths to their public URL when `StorageService` is configured.
3. Cross-user private payment proof path hijacking in `POST /api/v1/payments` (User B submitting `proofUrl: "payments/<userA-id>/<uuid>.jpg"` then calling `GET /api/v1/payments/:id/proof-url` to mint a signed URL for User A's receipt) — reject non-HTTP relative `proofUrl` values that do not start with `payments/${userId}/` or that contain `..` with `400 Bad Request`.
4. Item owner calling `GET /api/v1/payments/:id` or `GET /api/v1/payments/:id/proof-url` for a rental-extension or late-penalty payment (`orderId === null` and `rentalId === null`) — `PaymentsService.findOneForUser` must include `rentalExtension.rental.ownerId` and `penalty.rental.ownerId` when resolving `relatedOwnerId` instead of rejecting the owner with `403 Forbidden`.
5. `NotificationsController` route shadowing and query boolean parsing — `PATCH /api/v1/notifications/read-all` must remain matched ahead of `PATCH /api/v1/notifications/:notificationId/read`, and `GET /api/v1/notifications?unreadOnly=invalid` must return `400 Bad Request` while omitted `unreadOnly` defaults to `false`.

---

## File Structure

- Modify: `loopy-backend/package.json` — add `@supabase/supabase-js` runtime dependency and remove unused `@swc/core` / `unplugin-swc` devDependencies.
- Modify: `loopy-backend/prisma/schema.prisma` — restore `MeetupProposal` model and `meetup*` fields/relations on `User`, `Order`, and `Rental` matching `prisma/migrations/20261202170000_add_meetup_and_cod_fields/migration.sql`.
- Modify: `loopy-backend/src/app.module.ts` — register all 20 backend modules (`PrismaModule`, `StorageModule`, `NotificationsModule`, `MeetupModule`, `CategoriesModule`, `UsersModule`, `AuthModule`, `AddressesModule`, `MapsModule`, `ItemsModule`, `OrdersModule`, `RentalsModule`, `PaymentsModule`, `ShipmentsModule`, `ExtensionsModule`, `PenaltiesModule`, `CancellationsModule`, `RefundsModule`, `ReviewsModule`).
- Modify: `loopy-backend/src/storage/storage.service.ts` & `storage.service.spec.ts` — add `resolvePublicItemImageUrl(imageUrlOrPath)` and harden `deleteItemImageByUrl` against query/hash/encoded/traversal paths.
- Modify: `loopy-backend/src/items/items.service.ts` & `items.service.spec.ts` — validate `items/${itemId}/` path ownership on `addImage` and normalize to public URL when configured.
- Modify: `loopy-backend/src/payments/payments.service.ts` & `payments.service.spec.ts` — validate `payments/${userId}/` path ownership on `submitPayment` and include extension/penalty rental owners in `findOneForUser`.
- Create: `loopy-backend/src/notifications/notifications.service.spec.ts` & `notifications.controller.spec.ts` — unit and HTTP controller tests for `NotificationsModule`.
- Create: `loopy-backend/src/penalties/penalties.service.spec.ts` & `penalties.controller.spec.ts` — unit and HTTP controller tests for `PenaltiesModule`.
- Create: `loopy-backend/src/payments/payments-expiration.service.spec.ts` — unit tests for `PaymentsExpirationService.expireOverdueTransactions`.

---

### Task 1: Repair Merge Regressions (`package.json`, `schema.prisma`, `AppModule`) and Verify Baseline Compilation

**Files:**
- Modify: `loopy-backend/package.json`
- Modify: `loopy-backend/prisma/schema.prisma`
- Modify: `loopy-backend/src/app.module.ts`
- Modify: `loopy-backend/test/app.e2e-spec.ts`

**Interfaces:**
- Consumes: `prisma/migrations/20261202170000_add_meetup_and_cod_fields/migration.sql` and all 19 feature/infrastructure modules under `loopy-backend/src/`.
- Produces:
  - Installed `@supabase/supabase-js` package in `loopy-backend/package.json`
  - Generated Prisma 7 client with `PrismaService['meetupProposal']` and `meetupAddress`, `meetupLatitude`, `meetupLongitude`, `meetupPlaceId`, `meetupStatus`, `meetupAgreedAt`, `meetupDeadline` on `Order` and `Rental`
  - `AppModule` wiring all 20 backend modules with global `JwtAuthGuard` and `RolesGuard`

- [ ] **Step 1: Install `@supabase/supabase-js` and clean unused SWC packages**

Run (in `loopy-backend/`):
`npm install --legacy-peer-deps @supabase/supabase-js && npm uninstall --legacy-peer-deps @swc/core unplugin-swc`
Expected: `@supabase/supabase-js` added to `dependencies` with exit code 0.

- [ ] **Step 2: Sync `prisma/schema.prisma` with `20261202170000_add_meetup_and_cod_fields/migration.sql` and regenerate Prisma Client**

Add to `User`:
```prisma
  proposedMeetups      MeetupProposal[]      @relation("ProposedMeetups")
  respondedMeetups     MeetupProposal[]      @relation("RespondedMeetups")
```
Add to both `Order` and `Rental`:
```prisma
  meetupAddress   String?   @map("meetup_address") @db.Text
  meetupLatitude  Decimal?  @map("meetup_latitude") @db.Decimal(10, 7)
  meetupLongitude Decimal?  @map("meetup_longitude") @db.Decimal(10, 7)
  meetupPlaceId   String?   @map("meetup_place_id") @db.VarChar
  meetupStatus    String    @default("PENDING") @map("meetup_status") @db.VarChar
  meetupAgreedAt  DateTime? @map("meetup_agreed_at") @db.Timestamp(6)
  meetupDeadline  DateTime? @map("meetup_deadline") @db.Timestamp(6)
  meetupProposals MeetupProposal[]
```
Add `model MeetupProposal` (`@@map("Meetup_Proposals")`) with `proposalId`, `orderId`, `rentalId`, `proposedBy`, `addressValue`, `latitude`, `longitude`, `placeId`, `notes`, `proposalStatus`, `respondedBy`, `respondedAt`, `createdAt`, `@@index([orderId])`, and `@@index([rentalId])`.
Run (in `loopy-backend/`): `npx prisma generate --config prisma7.config.ts`
Expected: `Generated Prisma Client` to `./src/generated/prisma`.

- [ ] **Step 3: Write failing e2e route-mounting assertions in `loopy-backend/test/app.e2e-spec.ts`**

Add Supertest assertions verifying that the booted `AppModule` mounts routes from the merged modules rather than returning `404` for unregistered controllers:
1. `GET /api/v1/items` returns `200` (with mocked `prisma.item.findMany` + `prisma.item.count`).
2. `POST /api/v1/orders` without JWT returns `401` (proves `OrdersController` is mounted behind `JwtAuthGuard`, not `404`).
3. `GET /api/v1/notifications` without JWT returns `401` (proves `NotificationsController` is mounted, not `404`).

- [ ] **Step 4: Run `test:e2e` to verify it fails before `AppModule` registration**

Run (in `loopy-backend/`): `npm run test:e2e`
Expected: FAIL (`GET /api/v1/items` returns `404` because `ItemsModule`, `OrdersModule`, `NotificationsModule`, etc. are missing from `AppModule`).

- [ ] **Step 5: Register all 20 modules in `loopy-backend/src/app.module.ts`**

Import and register in `AppModule.imports`: `ConfigModule.forRoot({ isGlobal: true })`, `PrismaModule`, `StorageModule`, `NotificationsModule`, `MeetupModule`, `CategoriesModule`, `UsersModule`, `AuthModule`, `AddressesModule`, `MapsModule`, `ItemsModule`, `OrdersModule`, `RentalsModule`, `PaymentsModule`, `ShipmentsModule`, `ExtensionsModule`, `PenaltiesModule`, `CancellationsModule`, `RefundsModule`, `ReviewsModule`.

- [ ] **Step 6: Run `build`, `lint`, `test`, and `test:e2e` to verify baseline passes**

Run (in `loopy-backend/`): `npm run lint && npm run build && npm test && npm run test:e2e`
Expected: PASS (`0` lint errors, `nest build` exit `0`, all existing spec suites and `app.e2e-spec.ts` green).

- [ ] **Step 7: Commit**

```bash
git add loopy-backend/package.json loopy-backend/package-lock.json loopy-backend/prisma/schema.prisma loopy-backend/src/app.module.ts loopy-backend/test/app.e2e-spec.ts
git commit -m "fix(backend): restore merged modules, meetup prisma schema, and supabase dependency"
```

---

### Task 2: Audit & Harden Item Image Deletion and Payment Proof Path Security

**Files:**
- Modify: `loopy-backend/src/storage/storage.service.ts`
- Modify: `loopy-backend/src/storage/storage.service.spec.ts`
- Modify: `loopy-backend/src/items/items.service.ts`
- Modify: `loopy-backend/src/items/items.service.spec.ts`
- Modify: `loopy-backend/src/payments/payments.service.ts`
- Modify: `loopy-backend/src/payments/payments.service.spec.ts`

**Interfaces:**
- Consumes: `StorageService`, `PrismaService`.
- Produces:
  - `StorageService.resolveItemImagePublicUrl(imageUrlOrPath: string): string` (returns `https://...` unchanged; converts valid `items/<itemId>/<file>` storage paths to public URLs when `isConfigured()` is `true`)
  - Hardened `StorageService.deleteItemImageByUrl(imageUrl: string): Promise<void>` (strips `?query` / `#hash`, decodes URI components, rejects `..` segments)
  - Hardened `ItemsService.addImage(ownerId, itemId, dto)` (rejects relative paths not starting with `items/${itemId}/` or containing `..` with `BadRequestException`)
  - Hardened `PaymentsService.submitPayment(userId, dto)` (rejects non-HTTP `proofUrl` values not starting with `payments/${userId}/` or containing `..` with `BadRequestException`)
  - Hardened `PaymentsService.findOneForUser(paymentId, user)` (resolves `relatedOwnerId` across `order`, `rental`, `rentalExtension.rental`, and `penalty.rental`)

- [ ] **Step 1: Write failing unit tests in `storage.service.spec.ts`, `items.service.spec.ts`, and `payments.service.spec.ts`**

Add tests pinning Review Focus items 1–4:
1. `StorageService.deleteItemImageByUrl` strips `?t=123#view` and decodes `%20` from `https://.../storage/v1/object/public/item-images/items/<itemId>/my%20shoe.jpg?t=123#view`, calling `remove(['items/<itemId>/my shoe.jpg'])`; ignores paths containing `..`.
2. `ItemsService.addImage` rejects `{ imageUrl: 'items/other-item-id/pic.jpg' }` and `{ imageUrl: 'items/<itemId>/../evil.jpg' }` with `BadRequestException`, and converts `{ imageUrl: 'items/<itemId>/pic.jpg' }` via `storageService.resolveItemImagePublicUrl` when configured.
3. `PaymentsService.submitPayment` rejects `{ proofUrl: 'payments/other-user-id/receipt.png' }` and `{ proofUrl: 'payments/<userId>/../receipt.png' }` with `BadRequestException`, while accepting `payments/<userId>/receipt.png` and `https://...` legacy URLs.
4. `PaymentsService.findOneForUser` (and `getProofDownloadUrl`) allows the item `ownerId` to view a `rentalExtensionId` payment and a `penaltyId` payment (`200`), while still rejecting unrelated third-party users with `ForbiddenException`.

- [ ] **Step 2: Run targeted unit tests to verify they fail**

Run (in `loopy-backend/`): `npx vitest run src/storage/storage.service.spec.ts src/items/items.service.spec.ts src/payments/payments.service.spec.ts`
Expected: FAIL on the 4 new test cases.

- [ ] **Step 3: Implement storage URL normalization, path-ownership checks, and owner lookup fixes**

- In `StorageService`:
  - Add `resolveItemImagePublicUrl(imageUrlOrPath: string): string`: if `/^https?:\/\//i.test(trimmed)` or `!this.isConfigured()`, return `trimmed`; otherwise return `this.getClient().storage.from(this.getItemImagesBucket()).getPublicUrl(trimmed).data.publicUrl`.
  - In `deleteItemImageByUrl(imageUrl)`: strip `[?#].*$` first, extract path after `/storage/v1/object/public/${bucket}/` or `items/`, `decodeURIComponent`, and abort if empty or `objectPath.split('/').includes('..')`.
- In `ItemsService.addImage`: if `!/^https?:\/\//i.test(dto.imageUrl)`, require `dto.imageUrl.startsWith(\`items/${itemId}/\`)` and `!dto.imageUrl.split('/').includes('..')` (`BadRequestException('Invalid item image storage path')`), then normalize with `this.storageService?.resolveItemImagePublicUrl(dto.imageUrl) ?? dto.imageUrl`.
- In `PaymentsService`:
  - Add `assertValidProofUrl(userId: string, proofUrl: string): void`: if `!/^https?:\/\//i.test(proofUrl)`, require `proofUrl.startsWith(\`payments/${userId}/\`)` and `!proofUrl.split('/').includes('..')` (`BadRequestException('Invalid payment proof storage path')`); call in `submitPayment`.
  - In `findOneForUser`: include `rentalExtension: { select: { rental: { select: { ownerId: true } } } }` and `penalty: { select: { rental: { select: { ownerId: true } } } }` and include them in `relatedOwnerId`.

- [ ] **Step 4: Run targeted unit tests to verify they pass**

Run (in `loopy-backend/`): `npx vitest run src/storage/storage.service.spec.ts src/items/items.service.spec.ts src/payments/payments.service.spec.ts`
Expected: PASS.

- [ ] **Step 5: Commit**

```bash
git add loopy-backend/src/storage/ loopy-backend/src/items/ loopy-backend/src/payments/payments.service.ts loopy-backend/src/payments/payments.service.spec.ts
git commit -m "fix(storage,items,payments): harden storage path ownership, image delete parsing, and owner proof access"
```

---

### Task 3: Add Automated Tests for `NotificationsModule`, `PenaltiesModule`, and `PaymentsExpirationService`

**Files:**
- Create: `loopy-backend/src/notifications/notifications.service.spec.ts`
- Create: `loopy-backend/src/notifications/notifications.controller.spec.ts`
- Create: `loopy-backend/src/penalties/penalties.service.spec.ts`
- Create: `loopy-backend/src/penalties/penalties.controller.spec.ts`
- Create: `loopy-backend/src/payments/payments-expiration.service.spec.ts`

**Interfaces:**
- Consumes: `NotificationsService`, `NotificationsController`, `PenaltiesService`, `PenaltiesController`, `PaymentsExpirationService`, `setupApp`, `AppModule`.
- Produces: Complete unit + Supertest HTTP coverage for Checklist Section 3's flagged untested modules, verified with `npm run test:cov`.

- [ ] **Step 1: Write unit & HTTP tests for `NotificationsModule`, `PenaltiesModule`, and `PaymentsExpirationService`**

Create:
1. `notifications.service.spec.ts`: tests `createForUser` (default client & transactional `tx` client), `findAllForUser(userId, unreadOnly)` (`false` vs `true`), `markAsRead` (`NotFoundException` when notification belongs to another user or is missing), and `markAllAsRead` (`updatedCount`).
2. `notifications.controller.spec.ts`: Supertest HTTP tests verifying `401` without JWT, `GET /api/v1/notifications`, `GET /api/v1/notifications?unreadOnly=true`, `400` on `?unreadOnly=invalid`, `PATCH /api/v1/notifications/read-all` (not shadowed by `:notificationId/read`), and `404` when User B calls `PATCH /api/v1/notifications/:id/read` on User A's notification.
3. `penalties.service.spec.ts`: tests `getForRental` (5% per late hour live estimation on `ACTIVE`/`OVERDUE` rentals, `0` estimated hours when not late or `COMPLETED`, `totalUnpaidAmount` aggregation, `ForbiddenException` for non-participants, `ADMIN` access allowed) and `payPenalty` (selects explicit `penaltyId` or first `UNPAID` penalty, delegates exact `penaltyAmount` to `PaymentsService.submitPayment`, throws `NotFoundException` when none unpaid).
4. `penalties.controller.spec.ts`: Supertest HTTP tests verifying `GET /api/v1/rentals/:rentalId/penalty` (`401`, `400` bad UUID, `403` outsider, `200` renter/owner) and `POST /api/v1/rentals/:rentalId/penalty/payment` (`201` valid proof submission, `400` missing `paymentMethod`/`proofUrl`).
5. `payments-expiration.service.spec.ts`: tests `expireOverdueTransactions(now)` cancelling expired unpaid/unagreed orders (and releasing `RESERVED` items back to `AVAILABLE`), cancelling expired unpaid rentals, and marking `ACTIVE` rentals past `endDate` as `OVERDUE` while sending user/owner notifications.

- [ ] **Step 2: Run the new test files, full test suite, coverage, lint, and build**

Run (in `loopy-backend/`): `npm test && npm run test:cov && npm run lint && npm run build`
Expected: PASS (all unit and controller suites pass with `0` failures, `0` lint warnings/errors, `nest build` exit `0`).

- [ ] **Step 3: Commit**

```bash
git add loopy-backend/src/notifications/notifications.service.spec.ts loopy-backend/src/notifications/notifications.controller.spec.ts loopy-backend/src/penalties/penalties.service.spec.ts loopy-backend/src/penalties/penalties.controller.spec.ts loopy-backend/src/payments/payments-expiration.service.spec.ts
git commit -m "test(notifications,penalties,payments): add unit and HTTP suites for remaining modules"
```
