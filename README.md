# PockBloom

**Grow your money. Grow your world.** · *Budget. Save. Grow.*

PockBloom is an Android budgeting and saving app for teens and young adults. It makes managing money visual, quick and motivating: users log what they earn and spend in a few seconds, see their month on a calendar, and save toward goals they actually care about, such as a new phone, a trip or clothes. The app does this without shaming, pressure or social comparison.

![PockBloom brand guidelines: logo, app icon, color palette and brand feel](design/brand_guideline_poster.png)

> **Status: milestone M6 (onboarding, settings and final stabilization, version 1.0.0) built and tested locally, awaiting owner approval.** All V1 features are in: onboarding, income and expenses with categories, a monthly budget and a dashboard calculated from your own records, a monthly calendar, weekly savings targets, goals with photos, streaks, virtual coins and badges, "Can I afford it?", currency choice, privacy information, JSON export, demo mode and "Delete all data". How to use it: [docs/USER_GUIDE.md](docs/USER_GUIDE.md). Planning documents are in [docs/](docs/); progress is tracked in [docs/IMPLEMENTATION_PLAN.md](docs/IMPLEMENTATION_PLAN.md) and real test results in [docs/TEST_REPORT.md](docs/TEST_REPORT.md).

---

## Product principles

- **Simple and fast:** logging a transaction takes only a few seconds.
- **Progress, not perfection:** the app rewards healthy habits, and one bad day doesn't erase what was achieved.
- **Visual motivation:** savings are tied to concrete goals, each illustrated with an image.
- **Privacy by design:** personal spending stays private, and the user controls anything that is shared.
- **Education, not pressure:** the app helps users make better decisions. It never pushes them to spend or to use the app compulsively.

> **Important:** budgets, savings and goal allocations in PockBloom are *planning records*. They are not verified bank balances. The app never moves, holds or blocks real money.

## Features

### MVP / V1

| Area | What it does |
| --- | --- |
| **Onboarding** | A short, simple first-run setup. |
| **Dashboard** | Estimated available balance, monthly income and expenses, progress against the budget, progress toward the main goal, and a quick `+` button. |
| **Quick add** | An always-visible `+` button with minimal fields: amount, type (income or expense) and category. The date is filled in automatically, the description is optional, and the last category used can be remembered. |
| **Emoji categories** | Expense categories such as subscriptions 🎵, beauty 💅, food 🍔, going out 🥂 and impulse buys 🛍️. Income categories such as allowance, pocket money, gifts and part-time job. Users can rename categories and add their own. |
| **Monthly calendar** | Each day is marked as on track, near the limit or over budget, using an icon or text as well as color. Tapping a day shows its transactions. |
| **Weekly savings target** | A weekly goal the user sets, shown with progress and adjustable when income changes. |
| **"Can I afford it?"** | The user enters a price and the app shows how the purchase would affect the budget and savings goals. The message is a neutral, constructive guide, not a verdict. |
| **Vision Board** | A collage of goals, each with a title, photo, target amount, allocated amount and % progress. The user allocates amounts to goals by hand. The image gets brighter as the goal gets closer, and reaching it triggers a celebration. Progress is always shown in text too. |
| **Flexible streaks & badges** | Streaks reward habits such as checking the budget or logging transactions, never mandatory daily deposits. Days with no income are not penalized, a broken streak gets a friendly message, and history and records are kept. |
| **Privacy settings** | Private by default, with granular control. |

### V2

- **Avatar and cosmetic shop:** an avatar that reflects progress without shaming. It uses virtual coins that are clearly separate from real money and can only buy cosmetic items. An optional "Streak Freeze" costs earned virtual coins only.
- **Group piggy bank:** a shared goal (a gift, a trip, a party) that friends join by link or code. The group **tracks declared contributions only**: no transfers, custody, wallets or bank links. Members see only the group total and contributions. The settings for minors are conservative, with invite control, reporting and leave options.
- **Android widgets:** the daily budget, the streak status and the main goal, with an option to hide amounts on the home screen.
- **Optional challenges.**

### Later, only after validation

Advanced analytics, short financial-literacy lessons, and a possible iOS version.

### Out of scope

Bank integration, real payments between users, behavioral advertising, and aggressive monetization.

## Prototype: 6 screens

1. **Dashboard:** greeting, available budget, spending, savings, `+` button and main goal progress.
2. **Calendar:** day markers, the transaction list for a chosen day, and the weekly savings target.
3. **Add Expense:** a large amount field, emoji category picker, default date, an income toggle and a clear Save button.
4. **Vision Board:** image cards with target, progress and an "Add to goal" action.
5. **Streaks & Rewards:** habit progress, badges, positive messages and guilt-free restarts.
6. **Profile / Settings:** categories, notifications, currency, privacy and data export.

