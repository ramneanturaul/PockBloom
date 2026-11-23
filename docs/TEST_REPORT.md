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

