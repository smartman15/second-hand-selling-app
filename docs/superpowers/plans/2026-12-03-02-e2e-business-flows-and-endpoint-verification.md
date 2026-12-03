# End-to-End Business Flows & Stage 1–7 HTTP Verification Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Build a stateful multi-actor HTTP end-to-end test suite exercising every Stage 1–7 endpoint group and all 6 End-to-End Business Flows from `loopy_backend_testing_plan_checklist.md` against the full 20-module NestJS application, fixing any business-logic defects uncovered along the way.

**Architecture:** A shared in-memory relational Prisma + Supabase Storage + OSM Maps test harness (`test/helpers/in-memory-backend.harness.ts`) boots the real `AppModule` with `setupApp(app)` (real JWTs, `RolesGuard`, `ValidationPipe`, `ClassSerializerInterceptor`, controllers, and services). Two comprehensive `.e2e-spec.ts` suites drive `Seller/Owner`, `Buyer/Renter`, `Outsider`, and `Admin` actors through Flows 1–6 over Supertest HTTP requests and assert both HTTP responses and persisted state transitions.

**Tech Stack:** NestJS 12, Vitest 4 (`vitest.config.e2e.ts`), Supertest, JWT (`@nestjs/jwt`), `bcrypt`.

**Spec:** `loopy-backend/loopy_backend_testing_plan_checklist.md` (Section 4 Stages 1–7, Section 5 Flows 1–6, Section 8 Rules) & `MTS AoL Sem 5.md`

## Global Constraints

- Prerequisite: Plan 1 (`docs/superpowers/plans/2026-12-03-01-merge-repair-and-automated-testing.md`) is completed (`AppModule` mounts all 20 modules and `npm test` / `npm run build` pass).
- Working directory for all `npm`, `npx`, and `vitest` commands is `loopy-backend/`.
- Every relative TypeScript import MUST end with `.js`.
- If an E2E flow uncovers an actual backend bug (Checklist Section 1 & Section 8 Rule 7), document the bug in the execution ledger, write/keep the failing assertion first (RED), fix the root cause in `src/`, and re-run both `npm test` and `npm run test:e2e` (GREEN).
- E2E tests MUST assert state side effects (item status, order/rental status, penalty status, storage bucket object removal, and generated notifications) in addition to HTTP status codes (Checklist Section 8 Rule 6).

## Review Focus

1. Payment before COD meet-up agreement (`POST /api/v1/payments/proof-upload-url` and `POST /api/v1/payments` while `meetupStatus !== 'AGREED'`) — rejected with `409 Conflict`, and proposer attempting to self-approve their own meet-up proposal is rejected with `403 Forbidden`.
2. Replacing an active meet-up proposal (`POST /api/v1/orders/:orderId/meetup/proposals` after a previous proposal was `PENDING` or `APPROVED`) — marks prior proposal `SUPERSEDED` and resets transaction `meetupStatus` to `PROPOSED` until the counterparty approves the new location.
3. Late rental return completion gate (Flow 4: `POST /api/v1/rentals/:rentalId/confirm-return` when `now > endDate`) — creates an `UNPAID` `Penalty` at `5%` of daily `rentalPrice` per late hour, keeps rental in `RETURNED` (not `COMPLETED`) and item in `RENTED`, blocks `POST /api/v1/reviews` (`409`), and transitions rental to `COMPLETED` + item to `AVAILABLE` immediately once Admin verifies the penalty payment.
4. Paid vs. unpaid cancellation & refund lifecycle (Flow 5) — unpaid cancellation auto-approves (`APPROVED`), cancels the transaction, and frees `RESERVED` items without allowing a refund (`400`), whereas paid pre-shipment cancellation starts `PENDING`, requires `ADMIN` approval, and transitions transaction status to `REFUNDED` only when the refund is completed (staying `CANCELLED` if `PATCH /api/v1/refunds/:id/fail` is called).
5. Self-dealing & active-transaction item mutation guards — owners cannot buy or rent their own items (`400`), and owners cannot edit pricing/transactionType or deactivate (`DELETE /api/v1/items/:itemId`) an item tied to an active order or rental (`409`).

