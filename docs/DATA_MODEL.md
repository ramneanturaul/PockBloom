# PockBloom — Data Model (V1)

**Status:** Approved (M0, 2026-11-23). Implemented as Room schema version 1 (M1–M6, no schema change since M1).

Structured data lives in a **Room** (SQLite) database in app-private storage. Simple settings live in **Preferences DataStore**. Goal images are copied into app-private files. Business rules referenced as `Rx.y` are in [FINANCIAL_RULES.md](FINANCIAL_RULES.md).

## Design principles

1. **Records, not totals.** No table stores a balance, total, saved amount, streak length or coin balance. These are always calculated from records (core invariant).
2. **Money is `Long` minor units**, always `> 0`, always with a `currencyCode` next to it.
3. **Dates:** `occurredAt` (UTC epoch millis, exact instant) + `occurredDate` (local `yyyy-MM-dd`, used for grouping). Timestamps `createdAt`/`updatedAt` are UTC epoch millis.
4. **IDs:** user-created financial records use random UUID strings (stable across export/import). Categories and the reward ledger use auto-increment integers.
5. **Gamification tables are separate** from financial tables and never referenced by them.

## Entity overview

```text
 categories 1 ───< transactions
 goals      1 ───< goal_allocations  (reversal links an allocation to an earlier one)
 monthly_budgets          (one row per month, carry-forward)
 weekly_savings_targets   (one row per week, carry-forward)

 activity_days            ┐
 reward_ledger            ├ gamification, independent of money tables
 achievements             ┘
```

## Financial tables

### `categories`

| Column | Type | Constraints / notes |
| --- | --- | --- |
| `id` | INTEGER | PK, auto-increment |
| `type` | TEXT | `INCOME` or `EXPENSE` |
| `name` | TEXT | 1–30 chars; unique per type (case-insensitive) among non-archived, enforced in the repository (R5.1) |
| `emoji` | TEXT | One emoji (grapheme), required |
| `systemKey` | TEXT? | Unique when set. `other_expense`, `other_income`, `starting_balance`, plus keys for seeded defaults. Protected categories can't be deleted (R5.7) |
| `isArchived` | INTEGER (bool) | Archived categories are hidden from the picker (R5.6) |
| `sortOrder` | INTEGER | Display order |
| `createdAt`, `updatedAt` | INTEGER | |

Seeded on first database creation with the defaults from R5.2–R5.4.

### `transactions`

| Column | Type | Constraints / notes |
| --- | --- | --- |
| `id` | TEXT | PK, UUID |
| `type` | TEXT | `INCOME` / `EXPENSE` |
| `amountMinor` | INTEGER | `> 0`, `≤ 100_000_000` (R1.4, R1.5) |
| `currencyCode` | TEXT | ISO 4217, one of the V1 currencies |
| `categoryId` | INTEGER | FK → `categories.id`, **ON DELETE RESTRICT** (categories with transactions are archived, never deleted) |
| `occurredAt` | INTEGER | UTC millis |
| `occurredDate` | TEXT | Local date, indexed; `≥ 2000-01-01`, `≤ today` at save time (R4.2, R4.3) |
| `description` | TEXT? | ≤ 120 chars |
| `createdAt`, `updatedAt` | INTEGER | |

Indexes: `occurredDate`, `categoryId`, `(type, occurredDate)`.

### `monthly_budgets`

| Column | Type | Notes |
| --- | --- | --- |
| `yearMonth` | TEXT | PK, `yyyy-MM` |
| `amountMinor` | INTEGER | `> 0` |
| `currencyCode` | TEXT | |
| `updatedAt` | INTEGER | |

Lookup rule: the row for the month, else the latest earlier row (R6.2).

### `weekly_savings_targets`

| Column | Type | Notes |
| --- | --- | --- |
| `weekStart` | TEXT | PK, the Monday's date `yyyy-MM-dd` |
| `amountMinor` | INTEGER | `≥ 0` (0 = no target) |
| `currencyCode` | TEXT | |
| `updatedAt` | INTEGER | |

Lookup rule: carry-forward like budgets (R8.1).

### `goals`

