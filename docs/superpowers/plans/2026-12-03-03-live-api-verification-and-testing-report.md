# Live Supabase & Maps Verification and Master Testing Report Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Execute live external-integration verification (Supabase PostgreSQL, Supabase Storage public/private buckets, and Nominatim/OSRM Maps) starting from the untested checklist priorities, clean up test artifacts safely, and produce the complete Master Testing Report required by Sections 6 and 9 of `loopy_backend_testing_plan_checklist.md`.

**Architecture:** A non-destructive live verification runner (`loopy-backend/scripts/verify-live-integrations.mjs`, invoked only when `loopy-backend/.env` is present) boots the NestJS app locally against dedicated `e2e_test_*` accounts and exercises real Supabase Storage (`DELETE` item image + private `payment-proofs` upload & signed `proof-url` download), real Nominatim/OSRM Maps endpoints, and real PostgreSQL persistence without repeating already-verified manual items needlessly or leaving orphan test data behind. Results from Plans 1–3 are consolidated into `loopy-backend/TESTING_REPORT.md` and synced into `loopy-backend/loopy_backend_testing_plan_checklist.md`.

**Tech Stack:** Node.js 22 (`fetch`), NestJS 12, Prisma ORM 7 + Supabase PostgreSQL, Supabase Storage (`item-images` public bucket, `payment-proofs` private bucket), OpenStreetMap Nominatim & OSRM.

**Spec:** `loopy-backend/loopy_backend_testing_plan_checklist.md` (Section 2 lines 33–49, Section 4, Section 6, Section 7 Priorities 2–15, Section 8 Rules 1–10, Section 9 Exit Criteria)

## Global Constraints

- Prerequisites: Plans 1 and 2 (`2026-12-03-01-...` and `2026-12-03-02-...`) are completed and green; `loopy-backend/.env` is configured with `DATABASE_URL`, `SUPABASE_URL`, `SUPABASE_SERVICE_ROLE_KEY`, `JWT_SECRET`, and `JWT_REFRESH_SECRET`. (If `loopy-backend/.env` is absent at execution time, stop and ask the user to place `.env` before running live tasks — never fabricate live results.)
- Strictly obey Checklist Section 8 Rules:
  - Use dedicated `loopy_qa_*` test accounts and test records only; never mutate or delete pre-existing user/marketplace records.
  - Never print, log, or commit JWT tokens, passwords, `DATABASE_URL`, or `SUPABASE_SERVICE_ROLE_KEY` into any file or report.
  - Verify database state and Supabase Storage bucket state in addition to HTTP status codes.
  - Continue from untested manual priorities (`DELETE` item image -> upload payment proof -> create payment & access `proof-url` -> Maps & lifecycle spot-checks) rather than redundantly repeating already-passed manual checks without reason.

## Review Focus

1. Missing or partial `loopy-backend/.env` (`SUPABASE_URL` / `SUPABASE_SERVICE_ROLE_KEY` / `DATABASE_URL` unset) — pre-flight check must validate required env keys by presence only (never printing values) and halt clearly with `BLOCKED` status rather than crashing mid-run or faking `PASS`.
2. Orphaned objects in Supabase Storage `item-images` and `payment-proofs` buckets if an assertion fails mid-script — wrap live storage checks in `try / finally` cleanup that removes any `loopy_qa_*` test objects and DB rows created during the run.
3. False-positive `DELETE /api/v1/items/:itemId/images/:imageId` check — must verify BOTH that `"Item_Images"` row is gone in PostgreSQL AND that the Supabase Storage object is actually removed from the `item-images` bucket via the Supabase Storage list/download check (not cached CDN headers alone).
4. Private `payment-proofs` bucket exposure — must verify BOTH that `GET /api/v1/payments/:id/proof-url` returns a working `200` signed download URL AND that direct unauthenticated public URL access (`/storage/v1/object/public/payment-proofs/<path>`) is rejected (`400`/`404`) confirming bucket privacy.
5. Secret leakage in `TESTING_REPORT.md` — redact all tokens, signed query signatures (`?token=...`), passwords, and connection strings as `<REDACTED>` when recording request/response evidence.

---

## File Structure

- Create: `loopy-backend/scripts/verify-live-integrations.mjs` — non-destructive, secret-redacting live integration verification script for Supabase Storage (`DELETE` item image + private `payment-proofs` upload/download), Maps (Nominatim/OSRM), and live PostgreSQL transaction lifecycle checks, writing sanitized JSON summary to `.superpowers/live-verification-results.json` (untracked).
- Create: `loopy-backend/TESTING_REPORT.md` — English Master Testing Report following Checklist Section 6's exact table schema (`No. | Module | Endpoint / Business Flow | Scenario | Expected Result | Actual Result | Status`) plus Automated Test Summary, Coverage Evaluation, and Bugs Found & Fixed log.
- Modify: `loopy-backend/loopy_backend_testing_plan_checklist.md` — update completed checkboxes and Section 7 priority status table to reflect verified state.

---

### Task 1: Live Supabase Storage (`DELETE` Image & Private Payment Proof) and Maps Verification

**Files:**
- Create: `loopy-backend/scripts/verify-live-integrations.mjs`

**Interfaces:**
- Consumes: `loopy-backend/.env` (read at runtime, never logged), `AppModule` + `setupApp` (booted on an ephemeral localhost port `127.0.0.1:0`), `PrismaService`, `StorageService`.
- Produces: Sanitized verification evidence for Checklist Priorities 2, 3, 4, and 6–14 (`DELETE` item image in DB + Storage, payment proof signed upload + `POST /payments` + private bucket block check + signed `proof-url` download, Nominatim/OSRM Maps endpoints, and live PostgreSQL E2E purchase/rental/penalty/refund persistence).

