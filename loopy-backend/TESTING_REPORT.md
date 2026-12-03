# Loopy Backend — Master Testing Report

**Date:** 2026-12-03  
**Branch:** `feat/backend-testing-and-fixes`  
**Stack:** NestJS 12, Prisma ORM 7, Supabase PostgreSQL, Supabase Storage (`item-images` public, `payment-proofs` private), OpenStreetMap Nominatim & OSRM, Vitest 4, Supertest, Oxlint.  
**Reference Specification:** `loopy-backend/loopy_backend_testing_plan_checklist.md` & `MTS AoL Sem 5.md`

---

## 1. Automated Testing, Lint, Build & Coverage Summary

| Verification Gate | Command | Result | Details |
| :--- | :--- | :--- | :--- |
| Unit & HTTP Controller Tests | `npm test` | **PASS** | **25/25** test files, **121/121** tests passed (`0` failed) |
| End-to-End Business Flow Tests | `npm run test:e2e` | **PASS** | **3/3** E2E suites, **10/10** full-stack scenarios passed (`0` failed) |
| Static Analysis (Lint) | `npm run lint` | **PASS** | `oxlint src/ test/` — **0 warnings, 0 errors** across 141 files |
| Production Build | `npm run build` | **PASS** | `nest build` exited with code `0` |
| Prisma Schema & Client | `npx prisma generate --config prisma7.config.ts` & `migrate status` | **PASS** | Client generated cleanly; live Supabase DB has all 3 migrations applied (`Database schema is up to date!`) |
| Live External Integrations | `node scripts/verify-live-integrations.mjs` | **PASS** | **7/7** live checks passed against Supabase PostgreSQL, Supabase Storage, Nominatim, and OSRM (`0` leftover test rows/files) |

### Unit-Test V8 Coverage by Module (`npm run test:cov`)

> Note: V8 unit-test coverage below reflects `npm test` (`src/**/*.spec.ts`). Controllers and lifecycle services (`orders`, `rentals`, `shipments`, `extensions`, `cancellations`, `refunds`, `reviews`) are additionally exercised end-to-end across all 6 business flows in `npm run test:e2e`.

| Module | % Stmts | % Branch | % Funcs | % Lines | Notes |
| :--- | ---: | ---: | ---: | ---: | :--- |
| **All files (Unit)** | **65.23** | **43.76** | **55.45** | **65.62** | 25 unit/controller suites (121 tests) |
| `src/auth` | 100.00 | 94.73 | 100.00 | 100.00 | Register, login, refresh rotation, logout, guards |
| `src/notifications` | 100.00 | 81.81 | 100.00 | 100.00 | New unit + HTTP controller suites added |
| `src/penalties` | 96.77 | 85.71 | 100.00 | 96.77 | New unit + HTTP controller suites added |
| `src/users` | 88.31 | 76.00 | 100.00 | 88.31 | Profile CRUD, password change, public projection |
| `src/addresses` | 87.83 | 56.45 | 100.00 | 87.67 | CRUD, primary selection, default promotion, IDOR |
| `src/categories` | 86.27 | 69.23 | 100.00 | 86.00 | Public read + ADMIN write CRUD |
| `src/storage` | 76.74 | 59.67 | 91.66 | 76.74 | Signed upload/download, path normalization, delete |
| `src/maps` | 63.90 | 46.73 | 76.00 | 63.63 | Nominatim + OSRM service (82.6% stmts) + live tested |
| `src/meetup` | 58.13 | 48.27 | 61.53 | 58.82 | Proposals, approve/reject, superseding + E2E |
| `src/items` | 56.71 | 41.73 | 42.85 | 57.14 | Auto-10% pricing, specs, images + E2E |
| `src/rentals` | 55.88 | 43.10 | 34.78 | 57.00 | Availability, overlap blocking + E2E |
| `src/payments` | 44.48 | 31.93 | 56.41 | 45.48 | `payments-expiration.service.ts` at 86.66% stmts + E2E |
| `src/refunds` | 38.96 | 27.69 | 26.66 | 38.96 | Covered end-to-end in Flow 5 E2E |
| `src/cancellations` | 37.93 | 20.00 | 28.57 | 38.37 | Covered end-to-end in Flow 5 E2E |
| `src/extensions` | 36.36 | 19.14 | 26.66 | 36.84 | Covered end-to-end in Flow 3 E2E |
| `src/shipments` | 34.35 | 31.94 | 23.07 | 34.61 | Covered end-to-end in Flows 1, 2, 4 E2E |
| `src/reviews` | 31.37 | 21.87 | 27.27 | 32.00 | Covered end-to-end in Flows 1, 2, 4, 6 E2E |