| Column | Type | Constraints / notes |
| --- | --- | --- |
| `id` | TEXT | PK, UUID |
| `title` | TEXT | 1–40 chars |
| `targetMinor` | INTEGER | `> 0`, `≤ 100_000_000` |
| `currencyCode` | TEXT | |
| `imagePath` | TEXT? | Relative path inside app files, e.g. `goal_images/<uuid>.jpg`. If the file is missing, the UI shows a placeholder illustration |
| `targetDate` | TEXT? | Local date |
| `firstCompletedAt` | INTEGER? | Set once when the goal first reaches its target (R7.8). Drives the one-time celebration |
| `sortOrder` | INTEGER | |
| `createdAt`, `updatedAt` | INTEGER | |

No `savedAmount` or `status` column: both are derived from allocations (R7.2, R7.8).

### `goal_allocations`

| Column | Type | Constraints / notes |
| --- | --- | --- |
| `id` | TEXT | PK, UUID |
| `goalId` | TEXT | FK → `goals.id`, **ON DELETE CASCADE** (deleting a goal deletes its history and returns the money to the free balance, R7.10) |
| `kind` | TEXT | `ALLOCATE` / `WITHDRAW` |
| `amountMinor` | INTEGER | `> 0` |
| `currencyCode` | TEXT | Must match the goal |
| `occurredAt` | INTEGER | |
| `occurredDate` | TEXT | Indexed (weekly savings, calendar) |
| `reversesAllocationId` | TEXT? | Set on a reversal (R7.5); unique when set, so an allocation can be reversed only once |
| `note` | TEXT? | ≤ 80 chars |
| `createdAt` | INTEGER | |

Allocation rows are **append-only**: never updated, only deleted together with their goal.

## Gamification tables

### `activity_days`

| Column | Type | Notes |
| --- | --- | --- |
| `date` | TEXT | PK, local date the action was performed (R10.2, R10.5) |
| `firstActivityType` | TEXT | `TRANSACTION`, `ALLOCATION`, `CHECK_IN` (informational) |
| `createdAt` | INTEGER | |

Insert uses `OnConflictStrategy.IGNORE`.

### `reward_ledger`

| Column | Type | Notes |
| --- | --- | --- |
| `id` | INTEGER | PK, auto-increment |
| `rewardKey` | TEXT | **UNIQUE**, e.g. `daily:2026-11-23` (R10.9) |
| `coins` | INTEGER | `> 0` |
| `earnedAt` | INTEGER | |

### `achievements`

| Column | Type | Notes |
| --- | --- | --- |
| `badgeId` | TEXT | PK, e.g. `FIRST_STEP`, `STREAK_7` (R10.10) |
| `earnedAt` | INTEGER | |

## Preferences (DataStore)

| Key | Type | Default | Notes |
| --- | --- | --- | --- |
| `onboardingCompleted` | Boolean | false | Onboarding shows only while false |
| `nickname` | String | "" | Optional, no legal name |
| `activeCurrency` | String | `RON` | R11 |
| `lastExpenseCategoryId` / `lastIncomeCategoryId` | Long? | null | R4.4 |
| `demoModeEnabled` | Boolean | false | Switches to the demo database (R13.3) |

## Files

| Location | Content |
| --- | --- |
| `filesDir/goal_images/` | Goal images, copied from the system photo picker, downscaled to max 1080 px and re-encoded as JPEG. The original photo URI is not kept, so no long-term media permission is needed. |
| `databases/pockbloom.db` | Real data |
| `databases/pockbloom_demo.db` | Demo data (only if demo mode was enabled) |

## Constraints: where they are enforced

Room annotations don't support SQL `CHECK` constraints. The rules are enforced in three layers:
1. **Domain validation** (pure Kotlin, unit-tested): amounts, lengths, dates, allocation limits.
2. **Repository**, inside a Room `withTransaction` block for multi-step rules (allocation limits, category archive vs delete).
3. **Database**: primary keys, foreign keys (`RESTRICT` / `CASCADE`), unique indexes (`rewardKey`, `systemKey`, `reversesAllocationId`). Instrumented database tests prove these work.

## Schema versioning and migrations

- `exportSchema = true`; schema JSON files are committed under `app/schemas/`.
- V1 ships as schema version 1. Every later change gets an explicit `Migration` and a migration test (`MigrationTestHelper`).
- `fallbackToDestructiveMigration()` is **never** used, because it would silently delete user data.
