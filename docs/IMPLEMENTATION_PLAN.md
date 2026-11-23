# PockBloom — Implementation Plan (V1)

Each milestone ends with: build, lint and tests run for real; docs updated; a report to the owner in Romanian; then a **stop for approval**. Work happens on a feature branch per milestone (`m1-foundation`, `m2-transactions`, ...), merged into `main` only when its checks pass.

## Status

| Milestone | Status | Date |
| --- | --- | --- |
| M0 Requirements & architecture | **Done, approved** | 2026-11-23 |
| M1 Android foundation | **Approved by owner** (2026-11-23) | 2026-11-23 |
| M2 Transactions & budget | **Approved by owner** (2026-11-23), merged into `main` | 2026-11-23 |
| M3 Calendar & weekly planning | **Approved by owner** (2026-11-23), merged into `main` | 2026-11-23 |
| M4 Vision Board | **Approved by owner** (2026-11-23), merged into `main` | 2026-11-23 |
| M5 Gamification & "Can I afford it?" | **Approved by owner** (2026-11-23), merged into `main` | 2026-11-23 |
| M6 Onboarding, settings, stabilization | **Approved by owner** (2026-11-23), merged into `main`, tagged `v1.0.0` | 2026-11-23 |

Dependencies: M1 → M2 → (M3, M4) → M5 → M6. M3 and M4 both need M2. M5 needs M4 (goal rewards, affordability uses goals).

---

## M0 — Requirements and architecture ✅ (approved 2026-11-23)

Deliverables: [FINANCIAL_RULES.md](FINANCIAL_RULES.md), [DATA_MODEL.md](DATA_MODEL.md), [ARCHITECTURE.md](ARCHITECTURE.md), [DECISIONS.md](DECISIONS.md), this plan, [TEST_PLAN.md](TEST_PLAN.md), [TEST_REPORT.md](TEST_REPORT.md), [CHANGELOG.md](CHANGELOG.md).
Acceptance: the owner approves the docs or answers the open questions Q1–Q10.

## M1 — Android foundation ✅ (approved 2026-11-23)

**Result (2026-11-23):** all acceptance criteria met locally: build, 38 unit tests, lint, permission check, 9 emulator tests, APK launched on the emulator. CI workflows are written but have not run on GitHub yet (branch not pushed). The launcher icon was revised to v2 at the owner's request (clearer coin, zipper instead of the stitching) and was approved by the owner. Details: TEST_REPORT.md.

