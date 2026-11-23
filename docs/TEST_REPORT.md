# PockBloom — Test Report

Only real executions are recorded here. Statuses: PASS / FAIL / BLOCKED / NOT RUN.

## M0 — 2026-11-23

**Environment:** macOS (Darwin 27.2), no JDK and no Android SDK installed.

| Test | Expected | Actual | Status | Notes |
| --- | --- | --- | --- | --- |
| All automated tests | — | — | NOT RUN | M0 produces documentation only; no application code or tests exist yet |

**Known limitations:** the Android toolchain is missing on this machine, so no build is possible until it is installed (see IMPLEMENTATION_PLAN, M1 prerequisites).

## M1 — 2026-11-23

**Environment:** macOS (Darwin 27.2, arm64). Android Studio 2026.2 with bundled JDK 25.0.4. Gradle 9.9.2, AGP 9.5.2, Kotlin 2.4.21. Emulator: `Medium_Phone_API_37.0` (Android 17, API 37, Google Play image), headless. Branch `m1-foundation`.
**Final run:** clean build, then `./gradlew assembleDebug testDebugUnitTest lintDebug connectedDebugAndroidTest` and `./scripts/check-permissions.sh`, at 16:01 EET.

### Build, lint and static checks

| Test | Expected | Actual | Status |
| --- | --- | --- | --- |
| `assembleDebug` | Debug APK is produced | `app-debug.apk` produced (≈22 MB) | PASS |
| `lintDebug` | No errors | 0 errors, 1 warning: `OldTargetApi` (targetSdk 36 is intentional, DECISIONS D4) | PASS |
| `check-permissions.sh` | APK requests no Android permissions | Only `com.pockbloom.app.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` (app-private, added by AndroidX, grants nothing) | PASS |

### JVM unit tests (`testDebugUnitTest`): 38 run, 38 passed, 0 failed

| Suite | Tests | Covers | Status |
| --- | --- | --- | --- |
| `MoneyParserTest` | 24 | R1.4–R1.6: valid formats, empty, zero, negative, >2 decimals, above maximum, overflow-sized input, letters, grouping, scientific notation | PASS |
| `MoneyTest` | 5 | Exact arithmetic, overflow throws, summing 100,000 maximum amounts | PASS |
| `MoneyFormatterTest` | 5 | R1.7: two decimals, currency code, locale separators (en-US, ro-RO), negative | PASS |
| `DefaultCategoriesTest` | 4 | R5.2–R5.4, R5.7: default categories, order, unique keys, protected keys | PASS |

### Instrumented tests on emulator (`connectedDebugAndroidTest`): 9 run, 9 passed, 0 failed

| Test | Expected | Status |
| --- | --- | --- |
| `PockBloomDatabaseTest.seedingInsertsDefaultsExactlyOnce` | 12 categories after two seeding attempts | PASS |
| `PockBloomDatabaseTest.activeExpenseCategoriesAreReturnedInOrder` | Six expense categories in documented order | PASS |
| `PockBloomDatabaseTest.transactionIsPersistedWithExactAmountAndDate` | Amount 1250 minor units and local date read back exactly | PASS |
| `PockBloomDatabaseTest.transactionWithUnknownCategoryIsRejectedByForeignKey` | Foreign key blocks the insert | PASS |
| `DatabaseRestartTest.dataSurvivesReopen` | Data still present after closing and reopening the database file | PASS |
| `NavigationTest.appOpensOnHome` (U1) | Home shown, Home tab selected | PASS |
| `NavigationTest.bottomBarReachesEveryTab` (U1) | Each of the 5 tabs opens its screen | PASS |
| `NavigationTest.backFromTabReturnsHome` | Back from a tab returns to Home | PASS |
| `NavigationTest.quickAddOpensAndCloses` | `+` opens the add screen, back closes it | PASS |

**Failures found and fixed during M1 (before the final run):**
1. The first build failed: Compose 1.13 requires `compileSdk` 37.1, and the project used 37.0. Fixed by switching to 37.1 (DECISIONS D4).
2. Two navigation tests failed when using Espresso `pressBack()`, because the headless emulator didn't give the app window focus (`RootViewWithoutFocusException`). Fixed by sending back through the activity's back dispatcher.
3. `backFromTabReturnsHome` then failed: the back press was sent before the tab change finished, because the v2 Compose test rule queues work. Fixed by waiting for the UI to become idle first.

### Manual checks on emulator (performed by the agent, via screenshots)