---

## File Structure

- Create: `loopy-backend/test/helpers/in-memory-backend.harness.ts` — boots `AppModule` with stateful in-memory stores for all 17 Prisma models, simulated public/private Supabase Storage buckets (`item-images`, `payment-proofs`), and deterministic Nominatim/OSRM `MapsService` mocks, plus helper methods to inspect DB/bucket state and promote an `ADMIN` user.
- Create: `loopy-backend/test/flows-purchase-and-rental.e2e-spec.ts` — E2E HTTP tests for Stage 2 Maps/Storage, **Flow 1 (Item Purchase)**, and **Flow 2 (On-Time Item Rental)**.
- Create: `loopy-backend/test/flows-extensions-penalties-cancellations-negative.e2e-spec.ts` — E2E HTTP tests for **Flow 3 (Rental Extension)**, **Flow 4 (Late Return Penalty)**, **Flow 5 (Cancellation & Refund Complete/Fail)**, and **Flow 6 (Negative Business Flows & Authorization Matrix)**.

---

### Task 1: Stateful Full-App E2E Test Harness (`in-memory-backend.harness.ts`)

**Files:**
- Create: `loopy-backend/test/helpers/in-memory-backend.harness.ts`
- Modify: `loopy-backend/test/app.e2e-spec.ts`

**Interfaces:**
- Consumes: `AppModule`, `setupApp`, `PrismaService`, `StorageService`, `MapsService`, `Role`.
- Produces:
  - `createInMemoryBackendHarness(): Promise<BackendTestHarness>` where `BackendTestHarness` exposes:
    - `app: INestApplication`
    - `stores`: in-memory `Map`s for `users`, `addresses`, `categories`, `items`, `itemImages`, `specifications`, `orders`, `rentals`, `meetupProposals`, `payments`, `shipments`, `rentalExtensions`, `penalties`, `cancellationRequests`, `refunds`, `reviews`, `notifications`
    - `buckets`: `{ itemImages: Set<string>; paymentProofs: Set<string> }` tracking uploaded & deleted storage object paths
    - `promoteToAdmin(userId: string): void`
    - `close(): Promise<void>`

- [ ] **Step 1: Update `test/app.e2e-spec.ts` to import and smoke-test `createInMemoryBackendHarness()`**

Assert the harness boots `AppModule` cleanly, `GET /api/v1` returns `200 'Hello World!'`, and `promoteToAdmin` updates user role in the store.

- [ ] **Step 2: Run `npm run test:e2e` to verify it fails**

Run (in `loopy-backend/`): `npm run test:e2e`
Expected: FAIL (`./helpers/in-memory-backend.harness.js` not found).

- [ ] **Step 3: Implement `loopy-backend/test/helpers/in-memory-backend.harness.ts`**

Implement relational `findUnique`, `findFirst`, `findMany`, `count`, `create`, `update`, `updateMany`, `delete`, `$executeRaw`, and `$transaction` handlers across all 17 models (evaluating `include`/`select` relations used by `ItemsService`, `OrdersService`, `RentalsService`, `MeetupService`, `PaymentsService`, `ShipmentsService`, `ExtensionsService`, `PenaltiesService`, `CancellationsService`, `RefundsService`, `ReviewsService`, and `NotificationsService`), plus stateful `StorageService` (tracking `buckets.itemImages` and `buckets.paymentProofs` on upload-url / delete / download-url) and `MapsService` mocks.

- [ ] **Step 4: Run `npm run test:e2e` to verify harness passes**

Run (in `loopy-backend/`): `npm run test:e2e`
Expected: PASS.

- [ ] **Step 5: Commit**

```bash
git add loopy-backend/test/helpers/in-memory-backend.harness.ts loopy-backend/test/app.e2e-spec.ts
git commit -m "test(e2e): add stateful 20-module in-memory backend harness"
```

---

### Task 2: End-to-End Business Flow 1 (Purchase), Flow 2 (Rental), Storage Image Delete, and Maps Verification

