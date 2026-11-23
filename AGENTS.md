# AGENTS.md — rules for anyone (human or AI) changing PockBloom

## Project rules

- Specs: [docs/MASTER_PROMPT.md](docs/MASTER_PROMPT.md) (how work is done) and [docs/PockBloom_Product_Plan.md](docs/PockBloom_Product_Plan.md) (scope, brand). Decisions: [docs/DECISIONS.md](docs/DECISIONS.md).
- Money logic must follow [docs/FINANCIAL_RULES.md](docs/FINANCIAL_RULES.md). Money is `Long` minor units (`Money` value class). Never use `Float` or `Double` for money. Never store totals; derive them from records.
- The project owner is not a developer. Reports go to them in Romanian, with exact manual steps. Code, identifiers, docs and app UI are in English.
- Never report a build or test as passing unless it was actually run. Record real results in [docs/TEST_REPORT.md](docs/TEST_REPORT.md).

## Architecture conventions

- One `app` module. Packages: `core/` (designsystem, navigation, common, util), `data/` (local, preferences, files, repository), `domain/` (model, money, calculation, repository, usecase), `feature/<name>/`.
- `domain` has no `android.*` or Compose imports.
- UI → ViewModel (`StateFlow<UiState>`) → use case → repository → Room/DataStore. The UI never touches DAOs.
- Dependencies are wired manually in `di/AppContainer.kt`.
- Navigation 3: keys in `core/navigation/Routes.kt`, entries in `PockBloomApp.kt`.
- All user-facing text goes in `res/values/strings.xml`. Tone is friendly and never shaming.
- Use the design system (`PockBloomTheme`, `PockColors`, components in `core/designsystem/component`). No generic Material defaults for brand surfaces. Status is never shown by color alone.
- Room: schema is exported to `app/schemas/`. Any schema change needs a version bump, a `Migration` and a migration test. Never use destructive migration.

## Workflow

1. Work on a branch per milestone (`m2-transactions`, ...). Keep `main` stable.
2. Review the docs, plan, implement, verify, fix, document, report.
3. Stop after each milestone and wait for the owner's approval.
4. Ask before architectural changes, new paid services, new permissions or scope changes. V2 features (shop, avatar, social/group, widgets, cloud sync, notifications) are out of scope.

## Commands

```bash
export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"   # macOS without a separate JDK
./gradlew assembleDebug
./gradlew testDebugUnitTest
./gradlew testDebugUnitTest --tests "*.MoneyParserTest"
./gradlew lintDebug
./scripts/check-permissions.sh
./gradlew connectedDebugAndroidTest      # needs an emulator/device
```

## Required checks before calling work done

- `assembleDebug`, `testDebugUnitTest`, `lintDebug` and `check-permissions.sh` pass.
- `connectedDebugAndroidTest` passes on an emulator for anything touching the database or UI flows.
- New business rules have unit tests that cite their rule number (e.g. R6.1).
- Docs updated: IMPLEMENTATION_PLAN status, CHANGELOG, TEST_REPORT, USER_GUIDE where relevant.
- Manual test steps for a non-developer are provided.
