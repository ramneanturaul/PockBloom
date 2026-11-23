# Changelog

## [1.0.0] — 2026-11-23

First complete V1 build (debug APK, not signed for Google Play). Milestones M1–M6 below.

### M6 — Onboarding, settings and final stabilization, version 1.0.0 (2026-11-23)
- Onboarding on first launch only: welcome with "Your data stays on this phone", nickname (optional) and currency, monthly budget and starting balance (optional), first goal (optional). Rotation keeps what you typed.
- Home greets you by nickname ("Hi, Ana! 👋").
- Profile: nickname, monthly budget, categories, all transactions, currency, privacy, export, demo mode, delete all data, app version.
- Currency: changes right away when there are no records; otherwise asks first and explains that old records stay in their currency and aren't converted (R11.4, R11.5).
- Privacy screen: stored only on this phone, no bank, no ads or tracking, photos, backups, deleting data.
- Export my data: JSON file of every record through Android's file picker, no permission (R13.2).
- Demo mode: separate demo database with fresh sample data and a "Demo mode · sample data" banner; turning it off brings your own data back untouched (R13.3).
- Delete all data: two confirmations, then everything is removed and onboarding starts again (R13.1).
- Accessibility: text buttons in Deep Plum for contrast; singular/plural texts.
- Fix found during M6: data saved right after "Delete all data" could be lost when the old database connection closed. Databases now stay open and are emptied instead (DECISIONS D12.2).
- Version 1.0.0. Tests: 283 JVM unit tests, 73 emulator tests.
- Docs: DECISIONS D12; TEST_PLAN M6 manual checks; USER_GUIDE complete; README phone instructions.

### M5 — Streaks, rewards and "Can I afford it?" (2026-11-23)
- Rewards tab: current and longest streak, daily check-in, virtual coin total with a "no real-money value" note, the seven V1 badges (earned / not yet, as text) and the 15 most recent rewards.
- Home: "Your streak" card with **Daily check-in** ("I reviewed my budget today"); once the day counts it shows "Checked in today ✓". A broken streak shows "A fresh start is always possible. Your progress still counts." (R10.7).
- A day counts when you add or edit a transaction, set money aside, take it out or check in (R10.1). It is recorded once per day, on the day you do it, so backdated entries can't fake a past streak (R10.2, R10.5).
- Coins and badges with unique keys, so nothing is granted twice (R10.9, R10.10): daily 5, first transaction 10, first goal 10, goal completed 50, weekly target 15, streaks of 3/7/30 days 20/50/150. Never taken away (R10.11).
- "Can I afford it?" from Home: optional name and price; shows "fits comfortably", "fits, but tight", "over your monthly plan" or "more than your free balance" with icon + text, the free balance after the purchase and the effect on this week's savings target (R12). It records nothing: **Not now** closes, **Record this expense** opens a prefilled expense form that still has to be saved.
- Domain: `StreakCalculator`, `RewardRules`, `AffordabilityCalculator`, `GamificationUseCase` (`ProgressRecorder` hook), `ObserveRewardsUseCase`, `CheckAffordabilityUseCase`. Data: `GamificationDao`, `RoomGamificationRepository`. No schema change (still version 1).
- Tests: 263 JVM unit tests, 60 emulator tests.
- Docs: DECISIONS D11; TEST_PLAN M5 manual checks (MT-14, MT-15); ARCHITECTURE §5 updated.

### M4 — Vision Board (2026-11-23)
- Goals tab (Vision Board): photo tiles with title, "X of Y", progress bar with percentage and a "Completed 🌼" label; free balance and total set aside at the top; empty state with "Create a goal".
- Create and edit goals: name (1–40), target amount, optional target date (today or later), optional photo from the system photo picker (no permission). The photo is copied into the app, downscaled to 1080 px and survives being deleted from the gallery; a missing file shows a placeholder.
- Goal details: large photo that gets more colorful as the goal fills up, progress, amount to go, target date, savings history (newest first) with notes and "Undo".
- Add to goal / Take out with the limits shown up front and friendly inline refusals (R7.3, R7.4). Undo creates a linked withdrawal; nothing is ever edited or deleted (R7.5).
- Every ledger write is checked and saved in one database transaction, so two quick taps can't both pass (R7.3). Money is conserved: free balance + all goals = tracked balance (R7.6).
- Completion: recorded once, gentle celebration "You did it! Your goal is officially blooming! 🎉" (no motion when "Remove animations" is on). Lowering the target below the saved amount also completes it (R7.9).
- Delete a goal with a confirmation that says how much goes back to the free balance (R7.10); its history and photo are removed.
- Home: free balance line and a "Your goals" card with the total set aside and the first active goal.
- The weekly savings target and the calendar's 🌱 "Saved" days now fill from real allocations (R8.2, R9).
- Domain: `GoalCalculator`, `GoalLedgerRules`, `GoalValidator`, goal use cases. Data: `GoalDao`, `RoomGoalRepository.appendToLedger`, `FileGoalImageStore`. No schema change (still version 1).
- Tests: 210 JVM unit tests, 50 emulator tests.
- Docs: DECISIONS D10; TEST_PLAN M4 manual checks (MT-10 to MT-13).

