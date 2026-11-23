# PockBloom — Financial Rules (V1)

**Status:** Approved by the owner on 2026-11-23 (M0). Implemented and tested: R1–R9 (M1–M4) and the R11 currency filters used by them. R10, R12, R13 and currency switching (R11.5) are still to come (M5–M6).
**Applies to:** every amount the app calculates or displays.

These rules are the contract between the product and the code. Every rule below gets JVM unit tests in the milestone that implements it (see [TEST_PLAN.md](TEST_PLAN.md)). If code and this document disagree, the code is wrong until this document is changed and approved.

> **Core invariant.** Every financial total shown on screen must be reproducible from persisted records plus the rules in this document. The app never stores a running total, a cached balance or a "saved amount" field that could drift away from the underlying records.

> **Planning, not banking.** All amounts are records the user enters. PockBloom never moves, holds or blocks real money, and the UI must never suggest otherwise. Wording uses "tracked", "set aside" and "planned", never "transferred" or "deposited".

---

## R1. Money representation

| Rule | Detail |
| --- | --- |
| R1.1 | Amounts are stored and calculated as `Long` **integer minor units** (bani for RON, cents for EUR/USD/GBP). `12.50 RON` is stored as `1250`. |
| R1.2 | Floating point (`Float`, `Double`) is never used for money: not for storage, arithmetic, parsing or formatting. |
| R1.3 | V1 supports only currencies with **2 minor digits**: RON (default), EUR, USD, GBP. This keeps parsing and display uniform. Other currencies are a later change. |
| R1.4 | Every stored amount is **strictly positive** (`> 0`). The direction (income vs expense, allocate vs withdraw) comes from a type field, never from a sign. |
| R1.5 | Maximum single amount: **1,000,000.00** (`100_000_000` minor units). Larger inputs are rejected with a friendly validation message. This blocks typos and keeps every sum far below `Long` overflow. |
| R1.6 | Input parsing accepts digits with at most one decimal separator (`.` or `,`) and at most 2 decimals. `12`, `12.5`, `12,50` are valid; `12.505`, `-3`, `0`, `0.00`, `abc`, empty input are rejected. Parsing is done on the string, digit by digit, never through `toDouble()`. |
| R1.7 | Display formatting uses the active currency's symbol/code and the device locale's grouping, e.g. `1,250.00 RON`. Formatting never rounds because values are already exact. |
| R1.8 | Divisions that can produce fractions (daily guide, percentages) use integer division and **round down** (floor). Rounding down never overstates what the user has. |

## R2. Core concepts and definitions

| Term | Meaning in PockBloom |
| --- | --- |
| **Income** | Money the user says they received (allowance, gift, job...). A `Transaction` with `type = INCOME`. |
| **Expense** | Money the user says they spent. A `Transaction` with `type = EXPENSE`. |
| **Monthly budget** | A spending **limit the user plans** for a calendar month. It is not money; it is a target. |
| **Tracked balance** | Money the app believes the user has, based only on what they logged: all income minus all expenses. |
| **Goal allocation** | The user declares "I'm setting aside X for goal G". It moves part of the tracked balance into a goal. It is **not** an expense and does not change the tracked balance. |
| **Free balance** | Tracked balance that is not set aside for any goal. |
| **Actual savings** | The net amount set aside into goals (allocations minus withdrawals). This is the only thing PockBloom calls "saved". |
| **Planned savings** | A weekly savings target the user chooses. A plan, not money. |

**Unspent budget is not savings.** If the user's budget is 500 and they spend 300, the 200 left is *unspent budget*, not savings. Savings only exist when the user explicitly allocates money to a goal.

## R3. Periods and dates