| Check | Result | Status |
| --- | --- | --- |
| App installs and launches | Opens on Home with logo, tagline, placeholder card, `+` button and 5-tab bottom bar in brand colors and fonts | PASS |
| Tab navigation | Goals tab shows the "Vision Board" placeholder; selected tab highlighted with icon + label | PASS |
| Launcher icon (first version) | Vector pocket icon visible on the home screen | PASS; owner asked for a clearer coin and a zipper |
| Logo background | First version showed a light rectangle around the logo; background made transparent and rechecked | PASS |

### Logo v2 re-check — 2026-11-23, 17:15 EET

After the icon and in-app logo were redrawn (resources only, no code change), the full check set was run again on the same emulator. A first redesign (wallet shape) was replaced by this version at the owner's request; the results below are for the final version.

| Test | Result | Status |
| --- | --- | --- |
| `assembleDebug`, `lintDebug` | APK produced; 0 errors, same single `OldTargetApi` warning | PASS |
| `testDebugUnitTest` | 38 run, 38 passed | PASS |
| `connectedDebugAndroidTest` | 9 run, 9 passed | PASS |
| `check-permissions.sh` | No Android permissions | PASS |
| Launcher icon v2 (screenshot) | Original pocket with a zipper and pull tab, star-stamped coin, sprout and sparks, readable at home-screen size | PASS, design approved by the owner |
| In-app logo v2 on Home (screenshot) | Original logo with the new coin and zipper, transparent background, no visible rectangle | PASS |
| Themed (monochrome) icon | Rendered off-device as a preview only; not checked with Android's themed-icons setting on the emulator | NOT RUN on device |

### Not run

| Test | Status | Reason |
| --- | --- | --- |
| GitHub Actions `CI` and `Android tests` workflows | NOT RUN | The branch hasn't been pushed to GitHub yet; pushing needs the owner's OK |
| Real phone | NOT RUN | No device connected; instructions are in README |
| Large font, rotation, small screen | NOT RUN | No real feature screens yet; planned from M2 (TEST_PLAN §5) |

**Known limitations:** the emulator's own System UI showed an "isn't responding" dialog once while running headless. This is an emulator performance issue, not a PockBloom error.

## M2 — 2026-11-23

**Environment:** same as M1 (macOS arm64, Android Studio JDK 25.0.4, Gradle 9.9.2, AGP 9.5.2, Kotlin 2.4.21). Emulator `Medium_Phone_API_37.0` (Android 17), headless. Branch `m2-transactions`.
**Final run:** `./gradlew clean assembleDebug testDebugUnitTest lintDebug connectedDebugAndroidTest` and `./scripts/check-permissions.sh`, 17:47–17:50 EET. The instrumented suite was also run twice before the final run (27/27 both times) to check for flaky tests.

### Build, lint and static checks

| Test | Result | Status |
| --- | --- | --- |
| `assembleDebug` | `app-debug.apk` produced (≈22 MB) | PASS |
| `lintDebug` | 0 errors; 1 warning `OldTargetApi` (intentional, D4) | PASS |
| `check-permissions.sh` | No Android permissions | PASS |
| Room schema | Unchanged (version 1); no migration needed | PASS |

### JVM unit tests: 106 run, 106 passed, 0 failed

| Suite | Tests | Covers | Status |
| --- | --- | --- | --- |
| `BudgetCalculatorTest` | 20 | R6.1–R6.10 incl. the FINANCIAL_RULES worked example; no budget; carry-forward across months and years; over budget; S limited by R or by F; starting balance; other currencies; daily guide on the last day, February 28/29; rounding down (R1.8) | PASS |
| `TransactionValidatorTest` | 9 | R4.1–R4.3: backdating to 2000-01-01, future and pre-2000 dates, category required, description 120/121, amount errors | PASS |
| `CategoryValidatorTest` | 11 | R5.1 duplicates (case-insensitive, per type, archived ignored), lengths, emoji; R5.4 picker; R5.6 delete vs archive; R5.7 protected | PASS |
| `SaveTransactionUseCaseTest` | 10 | Add/edit, active currency, last category (R4.4), archived and hidden categories, edit keeps id/currency/creation time, not found | PASS |
| `BudgetAndCategoryUseCasesTest` | 7 | R6.2 budget written for the current month only; category create/rename/duplicate; R5.6 removal keeps transactions | PASS |
| `ObserveDashboardUseCaseTest` | 2 | Dashboard totals update after add, edit, move to another month and delete; recent list order | PASS |
| `AddEditTransactionViewModelTest` | 6 | Form defaults, type switch, errors after save, save, edit loading (incl. archived category), not found | PASS |
| `TransactionFilterTest` | 3 | Type/category/period filters across a year boundary; amount back to input text | PASS |
| M1 suites (`MoneyParserTest`, `MoneyTest`, `MoneyFormatterTest`, `DefaultCategoriesTest`) | 38 | unchanged | PASS |

### Instrumented tests on emulator: 27 run, 27 passed, 0 failed