**Prerequisites (owner's machine):** Android Studio installed and opened once (it brings the Android SDK and a JDK). For the agent to build from the terminal, `ANDROID_HOME` and a JDK must be available.

Tasks:
1. Gradle project with Kotlin DSL, version catalog, wrapper; versions from D3 verified by a real build.
2. `app` module, package `com.pockbloom.app`, minSdk 26 / compile 37 / target 36.
3. Design system: colors, typography with bundled Poppins and Nunito Sans (+ OFL license), shapes, base components (PockCard, primary/secondary buttons, progress bar, amount text, empty-state, error-state, loading).
4. Adaptive app icon (vector redraw of the symbol from `design/PockBloom_Logo.png`, for owner approval) and in-app logo (D1).
5. Navigation 3 shell: bottom bar (Home, Calendar, Goals, Rewards, Profile), quick-add button, placeholder screens that clearly say "coming in Mx".
6. Room database v1 with all V1 entities from DATA_MODEL, schema export, seed categories; DataStore preferences.
7. `domain/money`: `Money`, parser, formatter, validation (R1), with full unit tests (this is foundation code for every later milestone).
8. `AppContainer`, `Clock` abstraction.
9. GitHub Actions: `ci.yml` (assembleDebug, testDebugUnitTest, lintDebug, manifest check for no INTERNET permission, upload debug APK + reports); `android-tests.yml` (emulator, instrumented tests, manual trigger + PRs).
10. `AGENTS.md`, README build/run instructions, `design/` folder, update CLAUDE.md commands.

Acceptance criteria:
- `./gradlew assembleDebug testDebugUnitTest lintDebug` passes locally, with the real output recorded in TEST_REPORT.
- The debug APK installs and launches on an emulator; the bottom bar navigates between the 5 tabs.
- The DAO smoke test and the seed-categories test pass on an emulator.
- CI workflow file is valid; it runs green once pushed to GitHub (reported as NOT RUN if there is no remote).

## M2 — Transactions and budget ✅ (approved 2026-11-23)

Tasks: Category CRUD + archive rule (R5); add/edit/delete/details transactions (R4) with quick-add sheet; transaction list with filters (type, category, date range); monthly budget storage + carry-forward (R6.2); `BudgetCalculator` (R6); Dashboard with real data, empty state, over-budget state, positive feedback copy; minimal temporary budget setup (until onboarding in M6).

Acceptance: add an expense → dashboard totals change and equal FINANCIAL_RULES calculations; edit/delete update everything; category deletion follows R5.6; data survives app restart; all R1/R4/R5/R6 unit tests pass; DAO tests and the "add expense → dashboard" UI test pass on an emulator.

**Result (2026-11-23):** all acceptance criteria met locally: build, lint, permission check, 109 unit tests, 27 emulator tests (U3, U4, U5, U9, U12 included), manual screenshots. Not yet run: GitHub CI for this branch, real phone. Implementation choices in DECISIONS D8; Q11 answered (R6.7 changed, R6.11 added). Details: TEST_REPORT.md.

## M3 — Calendar and weekly planning ✅ (approved 2026-11-23)

Tasks: month grid with navigation; day status (R9) with icon + text + accessibility labels; day details list and daily totals; weekly target set/edit with carry-forward (R8); weekly progress card.

Acceptance: statuses match R9 for prepared data; month/year transitions (Dec→Jan, leap February) tested; weeks spanning months tested; calendar UI test finds a transaction created in M2 flow.

**Result (2026-11-23):** all acceptance criteria met locally: build, lint, permission check, 161 unit tests (52 new for R8/R9, the calendar use case and month navigation), 34 emulator tests (U6 and the weekly target flow included), manual screenshots at normal and 200% font size. Weekly actual savings stay at 0 until goals and allocations arrive in M4; the rule itself is tested with sample ledger data. Not yet run: GitHub CI for this branch, real phone. Implementation choices in DECISIONS D9. Details: TEST_REPORT.md.

## M4 — Vision Board ✅ (approved 2026-11-23)

Tasks: goal CRUD; photo picker + GoalImageStore (copy, downscale, missing-file placeholder); allocate / withdraw / reverse with transactional validation (R7); savings history; progress + "brighter image" effect + completion animation (respects reduced motion); free balance on dashboard; weekly actual savings now fed by allocations.

Acceptance: conservation test `F + Σ saved = T` passes across random sequences of operations; over-allocation and negative-balance attempts rejected; goal deletion returns money; UI test "create goal → allocate → progress shows" passes.

**Result (2026-11-23):** all acceptance criteria met locally: build, lint, permission check, 210 unit tests (incl. conservation over 500 random operations), 50 emulator tests (incl. conservation on the real database, two simultaneous allocations, U7, U8), and a manual run on the emulator with a photo chosen in the system picker and then deleted from the gallery. Not yet run: GitHub CI for this branch, real phone. Implementation choices in DECISIONS D10. Details: TEST_REPORT.md.

## M5 — Gamification and "Can I afford it?" ✅ (approved 2026-11-23)

Tasks: activity_days recording from qualifying actions + Daily check-in (R10.1–10.5); streak calculator; reward ledger with unique keys; badges; Rewards screen with coins, streak, badges, kind broken-streak message; AffordabilityCalculator (R12) + screen with "Not now" / "Record this expense".

Acceptance: repeated actions in one day give one activity day and one daily reward; duplicate reward insert is a no-op (DB test); backdated transaction doesn't create past activity; all four affordability outcomes unit-tested; checking affordability creates no transaction (UI test).

**Result (2026-11-23):** all acceptance criteria met locally: build, lint, permission check, 263 unit tests (53 new for R10/R12, the gamification hooks and the new ViewModels), 60 emulator tests (incl. duplicate reward key ignored by the database, ten simultaneous same-day actions giving one daily reward, U10 and U11), and a manual run on the emulator at normal and 200% font size. Not yet run: GitHub CI for this branch, real phone. Implementation choices in DECISIONS D11. Details: TEST_REPORT.md.

## M6 — Onboarding, settings, final stabilization ✅ (approved 2026-11-23)

Tasks: onboarding flow (nickname, currency, budget, optional starting balance, optional first goal, local-storage explanation), shown only once; Settings (nickname, currency change per R11, budget, categories, privacy info, JSON export via file picker, delete all data, demo mode); import only if time allows (D5.12); full UI test pass; accessibility pass (TalkBack labels, 200% font scale, small screen, rotation); manual test checklist run on emulator; real-device instructions; USER_GUIDE.md; final APK; tag `v1.0.0`.

Acceptance: all automated suites pass with results recorded; manual checklist executed with results; no known critical defects; documentation matches the app.

**Result (2026-11-23):** build, lint, permission check, 283 unit tests and 73 emulator tests pass (U2 and every flow U1–U12 included), and a manual run on the emulator: fresh install and onboarding, Profile, demo mode on and off, JSON export through Android's file picker, landscape, a small 720×1280 screen. Version set to 1.0.0. One real defect was found and fixed during M6 (a database could lose fresh data after "Delete all data"; DECISIONS D12.2). Import was not built (stretch goal, D5.12). Not yet run: GitHub CI for this branch, a real phone, TalkBack. Approved by the owner on 2026-11-23 and tagged `v1.0.0`. Details: TEST_REPORT.md.

## Risks

| Risk | Impact | Mitigation |
| --- | --- | --- |
| No Android toolchain installed on the owner's Mac yet (no JDK, no Android SDK) | M1 can't be built or verified locally | Owner installs Android Studio before M1; the agent can also install command-line SDK tools with the owner's approval |
| Kotlin 2.4 + KSP compatibility unconfirmed | Room won't compile | Verify first thing in M1; fall back to Kotlin 2.3.x |
| AGP 9 is a newer major version (built-in Kotlin, new DSL) | Older tutorials/examples won't match | Follow official docs only; record surprises in DECISIONS |
| Emulator tests are slow/flaky in CI | Red builds unrelated to code | Separate workflow, retries, results reported separately from unit tests |
| Logo only available as raster poster | Blurry icon | Q5; simplified vector recreation for approval |
| Financial rule misunderstandings | Wrong totals, loss of trust | Rules written first, worked examples as tests, owner approval |
| Data loss through future schema changes | Unacceptable per Definition of Done | Exported schemas, migration tests, no destructive fallback |
| Scope creep from the mockup (shop, avatar, social, widgets) | Delays | Explicitly excluded (DECISIONS C2) |