| Rule | Detail |
| --- | --- |
| R3.1 | All dates use the device's **local time zone** at the moment of the calculation. |
| R3.2 | Each transaction and allocation stores both an exact instant (`occurredAt`, UTC epoch millis) and the **local calendar date** it was entered for (`occurredDate`, `yyyy-MM-dd`). All period grouping uses `occurredDate`, so a record never jumps to another day if the user later travels or the time zone changes. |
| R3.3 | **Month** = calendar month in local time (1st to last day). |
| R3.4 | **Week** = ISO week, **Monday to Sunday** (matches the mockup calendar). A week belongs to the date of its Monday, even when it spans two months or two years (e.g. Mon 29 Dec 2025 – Sun 4 Jan 2026 is one week). |
| R3.5 | **Today** is the local date when the calculation runs. Calculations take the current date as a parameter (via an injected `Clock`), so tests can fix the date. |

## R4. Transactions

| Rule | Detail |
| --- | --- |
| R4.1 | Required fields: type, amount (R1), category, date and time. Description is optional (max 120 characters). Currency is the active currency at creation time. |
| R4.2 | **Backdating is allowed** to any date from 2000-01-01 up to today. |
| R4.3 | **Future dates are not allowed** in V1 (planned/recurring transactions are out of scope). |
| R4.4 | The default date/time is "now". The last used category per type is remembered as the default. |
| R4.5 | **Editing** a transaction updates the record in place and sets `updatedAt`. Because all totals are derived (core invariant), every summary that includes the old or new date updates automatically, including past months. There is no "frozen" monthly history. |
| R4.6 | **Deleting** requires confirmation and removes only that record. |
| R4.7 | **Corrections** are made by editing the original transaction. |
| R4.8 | **Refunds:** a full refund is recorded by deleting the original expense; a partial refund by editing the original expense down. This keeps income meaning "money received" and keeps budgets honest. (A dedicated refund type is a possible later improvement.) |
| R4.9 | Editing or deleting a transaction never removes coins or badges already earned (see R10). |

## R5. Categories