| Suite | Tests | Covers | Status |
| --- | --- | --- | --- |
| `RepositoriesTest` (in-memory Room) | 8 | Update/delete affect only the target row; newest-first order; used category archived with its transactions kept; unused deleted; protected refused; budget upsert one row per month; goal ledger net total per currency | PASS |
| `TransactionFlowTest` (real app) | 7 | U3 add expense via quick-add; U4 dashboard totals (expenses, remaining, negative balance hint; income → available to spend); U5 empty/zero/too-large amounts and missing category; U9 edit then delete with confirmation; U12 rotation keeps form data; budget from the empty state; list filter by type with totals | PASS |
| `CategoriesFlowTest` (real app) | 3 | Add category, duplicate rejected; removing a used category archives it; protected category has no remove button | PASS |
| M1 suites (`PockBloomDatabaseTest`, `DatabaseRestartTest`, `NavigationTest`) | 9 | unchanged | PASS |

**Failures found and fixed during M2:**
1. All 6 ViewModel tests failed at first because the test subscribed on a different coroutine dispatcher than the ViewModel (a test setup problem). Fixed by using one shared test dispatcher.
2. `budgetCanBeSetFromTheEmptyState` failed once: the test tapped before Home had loaded data from the database. Fixed by making the UI tests wait for data explicitly.
3. The first final run didn't reach the emulator tests because the emulator hadn't started yet; it was restarted and the full run repeated (results above).

### Manual checks on emulator (performed by the agent, via screenshots)

| Check | Result | Status |
| --- | --- | --- |
| Empty Home | "Set your monthly budget" card, zero totals, "No transactions yet" | PASS |
| Set budget 500, add 12.50 Food | Remaining 487.50, bar 2%, expenses 12.50, tracked −12.50 with hint, row "−12.50 RON" | PASS |
| Add form | Expense/Income switch, large amount, emoji chips with selection, date "Today", description counter | PASS |
| Details, Profile, Categories, All transactions | Render with brand styling; protected "Other" has no bin icon | PASS |
| Font size 200% | Home stays readable, text wraps, no clipping | PASS |
| App restart keeps data (MT-24) | After force-stopping and reopening, the transaction and totals were still shown | PASS |

### Not run