---

## 2. Bugs & Regressions Discovered and Fixed

| # | Severity | Area / Files | Root Cause | Fix Applied & Verification |
| :---: | :--- | :--- | :--- | :--- |
| 1 | **Critical** | `loopy-backend/package.json`, `prisma/schema.prisma`, `src/app.module.ts` | Merge commit `2885b55` dropped `@supabase/supabase-js`, omitted `MeetupProposal` and 7 `meetup*` columns on `Order`/`Rental` from `schema.prisma`, and only mounted 6 of 20 modules in `AppModule`. | Installed `@supabase/supabase-js`, removed unused `@swc/core`/`unplugin-swc`, synced `schema.prisma` with migration `20261202170000_add_meetup_and_cod_fields`, regenerated Prisma client, and registered all 20 modules in `AppModule`. Verified via `test/app.e2e-spec.ts` and `nest build` (commit `67178e6`). |
| 2 | **Important** | `src/storage/storage.service.ts` | `deleteItemImageByUrl` did not strip `?query`/`#hash` fragments, did not `decodeURIComponent`, and did not reject `..` traversal segments; relative item image paths also lacked normalization to public URLs. | Added `resolveItemImagePublicUrl` and hardened `deleteItemImageByUrl` to strip query/hash, decode URI components, and ignore `..` segments. Added unit regression tests (commit `6c7d54e`). |
| 3 | **Important** | `src/items/items.service.ts`, `src/payments/payments.service.ts`, `src/storage/storage.service.ts` | Relative storage paths submitted to `POST /items/:itemId/images` and `POST /payments` were not scoped or URI-decoded (allowing cross-prefix or `%2e%2e` traversal), and `removeImage` did not pass an item prefix to `deleteItemImageByUrl` (enabling cross-item storage deletion via full public URLs). | Enforced decoded prefix, no-`..`, no-`?`/`#`/`\`, and non-empty filename checks in `ItemsService.addImage` and `PaymentsService.assertValidProofUrl`; added `expectedPrefix` enforcement in `StorageService.deleteItemImageByUrl` (`items/${itemId}/` from `removeImage`). Added TDD regression tests (commits `6c7d54e` and review fix commit). |
| 4 | **Important** | `src/payments/payments.service.ts` | `PaymentsService.findOneForUser` (and `getProofDownloadUrl`) only checked `order.ownerId` and `rental.ownerId`, returning `403 Forbidden` when the item owner inspected an extension or penalty payment. | Expanded Prisma `include` and `relatedOwnerId` resolution to include `rentalExtension.rental.ownerId` and `penalty.rental.ownerId`. Verified in unit tests and Flows 3 & 4 E2E (commit `6c7d54e`). |
| 5 | **Important** | `src/notifications/notifications.controller.ts` | Global `ValidationPipe({ transform: true })` coerced `@Query('unreadOnly', new ParseBoolPipe({ optional: true })) unreadOnly?: boolean` via `Boolean('invalid') -> true` before `ParseBoolPipe` ran, causing `?unreadOnly=invalid` to return `200 OK` instead of `400 Bad Request`. | Typed parameter as `boolean | string` so `ValidationPipe` preserves the raw query string for `ParseBoolPipe` validation, and checked `unreadOnly === true`. Verified in `notifications.controller.spec.ts` (commit `2d6291b`). |

---

## 3. Master Testing Table (Checklist Section 6 Format)

> All tokens, passwords, secrets, and signed query strings are redacted as `<REDACTED>`.

| No. | Module | Endpoint / Business Flow | Scenario | Expected Result | Actual Result | Status |
| :---: | :--- | :--- | :--- | :--- | :--- | :---: |
| 1 | Auth | `POST /api/v1/auth/register` | Valid registration; weak password / bad email / future DOB | `201` with JWTs & omitted secrets; `400` on invalid input | `201` on valid (password hashed, refresh stored); `400` on weak password, bad email, future DOB (`auth.controller.spec.ts` + live QA) | `PASS` |
| 2 | Auth | `POST /api/v1/auth/login` | Login by email/username (case-insensitive) & wrong credentials | `200` with access & refresh tokens; `401` on invalid credentials | `200` on valid email/username; `401` on wrong password; dummy bcrypt hash timing protection verified (`auth.service.spec.ts`, `auth.controller.spec.ts`) | `PASS` |
| 3 | Auth | `POST /api/v1/auth/refresh` & `/logout` | Refresh token rotation, reject access token, reject after logout | `200` rotated tokens; `401` on access token or revoked refresh token | `200` on valid refresh; `401` on access token and post-logout refresh (`auth.service.spec.ts`, `auth.controller.spec.ts`) | `PASS` |
| 4 | Users | `GET/PATCH /api/v1/users/me`, `PATCH /me/password`, `GET /:id` | Profile read/update, password change revokes refresh token, public profile hides PII | `200` own profile, `401` without JWT, public profile omits email/DOB/role/hashes | All assertions passed (`users.service.spec.ts`, `users.controller.spec.ts`) | `PASS` |
| 5 | Addresses | `GET/POST/PATCH/DELETE /api/v1/users/me/addresses` | CRUD, set primary, delete primary promotes next, coordinate bounds, IDOR isolation | `200`/`201`/`204`, next address promoted on delete, `400` bad coords, `404` IDOR | All assertions passed (`addresses.service.spec.ts`, `addresses.controller.spec.ts`) | `PASS` |
| 6 | Categories | `GET/POST/PATCH/DELETE /api/v1/categories` | Public GET; ADMIN-only POST/PATCH/DELETE; UUID & DTO validation | `200` public GET; `403` for USER; `201`/`200`/`204` for ADMIN; `400` bad UUID/DTO | All assertions passed (`categories.service.spec.ts`, `categories.controller.spec.ts`, E2E + live QA) | `PASS` |
| 7 | Maps | `GET /api/v1/maps/search`, `/autocomplete`, `/geocode`, `/distance`, `/items/:id/shipping-distance` | Authenticated Nominatim search/autocomplete/geocode & OSRM driving distance | `200` with OSM `placeId`, coordinates, and positive distance/duration | Live Nominatim + OSRM passed: `search=2`, `autocomplete=2`, `geocode=(-6.1754, 106.8272)`, `distance=8.5 km (10 mins)`; E2E `shipping-distance` passed | `PASS` |
| 8 | Items & Specs | `POST/GET/PATCH/DELETE /api/v1/items`, `/specifications` | Create `SALE`/`RENT`/`BOTH` (10% auto-calc `rentalPrice`), search/detail, add/remove specs, owner-only mutation | `201`/`200`/`204`; `rentalPrice = 10%` of `originalPrice`; `409` on mutating/deactivating active item | All assertions passed (`items.service.spec.ts`, `items.controller.spec.ts`, Flow 1–2 & Flow 6 E2E) | `PASS` |
| 9 | Storage (Priority 2) | `POST /items/:id/images/upload-url`, `POST /images`, `DELETE /images/:imageId` | Signed upload to `item-images`, confirm DB row, delete image from DB and Supabase bucket | `201` upload-url & confirm; `204` delete; DB `Item_Images` count `0` & bucket object removed | **Live Supabase PASS**: `PUT` 200, `DELETE` 204, PostgreSQL `Item_Images` count=0, Supabase `list('items/<id>')` confirmed object removed; E2E verified bucket removal | `PASS` |
| 10 | Storage Validation | `POST /items/:id/images/upload-url` & `POST /payments/proof-upload-url` | Reject unsupported MIME (`application/pdf`) and size > 5 MB; reject cross-prefix paths | `400 Bad Request` | `400` returned for `application/pdf`, 6 MB file, and foreign `items/` or `payments/` prefix (`storage.service.spec.ts`, `payments.service.spec.ts`, Flow 6 E2E) | `PASS` |
| 11 | Orders & Meetup | `POST /orders`, `POST/PATCH /orders/:id/meetup/proposals` | Create order (item `RESERVED`, 24h deadline), propose/reject/counter-propose/approve, supersede prior proposal | `201` order, `403` self-approve, `SUPERSEDED` prior proposal, `meetupStatus = AGREED` | All assertions passed (`orders-rentals.service.spec.ts`, `meetup.service.spec.ts`, Flows 1 & 6 E2E + live QA) | `PASS` |
| 12 | Payments (Priority 3 & 4) | `POST /payments/proof-upload-url`, `POST /payments`, `GET /payments/:id/proof-url` | Upload to private `payment-proofs`, verify public URL blocked, submit payment, download via signed URL | Signed PUT `200`, public URL blocked (`!= 200`), `POST /payments` `201`, `proof-url` `200` (`isLegacyUrl: false`), signed GET `200` (`image/png`) | **Live Supabase PASS**: Signed PUT `200`, unauthenticated public URL blocked with `400`, `POST /payments` `201`, `GET /proof-url` `200` (`?token=<REDACTED>`), signed GET `200` (`image/png`) | `PASS` |
| 13 | Payments Admin & Expiration | `PATCH /payments/:id/verify`, `/reject`, `POST /payments/expire-overdue` | Admin verify/reject; reject wrong amount (`400`), pre-meetup (`409`), past-deadline (`400` + auto-cancel); sweep overdue | `200` verify (`PROCESSING`, item `SOLD`), `400`/`409` guards, `expire-overdue` cancels expired & marks `OVERDUE` | All assertions passed (`payments.service.spec.ts`, `payments-expiration.service.spec.ts`, Flows 1, 2, 6 E2E + live QA) | `PASS` |
| 14 | Rentals & Availability | `GET /items/:id/availability`, `POST /rentals` | Check availability, create 3-day rental (`3 * dailyRate`), block overlapping dates (`409`), block self-rent (`400`) | `200` available, `201` rental with accurate `totalPayment`, `409` overlap, `400` self-rent | All assertions passed (`orders-rentals.service.spec.ts`, Flows 2 & 6 E2E) | `PASS` |
| 15 | Flow 1 — Purchase E2E | Seller -> Buyer -> Admin full purchase lifecycle | List `SALE` item -> order -> meetup negotiation -> private proof -> Admin verify -> ship -> confirm received -> review -> notifications | Order `PENDING_PAYMENT -> PROCESSING -> SHIPPED -> COMPLETED`; item `AVAILABLE -> RESERVED -> SOLD`; review & notifications created | Passed in both in-memory E2E (`flows-purchase-and-rental.e2e-spec.ts`) and **Live PostgreSQL** (`verify=200, ship=201, confirm-received=201, review=201, order=COMPLETED, item=SOLD, notifications=7`) | `PASS` |
| 16 | Flow 2 — On-Time Rental E2E | Owner -> Renter -> Admin on-time rental lifecycle | List `RENT` item -> availability -> 3-day rental -> meetup -> payment -> verify -> ship -> confirm received (`ACTIVE`/`RENTED`) -> return -> confirm return -> review | `0` penalties, rental `COMPLETED`, item `AVAILABLE`, review `201` | Passed (`flows-purchase-and-rental.e2e-spec.ts`) | `PASS` |
| 17 | Flow 3 — Rental Extension E2E | `POST /rentals/:id/extensions`, `PATCH /extensions/:id/cancel`, `/decision`, `POST /payment` | Cancel first extension; request 2-day extension -> owner approves -> renter pays -> owner views payment -> Admin verifies | Extension `APPROVED` -> `PAID`; rental `endDate` extended by 2 days & `totalPayment` increased | Passed (`flows-extensions-penalties-cancellations-negative.e2e-spec.ts`) | `PASS` |
| 18 | Flow 4 — Late Penalty E2E | `GET /rentals/:id/penalty`, `POST /confirm-return`, `POST /penalty/payment` | Overdue active rental -> live 5%/hr estimate -> return confirmed -> `UNPAID` penalty blocks `COMPLETED` & blocks review (`409`) -> pay & Admin verify | Rental stays `RETURNED` until penalty `PAID`, then auto-transitions to `COMPLETED`, item `AVAILABLE`, review `201` | Passed (`penalties.service.spec.ts`, `penalties.controller.spec.ts`, `flows-extensions-penalties-cancellations-negative.e2e-spec.ts`) | `PASS` |
| 19 | Flow 5 — Cancellation & Refund E2E | `POST /cancellations`, `PATCH /decision`, `POST /refunds`, `PATCH /fail`, `/complete` | Unpaid auto-cancel (no refund `400`); paid cancel -> Admin approve -> refund `FAILED` (stays `CANCELLED`); paid rental cancel -> refund `COMPLETED` (`REFUNDED`) | Exact status transitions on order, rental, item, cancellation, and refund | Passed (`flows-extensions-penalties-cancellations-negative.e2e-spec.ts`) | `PASS` |
| 20 | Flow 6 — Negative & Authz Matrix | Cross-user isolation, state guards, self-dealing, missing resources | Non-existent item (`404`), own item (`400`), pre-meetup pay (`409`), ship unpaid (`409`), review before `COMPLETED` (`409`), outsider access (`403`/`404`) | Every negative & authorization guard returns expected `4xx` with no state corruption | Passed (`flows-extensions-penalties-cancellations-negative.e2e-spec.ts`) | `PASS` |
| 21 | Notifications | `GET /notifications`, `?unreadOnly=true`, `?unreadOnly=invalid`, `PATCH /read-all`, `/:id/read` | Fetch own/unread notifications, reject invalid boolean (`400`), mark single & all read, block cross-user (`404`) | `200` filtered lists & read counts; `400` on invalid boolean; `404` on other user's notification | Passed (`notifications.service.spec.ts`, `notifications.controller.spec.ts`, Flow 1 & 6 E2E) | `PASS` |
| 22 | Live Cleanup | `scripts/verify-live-integrations.mjs` `finally` cleanup | Remove all `loopy_qa_*` users, items, orders, payments, reviews, notifications, and Storage objects | `0` leftover DB rows and `0` leftover Storage objects | **Live Supabase PASS**: `leftoverUsers=0, leftoverItems=0, storageCleaned=2` | `PASS` |

---

## 4. Readiness Verdict

All automated unit/controller suites (**25/25 files, 121/121 tests**), end-to-end business flow suites (**3/3 files, 10/10 scenarios**), static analysis (**0 warnings, 0 errors**), production build, and live external integration checks (**7/7 PASS** against Supabase PostgreSQL, Supabase Storage, Nominatim, and OSRM) have passed with zero unresolved critical or high-severity bugs. The Loopy backend is ready for Android frontend integration.