**Files:**
- Create: `loopy-backend/test/flows-purchase-and-rental.e2e-spec.ts`

**Interfaces:**
- Consumes: `createInMemoryBackendHarness()` from Task 1.
- Produces: Automated E2E verification of Checklist Sections 4 (Stages 1–5, 7) and Section 5 (Flows 1 & 2).

- [ ] **Step 1: Write `loopy-backend/test/flows-purchase-and-rental.e2e-spec.ts`**

Include three end-to-end scenarios over Supertest:
1. **Stage 2 & 3 — Maps, Item Creation, Specifications, and Storage Image Upload + Delete:**
   - Admin creates a category; Seller registers, adds primary address, queries `/api/v1/maps/search`, `/api/v1/maps/autocomplete`, `/api/v1/maps/geocode`, `/api/v1/maps/distance`, creates a `BOTH` item (`rentalPrice` auto-calculated as `10%` of `originalPrice`), queries `/api/v1/maps/items/:itemId/shipping-distance`, adds & removes a specification, requests two signed image upload URLs (`POST /api/v1/items/:itemId/images/upload-url`), confirms both (`POST /api/v1/items/:itemId/images`), and deletes one (`DELETE /api/v1/items/:itemId/images/:imageId`) — asserting both DB `itemImages` row removal AND `buckets.itemImages` object deletion.
2. **Flow 1 — Complete Item Purchase Lifecycle:**
   - Seller lists `SALE` item -> Buyer searches/views detail -> Buyer creates order (`POST /api/v1/orders`, item becomes `RESERVED`) -> Buyer proposes meet-up (`POST /api/v1/orders/:orderId/meetup/proposals`) -> Seller rejects first proposal -> Seller proposes counter-location -> Buyer approves (`meetupStatus = 'AGREED'`) -> Buyer requests `POST /api/v1/payments/proof-upload-url`, submits `POST /api/v1/payments`, fetches signed download URL (`GET /api/v1/payments/:id/proof-url`, `isLegacyUrl: false`) -> Admin verifies payment (`PATCH /api/v1/payments/:id/verify`, order `PROCESSING`, item `SOLD`) -> Seller ships (`POST /api/v1/orders/:orderId/ship`, `SHIPPED`) -> Buyer confirms receipt (`POST /api/v1/orders/:orderId/confirm-received`, `COMPLETED`) -> Buyer submits rating & review (`POST /api/v1/reviews`, visible on `GET /api/v1/items/:itemId/reviews`) -> Both Seller and Buyer verify notifications (`GET /api/v1/notifications?unreadOnly=true`, mark single & all read).
3. **Flow 2 — Complete On-Time Item Rental Lifecycle:**
   - Owner lists `RENT` item -> Renter checks `GET /api/v1/items/:itemId/availability` -> Renter creates 3-day rental (`totalPayment = 3 * 10% * originalPrice`) -> Meet-up proposed & approved -> Renter uploads & submits payment -> Admin verifies (`PROCESSING`) -> Owner ships (`SHIPPED`) -> Renter confirms receipt (`ACTIVE`, item `RENTED`) -> Renter submits return shipment (`POST /api/v1/rentals/:rentalId/return-shipment`) -> Owner confirms return before `endDate` (`POST /api/v1/rentals/:rentalId/confirm-return` -> `0` penalties, rental `COMPLETED`, item `AVAILABLE`) -> Renter submits review.

- [ ] **Step 2: Run `npm run test:e2e` (and fix any discovered `src/` bug via RED->GREEN if a flow exposes one)**

Run (in `loopy-backend/`): `npm run test:e2e`
Expected: PASS (all Flow 1, Flow 2, Maps, and Storage image delete assertions pass).

- [ ] **Step 3: Commit**

```bash
git add loopy-backend/test/flows-purchase-and-rental.e2e-spec.ts
git commit -m "test(e2e): verify purchase flow, rental flow, maps, and item image deletion"
```

---

### Task 3: End-to-End Flows 3 (Extension), 4 (Penalty), 5 (Cancellation & Refund), and 6 (Negative Flows)