**Navigation:** a bottom bar with Home · Calendar · Goals · Rewards · Profile, plus a `+` button for quick add.

## Brand

**Personality:** Friendly · Playful · Empowering · Positive.

**Logo:** a stylized pocket with a plant sprouting from it, next to a coin. The full lockup is for onboarding and promotional material, and the symbol alone is the app icon (adapted to Android Adaptive Icons).

| Color | HEX | Role |
| --- | --- | --- |
| Deep Plum | `#33204F` | Text, logo, primary elements |
| Bloom Lilac | `#A98BFA` | Accent, progress, buttons |
| Fresh Mint | `#65D9AF` | Savings and achievements |
| Warm Cream | `#FAF7F2` | Backgrounds |
| Coral | `#FF8F87` | Highlights and gentle warnings |

**Typography:** Poppins Bold for headings and branding, and Nunito Sans for UI text.

**UI style:** rounded cards, generous spacing, simple icons, emoji used sparingly, subtle animations and goals illustrated with images. Screens stay uncluttered.

### Voice & microcopy

The voice is friendly, optimistic, clear, encouraging and non-judgmental.

| Situation | ✗ Avoid | ✓ Use |
| --- | --- | --- |
| Over budget | "You failed! You spent too much." | "You're a little over budget. Let's make a plan!" |
| Money added to a goal | "Transaction processed." | "Your dream just got a little closer! 🌱" |
| Streak broken | "You lost all your achievements." | "A fresh start is always possible. Your progress still counts." |
| Purchase evaluated | "You can't afford this." | "Here's how this purchase could affect your goals." |
| Goal reached | "Completed." | "You did it! Your goal is blooming! 🌼" |

The app never uses shaming, public wealth comparisons, aggressive countdowns, nagging notifications or get-rich promises, and every notification can be turned off easily.

## Privacy, safety & accessibility

- Only the minimum personal data is collected, with clear explanations of how it is stored and deleted.
- Transactions are private by default, and nobody else ever sees personal balances or transactions.
- Accounts for minors get special handling according to age and the applicable law, and the app gets a legal review before distribution.
- V1 uses manual entry only, with no connected bank data.
- Data export and account deletion are part of the architecture from day one.
- Accessibility: adequate contrast, scalable text, screen reader labels, and statuses never shown by color alone.

## Tech stack

| Area | Choice |
| --- | --- |
| Language and UI | Kotlin, Jetpack Compose, Material 3 (with the PockBloom brand theme) |
| Architecture | Single `app` module with presentation, domain and data layers; ViewModel with Coroutines and StateFlow; repository pattern |
| Local storage | Room for financial data, DataStore for preferences. Everything stays on the device, with no account or cloud sync in V1. |
| Navigation | Jetpack Navigation |
| Build | Gradle with Kotlin DSL and a version catalog |
| Testing | JUnit unit tests, Room database tests, Compose UI tests |
| CI | GitHub Actions: build, unit tests, lint and a debug APK artifact |

Engineering rules:
- Money is stored as integer minor units (bani or cents), never floating point.
- V1 uses a single currency: RON by default, configurable in Settings.
- The financial logic (transactions, goals, allocations) is kept separate from gamification.
- A managed backend such as Firebase is only an option for future sync and group features.

## Validation plan

The prototype will be tested with **10–15 teens**, with proper consent and protection for minors, before all features are built. The test asks:

- Can they add an expense in a few seconds without help?
- Do they understand the difference between real money and progress recorded in the app?
- Do they come back on their own to check their budget?
- Does the Vision Board help them connect saving to a real goal?
- Do the messages and streaks motivate them without causing stress?

**Metrics:**
- onboarding completion
- time to add a transaction
- % of users who set a goal
- weekly return rate
- reports of confusion
- feedback on pressure from gamification

## Roadmap

- [ ] Validate the PockBloom identity with potential users
- [ ] Test the six-screen visual prototype
- [ ] Write full user flows and MVP acceptance criteria
- [x] Choose the tech stack: native Android with Kotlin and Jetpack Compose, local-only storage
- [x] **M0:** requirements, architecture, data model, financial rules, implementation and test plans
- [x] **M1:** Android foundation: project setup, theme, navigation, Room and DataStore, CI, first debug APK
- [x] **M2:** transactions, categories, budget calculations and dashboard
- [x] **M3:** monthly calendar and weekly savings targets
- [x] **M4:** Vision Board: goals, images and savings allocations
- [x] **M5:** streaks, badges, virtual rewards and "Can I afford it?"
- [ ] **M6:** onboarding and settings polish, accessibility and privacy checks, final debug APK *(built and tested locally, awaiting approval)*
- [ ] Usability tests with teens and legal checks before publishing