| Test | Status | Reason |
| --- | --- | --- |
| GitHub Actions for `m2-transactions` | NOT RUN | Branch not pushed yet (needs owner's OK) |
| Real phone, TalkBack | NOT RUN | No device connected; TalkBack is planned for M6 (MT-23) |
| Date picker interaction in a UI test | NOT RUN | The picker limits are covered by validator unit tests; picking a date was not automated |

### M2 addendum: owner decision Q11 — 2026-11-23, 18:19 EET

R6.7 changed (daily guide from available-to-spend) and R6.11 added (explain a 0.00 caused by no logged income, with an "Add income" button). Re-run after the change:

| Test | Result | Status |
| --- | --- | --- |
| `testDebugUnitTest` | 109 run, 109 passed (new: daily guide follows S, Q11 example; R6.11 conditions; form opens as income) | PASS |
| `lintDebug` | 0 errors, 1 intentional `OldTargetApi` warning | PASS |
| `assembleDebug`, `check-permissions.sh` | APK produced; no permissions | PASS |
| `connectedDebugAndroidTest` | 27 run, 27 passed (`u3` now also checks the hint and that "Add income" opens the form as Income; `u4` checks the hint disappears once income is logged) | PASS |
| Manual (screenshots) | Budget 500, Food 12.50: 0.00 RON with the hint and **Add income**; button opens the form on Income; after 300 income: 287.50 RON available and "About 35.93 RON per day" | PASS |


## M3 — 2026-11-23

**Environment:** same as M2 (macOS arm64, Android Studio JDK 25.0.4, Gradle 9.9.2, AGP 9.5.2, Kotlin 2.4.21). Emulator `Medium_Phone_API_37.0` (Android 17), headless. Branch `m3-calendar` (M2 was merged into `main` before starting).
**Final run:** `./gradlew clean assembleDebug testDebugUnitTest lintDebug connectedDebugAndroidTest` and `./scripts/check-permissions.sh`, finished 18:44 EET.

### Build, lint and static checks

| Test | Result | Status |
| --- | --- | --- |
| `assembleDebug` | `app-debug.apk` produced (≈22 MB) | PASS |
| `lintDebug` | 0 errors; 1 warning `OldTargetApi` (intentional, D4) | PASS |
| `check-permissions.sh` | No Android permissions | PASS |
| Room schema | Unchanged (version 1); no migration needed | PASS |

### JVM unit tests: 161 run, 161 passed, 0 failed

| Suite | Tests | Covers | Status |
| --- | --- | --- | --- |
| `CalendarCalculatorTest` | 21 | R9: every status; exactly 85% and exactly 100% and one bani above; non-whole prorated budget; cumulative pace; income-only day; no budget; carried-forward budget; Saved overrides pace and no budget; withdrawals cancelling allocations; daily totals per currency; February 28 and 29; Dec and Jan separate; Monday-first grid for Nov 2026, Feb 2027, Feb 2028 | PASS |
| `WeeklySavingsCalculatorTest` | 16 | R3.4 weeks Mon–Sun, across months, Dec→Jan and a leap day; R8.1 carry-forward, past weeks unchanged, 0 = no target, other currency; R8.2 week boundaries; R8.3 floor and cap; R8.4 reached exactly at target; R8.5 negative actual → 0% | PASS |
| `CalendarUseCasesTest` | 8 | Selected day lists only its transactions; calendar recalculates after add/edit/delete; R8.6 week of the selected day (incl. a week starting in the previous month); R8.1 target written for this Monday, past weeks kept, remove stores 0; invalid amounts rejected | PASS |
| `CalendarViewModelTest` | 7 | Opens on today; Jan → Dec of the previous year and back; leap February; limit at January 2000 and at the current month; day selection; "Today"; month and day survive recreation | PASS |
| M1/M2 suites | 109 | unchanged | PASS |

### Instrumented tests on emulator: 34 run, 34 passed, 0 failed

| Suite | Tests | Covers | Status |
| --- | --- | --- | --- |
| `CalendarFlowTest` (real app) | 4 | **U6**: expense added with quick-add is found on today in the Calendar, with "Expenses: 12.50 RON", "On track" label, and its row opens the details; a backdated expense is found in the previous month with the "Activity" label (no budget) and **›** disabled on the current month; empty-day state; weekly target: 0 rejected, 70 saved and shown as "0.00 RON of 70.00 RON", then removed | PASS |
| `CalendarRepositoriesTest` (in-memory Room) | 3 | Weekly target one row per week, replaced in place, carry-forward on stored rows; 0 stored and read as no target; goal ledger rows read with their local date and kind | PASS |
| M1/M2 suites | 27 | unchanged | PASS |

### Manual checks on emulator (performed by the agent, via screenshots)

Sample data (budget 500 RON, expenses on the 2nd, 5th, 10th and today, income on the 18th, two allocations written directly into the database for the 14th and today, weekly target 70) was loaded with a temporary script that was deleted afterwards.

| Check | Result | Status |
| --- | --- | --- |
| Month grid | November 2026, Monday first, 1 Nov under Sunday; › greyed out | PASS |
| Day statuses | 2 Nov ✓ on track, 5 Nov ! near limit, 10 Nov ↑ over plan, 14 Nov and today 🌱 saved, 18 Nov ✓; empty and future days unmarked | PASS |
| Weekly card | "Mon 23 Nov – Sun 29 Nov", 28%, "20.00 RON of 70.00 RON", "50.00 RON to go this week", Edit target | PASS |
| Day details and legend | Full date, "🌱 Saved", income/expenses, "Set aside for goals: 20.00 RON", Food row; legend explains all five markers in words | PASS |
| Font size 200% | First attempt: "Wed" wrapped onto two lines, "23" overflowed its circle and the 🌱 was clipped. Fixed (one-letter weekday names, circles grow with the text, fixed-size marker); re-checked: everything fits | PASS (after fix) |

The weekly card first showed "Weekly savings target" twice (card title and bar label); the bar label was changed to "Set aside this week".

### Not run

| Test | Status | Reason |
| --- | --- | --- |
| GitHub Actions for `m3-calendar` | NOT RUN | Branch not pushed yet (needs owner's OK) |
| Real phone, TalkBack | NOT RUN | No device connected; TalkBack is planned for M6 (MT-23). Day labels are checked by UI tests through their content descriptions |
| Saving into goals from the app | NOT RUN | Arrives in M4; the weekly progress and "Saved" status were checked only with sample ledger data |

## M4 — 2026-11-23

**Environment:** same as M3 (macOS arm64, Android Studio JDK 25.0.4, Gradle 9.9.2, AGP 9.5.2, Kotlin 2.4.21). Emulator `Medium_Phone_API_37.0` (Android 17), headless. Branch `m4-goals` (M3 was merged into `main` and pushed before starting).
**Final run:** `./gradlew clean assembleDebug testDebugUnitTest lintDebug connectedDebugAndroidTest` and `./scripts/check-permissions.sh`, finished 19:33 EET. Before that, the instrumented suite ran twice in a row with 50/50 both times.

### Build, lint and static checks

| Test | Result | Status |
| --- | --- | --- |
| `assembleDebug` | `app-debug.apk` produced (≈23 MB) | PASS |
| `lintDebug` | 0 errors; 1 warning `OldTargetApi` (intentional, D4) | PASS |
| `check-permissions.sh` | No Android permissions (the photo picker needs none) | PASS |
| Room schema | Unchanged (version 1); no migration needed | PASS |

### JVM unit tests: 210 run, 210 passed, 0 failed

| Suite | Tests | Covers | Status |
| --- | --- | --- | --- |
| `GoalLedgerRulesTest` | 19 | R7.3 worked example (F 250, saved 100 of 200); exactly F and exactly the remaining target accepted, one bani more refused; F = 0 and F < 0; other goals reduce F; completed goal; R11.6 other currency; note trimming; R7.4 limits and withdrawal with negative F; R7.5 linked reversal, only once, not for withdrawals, not beyond saved; R7.8 first completion only; R7.9 | PASS |
| `GoalCalculatorTest` | 5 | R7.2 saved per goal; R7.7 floor and cap ("720 of 1,200 · 60%"); R7.8 completed / active again; board order; history order and undo availability | PASS |
| `GoalValidatorTest` | 5 | R7.1 title 1–40, amount rules, date today or later, an existing past date kept when editing | PASS |
| `GoalUseCasesTest` | 14 | Create/edit (currency, order, photo replaced → old file deleted); R7.9; allocation changes F and saved but never T, income, expenses or remaining budget (R7.6); refusals store nothing; take out; undo keeps the original row; completion recorded once; R7.10 delete returns money and removes history and photo; R11.6 read-only; weekly target and 🌱 day fed by allocations; dashboard highlighted goal; **R7.6 conservation: F + Σ saved = T and saved ≥ 0 after each of 500 random operations** (fixed seed) | PASS |
| `GoalViewModelsTest` | 6 | Celebration once on completion, not when opening an already completed goal; undo/delete from details; unsaved photo copies deleted when the editor closes, saved one kept, unreadable photo message; money screen refusal and single write after success | PASS |
| M1–M3 suites | 161 | unchanged (dashboard test now also wires goals) | PASS |

### Instrumented tests on emulator: 50 run, 50 passed, 0 failed

| Suite | Tests | Covers | Status |
| --- | --- | --- | --- |
| `GoalRepositoryTest` (in-memory Room) | 7 | Goal stored and edited; allocation checked and inserted in one transaction; **two simultaneous allocations of 60 with F = 100: exactly one succeeds**, F never below 0; first completion recorded once; reversal linked and the unique index refuses a second one; CASCADE deletes the history; **conservation on the real database over 150 random operations** | PASS |
| `GoalImageStoreTest` | 4 | 3000×2000 photo stored as 1080×720 JPEG; still loads after the original file is deleted (MT-11); small photos not enlarged; deleted/missing file → placeholder; unreadable files refused; stored paths can't point outside the image folder | PASS |
| `GoalFlowTest` (real app) | 5 | **U7** create a goal from the empty board, name required; **U8** add to goal: refusal above what the goal needs, success message, progress "100.00 of 200.00, 50%", board and Home totals; completion celebration, button disabled, undo makes it active again; delete returns 120.00 to the free balance; take out limited to the saved amount | PASS |
| M1–M3 suites | 34 | see below | PASS |

**Failures found and fixed during M4:**
1. The conservation test at first reported only 15 accepted operations: goals were created and deleted equally often, so there was often no goal to use. Money was conserved at every step; the test was changed to create goals more often than it deletes them (now well over 50 accepted writes).
2. The first emulator run failed 10 new tests because they looked up categories "without a system key", but the default categories have keys. Fixed by looking them up by name.
3. Goal UI tests didn't find the error text because it sits inside the amount field; they now search the unmerged UI tree.
4. M2 `transactionListFiltersByType` failed: the new goals card pushes **See all** down so that, scrolled into view, it sits under the round **+** button and the test tap hit **+**. A user can scroll further, so the test now presses the button through its accessibility action.
5. M3 `u6` failed once because it checked for Home right after tapping save; it now waits for Home to appear.

### Manual checks on emulator (performed by the agent, via screenshots)

Sample data (budget 500, income 1,000, a 12.50 expense, three goals with money set aside, weekly target 70) was loaded with a temporary script that was deleted afterwards.

| Check | Result | Status |
| --- | --- | --- |
| Home | Available 117.50 = free balance (987.50 tracked − 870.00 set aside); "About 14.68 RON per day"; "Your goals" card with total and Trip to Paris 60% | PASS |
| Vision Board | Tiles with placeholders, "720.00 RON of 1,200.00 RON", 60%, "Completed 🌼" with icon | PASS |
| MT-10 photo picker | Android's picker opened with no permission request ("PockBloom will only have access to the photos you select"); after **Done** the photo was copied (97 KB JPEG in app storage) and previewed; saved on the goal | PASS |
| MT-11 photo deleted from the gallery | Original deleted and the app restarted: the goal still shows the photo | PASS |
| Add to goal | Empty amount → "Please enter an amount."; 60 → "Your dream just got a little closer! 🌱 · 60.00 RON set aside for New sneakers." | PASS |
| MT-13 completion | Celebration card shown once after **Done** | PASS (after fix: "Yay!" was faint lilac on mint, now Deep Plum) |
| Font size 200% | Vision Board switches to one goal per row; all text readable | PASS |

The top **+** on the Vision Board looked the same as the round "add transaction" **+**; it is now a labelled "+ New goal" button.

### Not run

| Test | Status | Reason |
| --- | --- | --- |
| GitHub Actions for `m4-goals` | NOT RUN | Branch not pushed yet (needs owner's OK) |
| Real phone, TalkBack | NOT RUN | No device connected; TalkBack is planned for M6 (MT-23) |
| "Remove animations" on | NOT RUN | The setting is read (as in M1) but the celebration wasn't checked with it turned on |
| Android 8.0–8.1 photo rotation | NOT RUN | No such emulator; see D10.5 |
| Picking a photo inside an automated UI test | NOT RUN | The system picker is outside the app; covered by the manual MT-10 and by `GoalImageStoreTest` |

**Known issue (not new in M4):** text buttons such as "See all", "Undo" and "Remove photo" use Bloom Lilac on a light background, which is below the recommended contrast for small text. Planned for the M6 accessibility pass.

## M5 — 2026-11-23

**Environment:** same as M4 (macOS arm64, Android Studio JDK 25.0.4, Gradle 9.9.2, AGP 9.5.2, Kotlin 2.4.21). Emulator `Medium_Phone_API_37.0` (Android 17). Branch `m5-gamification` (M4 was merged into `main` and pushed before starting).
**Final run:** `./gradlew clean assembleDebug testDebugUnitTest lintDebug connectedDebugAndroidTest` and `./scripts/check-permissions.sh`, finished 20:01 EET.

### Build, lint and static checks

| Test | Result | Status |
| --- | --- | --- |
| `assembleDebug` | `app-debug.apk` produced | PASS |
| `lintDebug` | 0 errors; 1 warning `OldTargetApi` (intentional, D4). Two `PluralsCandidate` warnings ("+5 coins") found during M5 were fixed with plural strings | PASS |
| `check-permissions.sh` | No Android permissions | PASS |
| Room schema | Unchanged (version 1); no migration needed | PASS |

### JVM unit tests: 263 run, 263 passed, 0 failed

| Suite | Tests | Covers | Status |
| --- | --- | --- | --- |
| `StreakCalculatorTest` | 8 | R10.3 streak ending today; today not yet qualified keeps yesterday's streak; one-day gap breaks it; only the latest run counts; Dec→Jan and leap February; R10.4 longest streak; broken streak keeps the longest | PASS |
| `RewardRulesTest` | 6 | R10.9 keys and coins for every reward; milestones 3/7/30 keyed by the run's start; same streak → same keys on later days; a new run → new keys | PASS |
| `AffordabilityCalculatorTest` | 12 | All four R12 outcomes; boundaries `p = S`, `p = R`, `p = F`, `R − p = B/10` (and one bani past each); already over budget; free balance below zero; no budget (D11.5); R12.1 free balance after and weekly target covered/not covered, no weekly effect without a target or when reached, negative weekly actual | PASS |
| `GamificationUseCasesTest` | 17 | Through the real use cases: repeated actions on one day → one activity day and one daily reward; **U11 logic: check-in twice → streak 1, 5 coins**; backdated transaction counts for today only (R10.5); edit qualifies, delete doesn't; allocate / take out qualify; refused allocation and goal creation don't; first transaction once (edit, delete and new ones don't repeat it); first goal and goal completion once (also via lowered target); weekly target once per week, also when lowering the target; milestones at days 3 and 7 with coins 105 after 7 days; broken streak keeps coins, badges and longest; days without income not penalized; **a failing reward store never breaks saving a transaction, allocation or weekly target**; a failing check-in is reported | PASS |
| `CheckAffordabilityUseCaseTest` | 5 | Worked example (R 350, F 250): comfortable, `p = S`, more than free; tight and over plan with more income; weekly effect from real targets and allocations; invalid prices; **R12.2: transactions, allocations and goals unchanged after checking** | PASS |
| `RewardsAndAffordabilityViewModelsTest` | 5 | Check-in message once, streak updates; failed check-in shows an error and can be retried; result + prefill ("120.50", trimmed name), currency shown before the first check, nothing recorded; changing the price hides the old answer; invalid price; name limited to 40 | PASS |
| M1–M4 suites | 210 | unchanged (one test now passes its ID generator by name) | PASS |

### Instrumented tests on emulator: 60 run, 60 passed, 0 failed

| Suite | Tests | Covers | Status |
| --- | --- | --- | --- |
| `GamificationRepositoryTest` (in-memory Room) | 6 | Same day stored once, first activity type kept; **duplicate reward key is a no-op**, also for a direct insert (unique index); badge stored once with its first date; grants see the day just recorded (3-day streak); **ten simultaneous same-day actions → one activity day, one daily reward**; rewards survive closing and reopening a file database | PASS |
| `RewardsFlowTest` (real app) | 4 | **U11** check-in on Home → "1-day streak", "Checked in today", second check-in changes nothing, Rewards shows 5 coins and only `daily:<today>`; Rewards badges after the first income (First Step earned, Dreamer not yet, 15 coins); **U10** "Can I afford it?" → **Not now** creates no transaction; **Record this expense** opens the form with 25.00 and "Book", still unsaved | PASS |
| M1–M4 suites | 50 | unchanged | PASS |

**Failures found and fixed during M5:**
1. A unit test called the expense helper with today's date while the clock was set two days earlier, which the app correctly refuses as a future date. The helper now uses the date of the clock it runs on.
2. The streak's accessibility text said "1 days"; streak and coin texts now use proper singular/plural strings.

### Manual checks on emulator (performed by the agent, via screenshots)

| Check | Result | Status |
| --- | --- | --- |
| Home, fresh install | "Your streak · No streak yet" with **Daily check-in**; "Can I afford it?" card below | PASS |
| MT-14 check-in | "🌱 1-day streak", "Longest streak: 1 day", "Checked in today ✓", "+5 coins 🪙" | PASS |
| Rewards tab | 1-day streak, "🪙 5 coins" with the no-real-money note, seven badges "Not yet", "Daily activity · +5 coins" | PASS |
| MT-15 with no income | Sneakers, 150 → "More than free balance · Saving 150.00 RON more would get you there.", free balance after −150.00 RON | PASS |
| Record this expense | Add form opens with 150.00 RON and "Sneakers"; nothing saved | PASS |
| Font size 200% | Home streak and afford cards, Rewards screen: all text readable, scrolls | PASS |

The price field at first showed the currency only after the first check; it now shows it from the start.

### Not run

| Test | Status | Reason |
| --- | --- | --- |
| GitHub Actions for `m5-gamification` | NOT RUN | Branch not pushed yet (pushed on approval, as for M1–M4) |
| Real phone, TalkBack | NOT RUN | No device connected; TalkBack is planned for M6 (MT-23). Labels are checked by UI tests through their content descriptions |
| Streaks over several real days, 7/30-day milestones in the app | NOT RUN manually | Covered by unit tests with a fixed clock; the emulator run covered day 1 only |
| MT-15 "fits"/"tight"/"over plan" on the emulator | NOT RUN manually | Covered by unit tests and the worked example; on the emulator only "more than free balance" and "no budget" (UI test) were seen |

## M6 — 2026-11-23

**Environment:** same as M5 (macOS arm64, Android Studio JDK 25.0.4, Gradle 9.9.2, AGP 9.5.2, Kotlin 2.4.21). Emulator `Medium_Phone_API_37.0` (Android 17). Branch `m6-stabilization` (M5 was merged into `main` and pushed before starting). App version 1.0.0.
**Final run:** `./gradlew clean assembleDebug testDebugUnitTest lintDebug connectedDebugAndroidTest` and `./scripts/check-permissions.sh`, finished 20:40 EET; then the emulator suite a second time: 73/73 both times.

### Build, lint and static checks

| Test | Result | Status |
| --- | --- | --- |
| `assembleDebug` | `app-debug.apk` produced (≈23 MB), version 1.0.0 | PASS |
| `lintDebug` | 0 errors; 1 warning `OldTargetApi` (intentional, D4). `PluralsCandidate` and `UseKtx` warnings found during M6 were fixed | PASS |
| `check-permissions.sh` | No Android permissions (export uses Android's file picker) | PASS |
| Room schema | Unchanged (version 1); no migration needed | PASS |

### JVM unit tests: 283 run, 283 passed, 0 failed

| Suite | Tests | Covers | Status |
| --- | --- | --- | --- |
| `SettingsUseCasesTest` | 9 | Onboarding with nothing filled in; full onboarding (nickname trimmed, EUR, budget for this month in EUR, starting balance in the system category dated today, first goal); **R6.4 starting balance in T but not in income this month**; invalid fields reported and **nothing written**; goal validated only when started; **R11.4** change without records; **R11.5** confirmation needed with records; **R11.3/R11.5 no amount changes, totals only in the active currency, switching back restores them**; nickname rules | PASS |
| `SettingsViewModelsTest` | 7 | Onboarding steps, per-step validation, back keeps input, finish; skip goal; nickname too long refused; export done/failed; demo and delete call the data controls, failures shown; currency direct change; confirmation, cancel and confirm | PASS |
| `JsonExportFormatTest` | 4 | Every record encoded and decoded unchanged; amounts as integer minor units; format name and version; **no derived totals**; file name | PASS |
| M1–M5 suites | 263 | unchanged | PASS |

### Instrumented tests on emulator: 73 run, 73 passed, 0 failed (twice)

| Suite | Tests | Covers | Status |
| --- | --- | --- | --- |
| `DataLifecycleTest` (real app container and database files) | 5 | **R13.2** export to a file contains exactly the stored records and settings; **R13.3** demo uses a separate database, sample data conserves money (F + Σ saved = T, F ≥ 0), 4-day streak, turning it off returns the real data unchanged; demo data is fresh every time; **R13.1** delete all empties both databases, preferences and photos, fresh default categories; **regression: data saved right after a reset and demo switches is still there 6 seconds later** | PASS |
| `OnboardingFlowTest` (real app) | 3 | **U2** onboarding with validation, Home "Hi, Ana!", EUR, starting balance in tracked balance not income, recreated activity goes straight to Home; rotation keeps the nickname on step 2; skipping everything finishes | PASS |
| `SettingsFlowTest` (real app) | 5 | Nickname too long refused, saved one shown on Home; currency change with records asks, cancel keeps RON, confirm changes to EUR and the stored RON amount is unchanged; demo on shows banner and sample goals, off brings the real 77.00 back; delete all needs two confirmations then shows onboarding with no data; privacy screen | PASS |
| M1–M5 suites | 60 | unchanged; they now start with onboarding marked as done, and the navigation test waits for Home (the app first opens its database) | PASS |

**Failures found and fixed during M6:**
1. **Real defect:** in the first design the old database was closed a few seconds after "Delete all data" or a demo switch. The emulator tests showed that closing it after the file had been deleted and recreated could make SQLite remove the new file's journal, so data saved right after a reset disappeared. Fixed by keeping both databases open and emptying them instead of deleting files (DECISIONS D12.2); a regression test covers it.
2. `DataLifecycleTest` didn't start because JUnit test methods must return nothing (`runBlocking<Unit>`).
3. The onboarding "skip" test checked the budget card before Home had finished loading; it now waits for it.
4. `GoalRepositoryTest`'s hand-written settings fake needed the three new settings methods.

### Manual checks on emulator (performed by the agent, via screenshots)

| Check | Result | Status |
| --- | --- | --- |
| MT-02 fresh install | Uninstalled, installed the APK: onboarding welcome with the privacy card; steps 2–4 with "Step x of 4", currency radio buttons, RON suffix; after **Finish**: "Hi, Ana! 👋", available 350.00 RON, about 43.75 RON per day (8 days left), income this month 0.00 | PASS |
| Profile | Nickname, Your money (budget, categories, transactions, currency "RON · Romanian leu"), Your data (privacy, export, demo switch, delete all) | PASS |
| MT-19 demo mode | Banner, available 150.00 RON, budget 600, income 400, expenses 180, 4-day streak; off → Ana's 350.00 RON back | PASS |
| MT-17 export | Android's save screen in Downloads, **Save** → "Your data was saved. ✓"; `pockbloom-export-2026-11-23.json` (12.8 KB) with `"isDemoData": true` (exported while demo was on) | PASS |
| Landscape | Home readable, content scrolls under the bottom bar | PASS |
| MT-22 small screen (720×1280, 320 dpi) | Profile and bottom bar fit; long subtitles wrap | PASS |

### Not run

| Test | Status | Reason |
| --- | --- | --- |
| GitHub Actions for `m6-stabilization` | NOT RUN | Branch not pushed yet (pushed on approval) |
| Real phone | NOT RUN | No device connected; instructions are in README ("Install the debug APK on a phone") |
| MT-23 TalkBack | NOT RUN | TalkBack wasn't turned on; labels are checked by UI tests through content descriptions only |
| MT-18 and MT-16 by hand | NOT RUN manually | Covered by `SettingsFlowTest` and `DataLifecycleTest` on the emulator |
| "Remove animations" with the goal celebration | NOT RUN | Carried over from M4 |
| Import | NOT BUILT | Stretch goal (D5.12) |