**Files:**
- Create: `loopy-backend/test/flows-extensions-penalties-cancellations-negative.e2e-spec.ts`

**Interfaces:**
- Consumes: `createInMemoryBackendHarness()` from Task 1.
- Produces: Automated E2E verification of Checklist Section 4 (Stage 6) and Section 5 (Flows 3, 4, 5, & 6).

- [ ] **Step 1: Write `loopy-backend/test/flows-extensions-penalties-cancellations-negative.e2e-spec.ts`**

Include four end-to-end scenarios over Supertest:
1. **Flow 3 — Rental Extension Lifecycle:**
   - Active rental -> Renter requests first extension & cancels it (`PATCH /api/v1/extensions/:id/cancel` -> `CANCELLED`) -> Renter requests 2-day extension (`POST /api/v1/rentals/:id/extensions`) -> Owner approves (`PATCH /api/v1/extensions/:id/decision` -> `APPROVED`) -> Renter pays via `POST /api/v1/extensions/:id/payment` -> Admin verifies payment -> `GET /api/v1/rentals/:id` reflects extended `endDate` and increased `totalPayment`.
2. **Flow 4 — Late Return Penalty Lifecycle:**
   - Active rental whose `endDate` is in the past -> `GET /api/v1/rentals/:id/penalty` reports `isCurrentlyOverdue: true` and `5%/hr` `estimatedPenaltyAmount` -> Renter records return shipment -> Owner confirms return (`POST /api/v1/rentals/:id/confirm-return`) -> rental stays `RETURNED` (not `COMPLETED`), `UNPAID` penalty record is created, premature `POST /api/v1/reviews` fails (`409`) -> Renter pays via `POST /api/v1/rentals/:id/penalty/payment` -> Admin verifies penalty payment -> penalty becomes `PAID`, rental auto-transitions to `COMPLETED`, item becomes `AVAILABLE`, and review succeeds (`201`).
3. **Flow 5 — Cancellation & Refund Lifecycle (Unpaid, Paid Refund Completed, and Paid Refund Failed):**
   - Unpaid order cancelled by buyer -> auto-`APPROVED`, order `CANCELLED`, item `AVAILABLE`.
   - Paid `PROCESSING` order cancelled by buyer -> `PENDING` -> Admin approves (`PATCH /api/v1/cancellations/:id/decision`, order `CANCELLED`, item `AVAILABLE`) -> Admin creates processing refund (`POST /api/v1/refunds`) -> Admin marks failed (`PATCH /api/v1/refunds/:id/fail`, status `FAILED`, order remains `CANCELLED`) -> On a second paid cancelled rental, Admin completes refund (`PATCH /api/v1/refunds/:id/complete`, refund `COMPLETED`, rental `REFUNDED`).
4. **Flow 6 — Negative Business Flows & Authorization Matrix:**
   - Buying/renting non-existent item (`404`) or own item (`400`); overlapping rental dates (`409`); paying before meet-up agreed (`409`); self-approving meet-up proposal (`403`); wrong `paymentAmount` (`400`); paying after 24h `paymentDeadline` (`400` + auto-cancels); Admin `POST /api/v1/payments/expire-overdue` sweeping expired transactions; disallowed upload MIME (`application/pdf` -> `400`) and >5MB size (`400`); Outsider accessing another user's order/rental/payment/shipment/notification (`403`/`404`); shipping an unpaid order (`409`); reviewing before `COMPLETED` (`409`); owner deactivating an item with active order/rental (`409`).

- [ ] **Step 2: Run full `test`, `test:e2e`, `lint`, and `build` suites**

Run (in `loopy-backend/`): `npm test && npm run test:e2e && npm run lint && npm run build`
Expected: PASS (`0` test failures across unit and E2E suites, `0` lint warnings/errors, `nest build` exit `0`).

- [ ] **Step 3: Commit**

```bash
git add loopy-backend/test/flows-extensions-penalties-cancellations-negative.e2e-spec.ts
git commit -m "test(e2e): verify extension, penalty, cancellation, refund, and negative business flows"
```