## Build and run

### Requirements

- **Android Studio** (2026.2 or newer). It includes the Java runtime (JDK) and downloads the Android SDK.
- An Android emulator (created in Android Studio's Device Manager) or an Android phone with Android 8.0 or newer.
- No accounts, API keys or paid services are needed.

### Open the project in Android Studio

1. Start Android Studio and choose **File → Open**.
2. Select the `PockBloom` folder (the one containing `settings.gradle.kts`) and click **Open**.
3. Wait until the progress bar at the bottom ("Gradle sync") finishes. The first time takes a few minutes because Android Studio downloads the libraries. If it asks to install a missing SDK platform (Android API 37.1), accept.

### Run the app on an emulator

1. In the toolbar at the top, open the device drop-down and pick an emulator (for example *Medium Phone API 37*). If the list is empty, open **Tools → Device Manager → Create Virtual Device**, choose a phone and a recent system image, and click **Finish**.
2. Make sure the run configuration next to it says **app**.
3. Click the green **Run ▶** button. The emulator starts and PockBloom opens.

### Install the debug APK on a phone

1. Get the APK: build it with `./gradlew assembleDebug` (it appears in `app/build/outputs/apk/debug/app-debug.apk`), or download the `pockbloom-debug-apk` artifact from a successful **CI** run in the repository's **Actions** tab on GitHub.
2. Copy the file to the phone and open it. Android asks you to allow installing apps from that source; allow it for the app you used to open the file (Files, Drive...).
3. Debug builds are for testing only and are not signed for Google Play.

**Or, with a USB cable from Android Studio:**
1. On the phone: **Settings → About phone**, tap **Build number** seven times (this turns on *Developer options*). Then **Settings → System → Developer options → USB debugging** on.
2. Connect the phone to the Mac with a cable and accept the "Allow USB debugging?" question on the phone.
3. In Android Studio, pick the phone in the device drop-down at the top and click the green **Run ▶** button.
4. When you're done testing, you can turn **USB debugging** off again.

### Command line

The commands below run from the project folder. On a Mac without a separate JDK, point `JAVA_HOME` to Android Studio's bundled runtime first:

```bash
export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"

./gradlew assembleDebug                 # build the debug APK
./gradlew testDebugUnitTest             # JVM unit tests (fast, no emulator)
./gradlew lintDebug                     # Android lint
./scripts/check-permissions.sh          # confirm the APK requests no permissions
./gradlew connectedDebugAndroidTest     # database + UI tests; needs a running emulator or connected phone
```

### Continuous integration (GitHub Actions)

- **CI** (`.github/workflows/ci.yml`) runs on every push and pull request: build, unit tests, lint, permission check, and uploads the debug APK and reports.
- **Android tests** (`.github/workflows/android-tests.yml`) runs the emulator tests on pull requests to `main`, or manually from the **Actions** tab.

## Repository contents

| File | Description |
| --- | --- |
| [docs/PockBloom_Product_Plan.md](docs/PockBloom_Product_Plan.md) | Full product plan and brand guidelines v1.0 (Romanian) |
| [docs/MASTER_PROMPT.md](docs/MASTER_PROMPT.md) | Engineering spec: V1 requirements, stack, testing, milestones |
| [design/brand_guideline_poster.png](design/brand_guideline_poster.png) | Brand guideline poster: logo, app icon, palette, brand feel |
| [design/ui_mockup_six_screens.png](design/ui_mockup_six_screens.png) | Six-screen UI concept mockup. It's a visual reference only and includes some V2 features. |
| [docs/](docs/) | Planning and project docs: financial rules, architecture, data model, decisions, implementation and test plans, test report, changelog |
| [design/PockBloom_Logo.png](design/PockBloom_Logo.png) | Original logo (raster) |
| [design/PockBloom_Logo_v2.png](design/PockBloom_Logo_v2.png) | Logo v2: the original with a clearer coin and a zipper instead of the stitching; used in the app |
| [design/PockBloom_Icon_v2.svg](design/PockBloom_Icon_v2.svg) | Vector source of the v2 app icon |
| [app/](app/) | The Android app (Kotlin, Jetpack Compose) |
| [licenses/](licenses/) | Licenses of bundled fonts (SIL Open Font License) |
| [AGENTS.md](AGENTS.md) | Rules and workflow for AI agents and contributors |
| [CLAUDE.md](CLAUDE.md) | Guidance for Claude Code working in this repo |

---

*PockBloom is a working name. Before launch it still has to be checked for trademarks, domain availability and availability on Google Play.*