- [ ] **Step 1: Check `loopy-backend/.env` key presence (without printing values)**

Run (in `loopy-backend/`):
`node -e "import('dotenv/config').then(() => { const req = ['DATABASE_URL','SUPABASE_URL','SUPABASE_SERVICE_ROLE_KEY','JWT_SECRET','JWT_REFRESH_SECRET']; const missing = req.filter(k => !process.env[k]); console.log(missing.length ? 'MISSING:' + missing.join(',') : 'ENV_OK'); process.exit(missing.length ? 1 : 0); })"`
Expected: `ENV_OK` (if `MISSING:...`, stop and ask the user to provide `.env` before continuing this plan).

- [ ] **Step 2: Implement `loopy-backend/scripts/verify-live-integrations.mjs`**

Script responsibilities:
1. Boot `AppModule` with `setupApp(app)` on `127.0.0.1:0` and apply pending migrations check (`PrismaService` connectivity).
2. Create isolated `loopy_qa_seller`, `loopy_qa_buyer`, and `loopy_qa_admin` test users (tagged by unique run UUID) inside a `try / finally` block that cleans up all created rows and storage objects on exit.
3. **Priority 2 (`DELETE` item image):** Create test item -> `POST /items/:id/images/upload-url` -> `PUT` tiny valid 1x1 PNG buffer to `signedUrl` -> `POST /items/:id/images` -> `DELETE /items/:id/images/:imageId` (`204`) -> verify `"Item_Images"` count is `0` in PostgreSQL AND Supabase Storage `list('items/' + itemId)` no longer contains the file.
4. **Priorities 3 & 4 (Payment proof upload & `proof-url`):** Create order + agree meet-up -> `POST /payments/proof-upload-url` -> `PUT` 1x1 PNG buffer to `signedUrl` -> verify `/storage/v1/object/public/payment-proofs/<path>` fails (`!= 200`, proving bucket is private) -> `POST /payments` (`201`) -> `GET /payments/:id/proof-url` (`200`) -> `GET` the returned `signedUrl` (`200`, `image/png`) -> Admin `PATCH /payments/:id/verify` (`200`).
5. **Maps & Live E2E Persistence Check:** Exercise `/api/v1/maps/search?q=Kemanggisan`, `/api/v1/maps/autocomplete?q=Binus`, `/api/v1/maps/geocode`, `/api/v1/maps/distance`, and complete shipment + receipt + review on the test order in PostgreSQL, recording sanitized statuses (all tokens/URLs redacted) before cleaning up test rows/files in `finally`.

- [ ] **Step 3: Run `verify-live-integrations.mjs` and inspect sanitized output**

Run (in `loopy-backend/`): `node scripts/verify-live-integrations.mjs`
Expected: all live checks print `PASS` (or clearly report any external bucket/schema misconfiguration to fix) and `finally` cleanup reports `0` leftover test rows/files.

- [ ] **Step 4: Commit**

```bash
git add loopy-backend/scripts/verify-live-integrations.mjs
git commit -m "test(live): add non-destructive live Supabase Storage, DB, and Maps verification script"
```

---

### Task 2: Master Testing Report & Checklist Update

**Files:**
- Create: `loopy-backend/TESTING_REPORT.md`
- Modify: `loopy-backend/loopy_backend_testing_plan_checklist.md`

**Interfaces:**
- Consumes: Real command outputs from Plan 1 (`npm test`, `npm run test:cov`, `npm run lint`, `npm run build`), Plan 2 (`npm run test:e2e`), and Plan 3 Task 1 (`node scripts/verify-live-integrations.mjs`).
- Produces: Complete English `loopy-backend/TESTING_REPORT.md` and updated `loopy-backend/loopy_backend_testing_plan_checklist.md`.

- [ ] **Step 1: Write `loopy-backend/TESTING_REPORT.md` with real verified evidence**

Include:
1. **Automated Testing & Coverage Summary:** Exact test file count, passing/failing test counts, `oxlint` result, `nest build` result, and per-module coverage table.
2. **Bugs & Regressions Discovered and Fixed:** Root cause, affected files, fix summary, and regression tests added (merge regressions in `package.json` / `schema.prisma` / `AppModule`, storage path & owner proof-access fixes, plus any E2E/live findings).
3. **Master Testing Table (Section 6 format):** Every scenario across Stages 1–7 and Flows 1–6 with `No. | Module | Endpoint / Business Flow | Scenario | Expected Result | Actual Result | Status` (`PASS` / `BLOCKED` with redacted evidence, never fabricating any unrun live check).

- [ ] **Step 2: Update checkboxes and Section 7 status table in `loopy-backend/loopy_backend_testing_plan_checklist.md`**

Check `[x]` only on items verified with actual run evidence in this session, and update Section 7 & Section 9 status lines accurately.

- [ ] **Step 3: Run final regression gate (`lint`, `build`, `test`, `test:e2e`)**

Run (in `loopy-backend/`): `npm run lint && npm run build && npm test && npm run test:e2e`
Expected: PASS (`0` failures, `0` lint warnings/errors, clean build).

- [ ] **Step 4: Commit**

```bash
git add loopy-backend/TESTING_REPORT.md loopy-backend/loopy_backend_testing_plan_checklist.md
git commit -m "docs(testing): add master backend testing report and update checklist"
```