| Rule | Detail |
| --- | --- |
| R5.1 | Each category has a name (1–30 chars), an emoji, and a type (income or expense). Names are unique per type, case-insensitive, among non-archived categories. |
| R5.2 | Default expense categories: Music & subscriptions 🎵, Beauty 💅, Food 🍔, Outings 🥂, Shopping 🛍️, Other 📦. |
| R5.3 | Default income categories: Allowance 💵, Pocket money 🪙, Gifts 🎁, Part-time job 💼, Other ✨. |
| R5.4 | A system income category **Starting balance 🌱** exists for the optional onboarding balance (R6.4). It is not shown in the normal picker and cannot be deleted. |
| R5.5 | Renaming or changing the emoji of a category changes how all its past transactions are displayed (they reference the category, they don't copy its name). |
| R5.6 | **Deleting a category with no transactions** removes it. **Deleting a category that has transactions archives it**: it disappears from the picker and filters for new entries, but existing transactions keep it and still display it. No transaction is ever deleted or recategorized silently. |
| R5.7 | The two "Other" categories and "Starting balance" cannot be deleted or archived, so there is always a valid fallback. |

## R6. Budget and balances

All sums below include only records in the **active currency** (R11).

Let, for a month `M`:
- `I(M)` = sum of income with `occurredDate` in `M`
- `E(M)` = sum of expenses with `occurredDate` in `M`
- `B(M)` = monthly budget for `M` (R6.2)

And over all time:
- `I_all`, `E_all` = sums of all income / expenses
- `A_all` = sum of all allocations − sum of all withdrawals, across all goals

| Rule | Formula / detail |
| --- | --- |
| R6.1 | **Remaining budget** `R(M) = B(M) − E(M)`. Can be negative. |
| R6.2 | The monthly budget is stored **per month**. If a month has no stored budget, it uses the most recent earlier month's budget (carry forward). Changing the budget in Settings writes the value for the **current month** only, so past months keep the budget they had. If no budget was ever set, `B = 0` and the dashboard shows a "Set your budget" empty state instead of numbers. |
| R6.3 | **Tracked balance** `T = I_all − E_all`. Can be negative if the user logs more expenses than income. |
| R6.4 | **Starting balance (optional):** during onboarding the user may enter how much money they have right now. It is saved as one income transaction in the "Starting balance" category, dated on the onboarding day. It counts toward `T` but is **excluded from `I(M)`** in the dashboard's "income this month" figure, so it isn't mistaken for earnings. |
| R6.5 | **Free balance** `F = T − A_all`. Can be negative (expenses happened that weren't covered by logged income). |
| R6.6 | **Available to spend now** `S = max(0, min(R(current month), F))`. The user can't spend beyond their plan or beyond the money they've tracked. This is the dashboard's headline number. |
| R6.7 | **Daily guide** = `floor(S / daysLeftInMonthIncludingToday)`, using **S** from R6.6, so the guide never suggests more than the user can spend. Shown as "about X per day for the rest of the month" only when it is above 0. It is guidance, not a rule. *(Changed 2026-11-23 by the owner, Q11; previously based on `max(R, 0)`.)* |
| R6.8 | Dashboard "income this month" = `I(M)` excluding Starting balance. "Expenses this month" = `E(M)`. |
| R6.9 | **Overspending** (`R(M) < 0`) is shown as "Over budget by `|R(M)|`" with a coral accent **plus** an icon and text, never color alone. Copy: "You're a little over budget. Let's make a plan!" Overspending is never blocked: real spending already happened and must be loggable. |
| R6.10 | **Negative free balance** (`F < 0`) shows a neutral hint: "Your tracked balance is below zero. Maybe some income isn't logged yet?" Allocations are blocked while `F ≤ 0` (R7.3). |
| R6.11 | **Spending limited by logged money:** when a budget is set, `R > 0` and `F ≤ 0`, S is 0 because no money is logged, not because the plan is used up. The dashboard then explains this ("Log the money you have (income) to see how much you can spend.") with a button that opens the add-income form. *(Added 2026-11-23, owner request.)* |

## R7. Goals and allocations

| Rule | Detail |
| --- | --- |
| R7.1 | A goal has a title (1–40 chars), target amount (R1, > 0), optional image, optional target date (today or later at creation), creation date. |
| R7.2 | **Saved amount** of a goal `G` = sum of its allocations − sum of its withdrawals. It is always derived, never stored. Invariant: `saved(G) ≥ 0`. |
| R7.3 | **Allocate:** amount `a` is valid if `0 < a ≤ F` (free balance) **and** `a ≤ target(G) − saved(G)` (no overfilling a goal). The validation and the insert run in **one database transaction**, so two quick taps can't both pass. |
| R7.4 | **Withdraw / adjust:** amount `w` is valid if `0 < w ≤ saved(G)`. The money returns to the free balance. |
| R7.5 | **Reverse an allocation:** creates a withdrawal of the same amount linked to the original (`reversesAllocationId`). Original records are never edited or deleted, so the savings history stays complete. A reversal is only allowed if `saved(G)` stays `≥ 0`. |
| R7.6 | Allocations and withdrawals never count as income or expense and never change `T`, `I(M)`, `E(M)` or `R(M)`. They move money between "free" and "set aside". **Money is conserved:** `F + Σ saved(G) = T` at all times. This identity is a required unit test and database test. |
| R7.7 | **Progress %** = `floor(saved × 100 / target)`, capped at 100. Always shown as text too ("720 of 1,200 RON · 60%"). |
| R7.8 | **Completion:** a goal is completed when `saved ≥ target`. The first time this happens, `firstCompletedAt` is recorded, the celebration animation plays once and the completion reward is granted once (R10). If the user later withdraws below target, the goal shows as active again; the badge and coins stay. |
| R7.9 | **Editing the target** below the saved amount is allowed; the goal becomes completed and the excess can be withdrawn. |
| R7.10 | **Deleting a goal** (with confirmation) deletes its allocation history and returns its saved amount to the free balance. The dialog states the amount, e.g. "120 RON will go back to your free balance." |
| R7.11 | **Spending on a completed goal:** the user withdraws from the goal, then records the expense. (A one-tap "I bought it!" shortcut can come later.) |

## R8. Weekly savings planning

| Rule | Detail |
| --- | --- |
| R8.1 | **Weekly target** (planned savings) is stored per week (by Monday date) with carry-forward like R6.2. Editing it changes the current week and onward, not past weeks. A target of 0 or unset means "no target". |
| R8.2 | **Actual weekly savings** = allocations − withdrawals with `occurredDate` in that week (Mon–Sun), across all goals. |
| R8.3 | **Progress** = `floor(max(actual, 0) × 100 / target)`, capped at 100. |
| R8.4 | **Reached** = `target > 0 && actual ≥ target`. |
| R8.5 | A negative weekly actual (more withdrawn than allocated) shows 0% with a neutral note. Never shaming copy. |
| R8.6 | The calendar shows the week that contains the selected day. |

## R9. Calendar day status

For a day `d` in month `M` with `D` days, `prorated(d) = B(M) × dayOfMonth(d) / D`, and `cum(d)` = expenses from the 1st of `M` through `d`.

| Status | Condition | Shown as |
| --- | --- | --- |
| No activity | No transactions and no allocations dated `d` | Plain day number, no marker |
| Future | `d` after today | Plain, no marker |
| Saved | Day has a net positive allocation (overrides the statuses below) | 🌱 marker + "Saved" label |
| On track | `cum(d) × 100 ≤ prorated(d) × 85` | Mint dot + check icon |
| Near limit | `cum(d) ≤ prorated(d)` | Lilac dot + "!" icon |
| Over plan | `cum(d) > prorated(d)` | Coral dot + up-arrow icon |
| No budget | `B(M) = 0` | Activity dot only, no pace status |

Comparisons are rearranged so they use only integer multiplication (no division). Each status has an icon and accessibility label, never color alone. The selected day lists its transactions, with daily income and expense totals.

## R10. Streaks and rewards (gamification, kept separate from money)

| Rule | Detail |
| --- | --- |
| R10.1 | A day **qualifies** when the user does at least one of: add or edit a transaction, add an allocation or withdrawal, or tap the dashboard **"Daily check-in"** ("I reviewed my budget today"). Simply opening the app does not count. |
| R10.2 | A qualifying day is stored once in `activity_days` (primary key = local date, insert-or-ignore). Repeating actions on the same day changes nothing. |
| R10.3 | **Current streak** = number of consecutive qualifying days ending today; if today isn't qualified yet, ending yesterday (the streak is still alive until today ends). Otherwise 0. |
| R10.4 | **Longest streak** = longest run in `activity_days`. Both are derived, never stored. |
| R10.5 | The activity date is the date the action was **performed**, not the transaction's date, so backdating can't fake a past streak. |
| R10.6 | No rule depends on income, saving money daily or staying under budget. Days without income are never penalized. |
| R10.7 | A broken streak shows: "A fresh start is always possible. Your progress still counts." Earned badges, coins and the longest streak remain. |
| R10.8 | **Coins** are virtual points with no real-money value; they can't be bought, sold, transferred or converted. In V1 they can't be spent (no shop). |
| R10.9 | Every coin grant has a deterministic, **unique reward key** stored with a unique index, so the same reward can never be granted twice: |

| Reward key | Coins | Trigger |
| --- | --- | --- |
| `daily:<date>` | 5 | First qualifying action of a day |
| `streak:<length>:<streakStartDate>` | 20 / 50 / 150 | Streak reaches 3 / 7 / 30 days |
| `first_transaction` | 10 | First transaction ever |
| `first_goal` | 10 | First goal created |
| `goal_completed:<goalId>` | 50 | Goal completed for the first time |
| `weekly_target:<weekMonday>` | 15 | Weekly savings target reached |

| Rule | Detail |
| --- | --- |
| R10.10 | **Badges** (each earned once, unique by id): First Step (first transaction), Dreamer (first goal), 3-Day Sprout / 7-Day Bloom / 30-Day Garden (streaks), Goal Getter (first goal completed), Weekly Saver (first weekly target reached). |
| R10.11 | Coins and badges are never taken away in V1, even if the triggering record is later edited or deleted. |
| R10.12 | Coin balance = sum of the reward ledger. Derived, never stored separately. |

## R11. Currency

| Rule | Detail |
| --- | --- |
| R11.1 | There is one **active currency** (RON by default), chosen in onboarding and changeable in Settings. |
| R11.2 | Each financial record stores the currency code it was created in. |
| R11.3 | **No conversion ever.** PockBloom has no exchange rates and never changes a stored amount because of a currency change. |
| R11.4 | If no financial records exist, the currency can be changed freely. |
| R11.5 | If records exist, changing currency shows a confirmation: "Your existing records stay in RON and won't be converted. Totals will only include records in EUR." After confirming, totals, budgets, goals and allocations only use records in the new currency. Older records stay visible in history with their own currency code and a "not included in totals" label. Switching back makes them count again. |
| R11.6 | Goals keep their own currency; a goal in a non-active currency is shown read-only with a note, and can't receive allocations until the user switches back. |

## R12. "Can I afford it?"

Input: price `p` (R1) and optional product name. Uses current-month `R`, `F`, `S` from R6 and the current week's target from R8.

| Result | Condition | Message tone (example) |
| --- | --- | --- |
| Fits comfortably | `p ≤ S` and `R − p ≥ B / 10` | "This fits in your plan. You'd still have X left this month." |
| Fits, but tight | `p ≤ S` and `R − p < B / 10` | "It fits, but it would leave only X for the rest of the month." |
| Over monthly plan | `p > R` and `p ≤ F` | "Here's how this purchase could affect your goals: it would put you X over your monthly plan." |
| More than tracked money | `p > F` | "This is more than your free balance right now. Saving X more would get you there." |

| Rule | Detail |
| --- | --- |
| R12.1 | It also shows the effect on savings: free balance after purchase `F − p`, and if the current week's target isn't reached yet, whether `F − p` still covers the remaining weekly target. |
| R12.2 | It **never records anything automatically.** Two explicit buttons: "Not now" (closes) and "Record this expense" (opens the add-expense form prefilled; the user still has to save). |
| R12.3 | No investment, credit or loan suggestions, no guarantees, no shaming. Wording is guidance ("could", "would"), never a verdict ("you can't afford this"). |

## R13. Data deletion, export and demo mode

| Rule | Detail |
| --- | --- |
| R13.1 | "Delete all data" (double confirmation) removes the database, preferences and stored goal images, then returns to onboarding. |
| R13.2 | Export writes a JSON file of all records to a location the user picks (Android's file picker; no storage permission). It contains exactly the persisted records, no derived totals. |
| R13.3 | **Demo mode** (explicit switch in Settings) uses a **separate database file** filled with sample data. Real data is never mixed with or overwritten by demo data, and turning demo mode off returns to the real data untouched. |

---

## Worked example

Budget for November: 500.00 RON. Starting balance on Nov 1: 300.00. Nov 3 allowance: 200.00. Nov 5 food: 30.00. Nov 10 allocate 100.00 to "Headphones" (target 200.00). Nov 12 shopping: 120.00. Today: Nov 12.

| Value | Calculation | Result |
| --- | --- | --- |
| `I(Nov)` shown | 200.00 (starting balance excluded) | 200.00 |
| `E(Nov)` | 30 + 120 | 150.00 |
| `R(Nov)` | 500 − 150 | 350.00 |
| `T` | 300 + 200 − 150 | 350.00 |
| `A_all` | 100 | 100.00 |
| `F` | 350 − 100 | 250.00 |
| `S` | max(0, min(350, 250)) | 250.00 |
| Daily guide | floor(250.00 / 19 days left incl. today), from S (R6.7) | 13.15 |
| Headphones | 100 / 200 | 50% |
| Conservation | `F + saved = 250 + 100 = 350 = T` | ✔ |

This example becomes a unit test in M2/M4.
