# Changelog

## [Unreleased]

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
