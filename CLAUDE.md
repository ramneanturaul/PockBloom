# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Current state

PockBloom is a native Android budgeting and savings app for teens and young adults. A single `app` module (Kotlin, Jetpack Compose) exists since M1. See [AGENTS.md](AGENTS.md) for conventions and required checks.

- [docs/MASTER_PROMPT.md](docs/MASTER_PROMPT.md) sets the engineering, testing and delivery standards, the milestone plan (M0–M6) and the V1 functional spec. Read it before doing any work here.
- [docs/PockBloom_Product_Plan.md](docs/PockBloom_Product_Plan.md) is the approved product plan and brand guidelines (in Romanian). It is the primary source of truth for scope. It stands in for the `PRODUCT_PLAN.md` / `BRAND_GUIDELINES.md` that MASTER_PROMPT names (DECISIONS D1).
- `design/` holds the logo (`PockBloom_Logo.png`), the brand poster and the six-screen UI mockup. They are design references, not proof of how the app behaves.
- [docs/FINANCIAL_RULES.md](docs/FINANCIAL_RULES.md) (rules R1–R13) is the approved contract for all money logic. Other M0 docs: `ARCHITECTURE.md`, `DATA_MODEL.md`, `DECISIONS.md`, `TEST_PLAN.md`.
- Progress lives in [docs/IMPLEMENTATION_PLAN.md](docs/IMPLEMENTATION_PLAN.md). Real test results live in `docs/TEST_REPORT.md`. After every milestone, stop, report, and wait for approval.

## Working with the project owner

- The project owner is not an Android developer. **Communicate in Romanian.** Keep code, identifiers and technical docs in English, and the app UI in English for V1.
- Give exact manual steps, for example which Android Studio buttons to click, rather than jargon.
- Always keep these apart: implemented, tested, not yet tested, and planned. Never report a test as passing, or a build or APK as produced, unless it was actually run. Record real results in `docs/TEST_REPORT.md`.
- Ask before major architectural changes, paid services, or expanding scope.

## Commands

On macOS without a separate JDK, set `JAVA_HOME` to Android Studio's runtime first.

```bash
export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
./gradlew assembleDebug          # build the debug APK
./gradlew testDebugUnitTest      # JVM unit tests
./gradlew testDebugUnitTest --tests "*.ClassName.methodName"   # a single test
./gradlew lintDebug              # Android lint
./scripts/check-permissions.sh   # APK must request no Android permissions
./gradlew connectedDebugAndroidTest   # Room + Compose UI tests; needs an emulator or device
```

Notes: `compileSdk` is 37.1 (Compose 1.13 requires it), set with AGP 9's `compileSdk { version = release(37) { minorApiLevel = 1 } }`. AGP 9 has built-in Kotlin, so the app module does not apply `org.jetbrains.kotlin.android`. UI tests use the `junit4.v2` Compose rule (queued dispatcher): call `waitForIdle()` before dispatching back presses.

When this section's commands change, update it with the real commands and modules.

## Stack and architecture (as required by MASTER_PROMPT)

- **Stack:** Kotlin, Jetpack Compose, Material 3, Gradle Kotlin DSL with a version catalog, ViewModel with Coroutines and StateFlow, Room (structured data), DataStore (preferences), Jetpack Navigation, JUnit and Compose UI tests, and GitHub Actions CI (build, unit tests, lint, debug APK artifact). Choose stable, mutually compatible versions from official docs; don't guess version numbers. Document the minimum SDK and why it was chosen.
- **Structure:** a single `app` module organized into layer and feature packages: `core/` (designsystem, navigation, common, util), `data/` (local, model, repository), `domain/` (model, usecase) and `feature/` (onboarding, dashboard, transactions, calendar, budget, goals, rewards, settings). Don't split into multiple modules early.
- **Data flow:** unidirectional. The UI observes ViewModel StateFlow, the ViewModel calls use cases or repositories, and repositories call Room or DataStore. The UI never queries the database directly. Business and financial calculations must not depend on Android UI classes, so they can be unit-tested on the JVM.
- **Separation:** keep the financial domain (transactions, goals, allocations) separate from gamification (streaks, coins, badges).

## Financial rules (non-negotiable)

- Store money as **integer minor units** (for example bani or cents). Never use floating point for money. Reject negative or invalid amounts.
- V1 uses a single active currency (RON by default, configurable). Never silently convert historical amounts, and don't add exchange rates.
- **Invariant:** every total shown on screen must be reproducible from persisted records and the documented rules in `docs/FINANCIAL_RULES.md`. Write and test those rules before building the financial features.
- Allocating money to a goal must never create or destroy money, and must never be counted as spending. Unspent budget is not automatically savings. Users cannot allocate more than is available.
- Budgets and savings are planning records, not bank balances. The UI must never suggest that real money moved.
- Use the user's local timezone for dates. Test transitions across months and years.
- "Can I afford it?" never records an expense automatically.
- Streaks have a deterministic once-per-day qualification rule, days without income are never penalized, and rewards cannot be granted twice. Virtual coins have no real-money value.

## V1 scope boundaries

Not in V1 unless explicitly approved: bank or open-banking connections, payments or transfers, any social or group features (including the group piggy bank), cloud sync, Firebase or auth, ads, analytics trackers, in-app purchases, the avatar shop or marketplace, and home-screen widgets. **The UI mockup shows several of these V2 features (coin Shop, avatar or level, Save Together, widgets) and uses `$`. Don't build them from the mockup.** Data stays in app-private storage. Use the system photo picker for goal images and request no unnecessary permissions.

## Design system and copy

- Colors: Deep Plum `#33204F` (text, primary), Bloom Lilac `#A98BFA` (accent, progress, buttons), Fresh Mint `#65D9AF` (savings, achievements), Warm Cream `#FAF7F2` (backgrounds), Coral `#FF8F87` (gentle warnings). Don't fall back to generic Material styling.
- Fonts: Poppins Bold for headings and Nunito Sans for UI text, both bundled with proper licensing.
- Rounded cards, generous spacing, bottom navigation (Home, Calendar, Goals, Rewards, Profile) plus a quick-add `+` button.
- Accessibility: never show status by color alone, support system font scaling and reduced motion, and add content descriptions. Every screen needs loading, empty, validation and error states.
- All user-facing strings go in string resources, ready for localization. The tone is encouraging and never shaming: write "You're a little over budget. Let's make a plan!", not "You spent too much." See the microcopy table in the product plan.

## Definition of done

A feature is done only when all of the following are true:

- It works with real persistence.
- Its business rules have tests.
- The relevant automated tests were actually run and passed.
- Empty and error states are handled.
- The docs are updated: `IMPLEMENTATION_PLAN.md` status, `CHANGELOG.md`, `TEST_REPORT.md`, and `USER_GUIDE.md` where relevant.
- Manual test steps for a non-developer are provided.

A good-looking screen that doesn't work, or a green build with no functional checks, doesn't count. Keep `main` stable, use feature branches, and never commit secrets, signing keys or user financial data.