### M3 — Calendar and weekly planning (2026-11-23)
- Calendar tab: Monday-first month grid with previous/next month (January 2000 up to the current month) and a "Today" shortcut. Today is outlined, the selected day is filled.
- Day status per R9: On track ✓ (mint), Near your limit ! (lilac), Over plan ↑ (coral), Saved 🌱, Activity dot when no budget is set. Every marker has an icon and a spoken label, and a legend explains them in words.
- Day details: full date, status, daily income and expense totals, money set aside for goals, and the day's transactions (tap to open). Friendly empty and future-day states.
- Weekly savings target (R8): card for the week of the selected day with progress bar, "X of Y", "X to go" or "Weekly target reached!", and a neutral note when more was withdrawn than set aside. Set, edit or remove the current week's target; it carries forward to later weeks, past weeks keep theirs.
- Domain: `CalendarCalculator` (integer-only R9 comparisons), `WeeklySavingsCalculator`, `WeeklyTargetResolver`, `Weeks`, `ObserveCalendarUseCase`, `SetWeeklyTargetUseCase`.
- Data: weekly target DAO and repository; the goal ledger can now be read row by row. No schema change (still version 1).
- Large font sizes: day circles grow with the text and weekday names switch to one letter.
- Tests: 161 JVM unit tests, 34 emulator tests.
- Docs: DECISIONS D9; TEST_PLAN M3 manual checks (MT-08, MT-09).

### M2 — Transactions and budget (2026-11-23)
- Add, edit, view and delete income and expenses (delete asks for confirmation). Quick-add form with a large amount field, Expense/Income switch, emoji category chips, date picker limited to 2000-01-01…today, optional description and inline validation (R1, R4).
- The last used category per type is preselected (R4.4). Entered form data survives screen rotation.
- Transaction list grouped by day, with filters for type, category and period (this month, last month, this year, all time) and the filtered totals.
- Categories: add, rename (emoji + name), remove. A used category is archived and keeps its past transactions; "Other" and "Starting balance" can't be removed (R5).
- Monthly budget per month with carry-forward (R6.2), set from the dashboard or Profile.
- Dashboard with real data: available to spend, daily guide, budget progress with text, remaining or over-budget message with icon, income and expenses this month, tracked balance with the negative-balance hint, recent transactions, empty states (R6).
- Domain: `BudgetCalculator`, `BudgetResolver`, `TransactionValidator`, `CategoryValidator`, `CategoryRemovalPolicy`, use cases for saving transactions, categories and budgets, and the dashboard.
- Data: DAOs and Room repositories for transactions, categories, budgets and the goal ledger total. No schema change (still version 1).
- Owner decision Q11: the daily guide now uses available-to-spend (R6.7 changed), and the dashboard explains a 0.00 "Available to spend" caused by no logged income, with an "Add income" button (new R6.11).
- Tests: 109 JVM unit tests, 27 emulator tests (database, repositories, navigation and the main transaction, budget and category flows).
- Docs: USER_GUIDE.md added; DECISIONS D8 and Q11.

### M1 — Android foundation (2026-11-23)
- Android project: Gradle 9.9.2 wrapper, version catalog, single `app` module, package `com.pockbloom.app`, minSdk 26, compileSdk 37.1, targetSdk 36.
- Design system: brand colors, Poppins and Nunito Sans fonts (bundled, SIL OFL), shapes, cards, buttons, progress bar, empty, loading and error states.
- Navigation 3 shell with a 5-tab bottom bar and a quick-add button. Feature screens are placeholders that say which milestone delivers them.
- Room database v1 with every V1 table from DATA_MODEL; default categories seeded once; DataStore preferences.
- `Money` value class, input parser and formatter (FINANCIAL_RULES R1).
- Vector adaptive launcher icon redrawn from the logo; in-app logo with transparent background.
- Logo v2 (owner feedback): starting from the original logo, only the coin (rim, inner ring, star, raised slightly) and the pocket's stitching (now a zipper) changed. Applied to the launcher icon, the themed (monochrome) icon and the in-app logo. Sources: `design/PockBloom_Logo_v2.png`, `design/PockBloom_Icon_v2.svg`.
- Privacy: no permissions, backups and device transfer disabled.
- Tests: 38 JVM unit tests, 9 emulator tests (database + navigation). Permission check script.
- GitHub Actions: `ci.yml` (build, unit tests, lint, permission check, APK artifact) and `android-tests.yml` (emulator tests).
- Docs: README build/run instructions, AGENTS.md; design PNGs moved to `design/`.
- Decision changes: compileSdk 37 → 37.1 (required by Compose 1.13).

### M0 — Planning (2026-11-23)
- Added planning documents: FINANCIAL_RULES, DATA_MODEL, ARCHITECTURE, DECISIONS, IMPLEMENTATION_PLAN, TEST_PLAN, TEST_REPORT.
- Key proposed decisions: money stored as integer minor units; all totals derived from records; append-only goal allocation ledger; single `app` module with manual DI; Navigation 3; minSdk 26 / targetSdk 36; no internet permission, no notifications, light theme only in V1.
- No application code yet.
