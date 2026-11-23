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
