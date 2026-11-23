# PockBloom — Architecture (V1)

**Status:** Approved (M0, 2026-11-23). No code exists yet; this describes what M1–M6 will build.

## 1. Big picture

PockBloom is a single native Android app that works fully offline. There is no server, no account and no network access for user data.

```text
┌──────────────────────────── app module ─────────────────────────────┐
│                                                                     │
│  UI (Jetpack Compose screens)                                       │
│     │ user events ↓          ↑ UiState (StateFlow)                  │
│  ViewModels (one per screen)                                        │
│     │ calls ↓                ↑ Flow of domain models                │
│  Domain: use cases + pure calculators (no Android imports)          │
│     │ calls ↓                ↑                                      │
│  Repositories (interfaces in domain, implementations in data)       │
│     │                        │                                      │
│  Room database (DAOs)     DataStore prefs     goal image files      │
└─────────────────────────────────────────────────────────────────────┘
```

**Unidirectional data flow.** The screen sends events (e.g. "save tapped") to its ViewModel. The ViewModel calls a use case. The use case validates and writes through a repository. Room emits updated data as a `Flow`, the domain recalculates totals, the ViewModel exposes a new immutable `UiState`, and Compose redraws. The UI never talks to the database and never calculates money.

## 2. Layers

| Layer | Responsibility | May depend on | Must not |
| --- | --- | --- | --- |
| `feature/*` (presentation) | Compose screens, ViewModels, UI state, navigation entries | `domain`, `core` | Access DAOs, do money math |
| `domain` | Models, validation, financial and gamification calculators, use cases, repository interfaces | Kotlin stdlib, coroutines, `java.time` | Import `android.*` or Compose |
| `data` | Room entities/DAOs, DataStore, image storage, repository implementations, entity↔domain mapping | `domain` | Contain business rules |
| `core` | Design system (theme, colors, fonts, components), navigation setup, formatting helpers, `Clock` | — | Contain feature logic |

Keeping `domain` free of Android classes means every financial rule can be unit-tested on the JVM in seconds, including in CI without an emulator.

## 3. Package structure

Package root and `applicationId`: `com.pockbloom.app` (confirmed by the owner, Q6 in [DECISIONS.md](DECISIONS.md)).

```text
app/src/main/java/com/pockbloom/app/
├── PockBloomApplication.kt      // creates AppContainer
├── MainActivity.kt              // single activity, hosts Compose
├── di/AppContainer.kt           // manual dependency wiring; DataGraph = everything bound to one database file
├── core/
│   ├── designsystem/            // PockBloomTheme, Color, Type, Shape, components (cards, buttons, progress, empty state)
│   ├── navigation/              // route keys, NavDisplay host, bottom bar
│   ├── common/                  // Clock, DispatcherProvider, Result types
│   └── util/                    // MoneyFormatter, date helpers
├── data/
│   ├── local/                   // PockBloomDatabase, DAOs, entities, converters, seed data
│   ├── preferences/             // UserPreferencesDataSource (DataStore)
│   ├── files/                   // GoalImageStore
│   ├── export/                  // JSON export (M6)
│   ├── demo/                    // sample data for the separate demo database (M6)
│   └── repository/              // *RepositoryImpl
├── domain/
│   ├── model/                   // Money, Transaction, Category, Goal, Allocation, Streak...
│   ├── money/                   // Money parsing & validation (R1)
│   ├── calculation/             // BudgetCalculator, GoalCalculator, WeeklySavingsCalculator,
│   │                            // CalendarCalculator (M3), AffordabilityCalculator, StreakCalculator
│   ├── repository/              // repository interfaces
│   ├── validation/              // input validators for R4/R5 (added in M2)
│   └── usecase/                 // AddTransaction, AllocateToGoal, RecordActivity, GrantRewards...
└── feature/
    ├── onboarding/
    ├── dashboard/
    ├── transactions/            // add/edit, list, filters, details, categories
    ├── calendar/                // month grid, day details, weekly target
    ├── budget/                  // budget settings, "Can I afford it?"
    ├── goals/                   // Vision Board, goal editor, allocations, history
    ├── rewards/                 // streak, coins, badges
    └── settings/                // profile, currency, privacy, export, delete, demo mode
```

Deviation from the MASTER_PROMPT sketch: `data/model` is replaced by `data/local` entities plus `domain/model`. Separate entity and domain classes stop database details from leaking into screens. `domain/calculation` and `domain/money` are added so the financial rules have an obvious home.

## 4. Key decisions (details in DECISIONS.md)

| Topic | Choice | Why, in short |
| --- | --- | --- |
| Modules | One `app` module | Simplest to build and understand for V1 |
| Dependency injection | **Manual** (`AppContainer`) | Few dependencies. Avoids Hilt's annotation processing and build complexity. Easy to read |
| Navigation | **Jetpack Navigation 3** | Google's current Compose-first navigation; Navigation 2 is in maintenance mode |
| State | `StateFlow<UiState>` per ViewModel, collected with `collectAsStateWithLifecycle` | Survives rotation, lifecycle-aware |
| Persistence | Room + Preferences DataStore | Required stack; Room gives transactions, foreign keys and `Flow` queries |
| Time | `java.time` + injected `Clock` | Correct local dates; tests can fix "today" |
| Images | System photo picker → copy into app files | No storage permission; images survive even if the gallery copy is deleted |
| Serialization | kotlinx.serialization | Navigation keys and the JSON export |
| Theme | Light only in V1 | Allowed by MASTER_PROMPT; dark mode after the MVP |

## 5. Cross-cutting concerns

- **Errors:** repository writes return a `Result`-style outcome. ViewModels map failures to friendly messages from string resources. Validation errors appear inline under the field.
- **Screen states:** each `UiState` models `Loading`, `Empty`, `Content` and `Error` explicitly. Every screen has all four.
- **Strings:** all user-facing text lives in `res/values/strings.xml`. Domain code returns typed results (e.g. `AffordabilityResult.Tight(left)`), and the UI maps them to string resources. This keeps the domain testable and the app ready for translation.
- **Accessibility:** content descriptions on icons, status always icon + text, minimum 48 dp touch targets, font sizes in `sp`, and layouts that scroll at large font scales. Animations check the system "remove animations" setting and are skipped when it's on.
- **Atomic multi-step writes** run inside one `RoomDatabase.withTransaction` block: the allocation limit check and insert (R7.3), and, separately, the activity day + rewards + badges (R10).
- **Gamification hook:** use cases that perform qualifying actions call a `ProgressRecorder` (implemented by `GamificationUseCase`) after a successful write. Gamification never blocks or rolls back a financial write: if granting a reward failed, the transaction still stays saved (DECISIONS D11.1).
- **Privacy:** no `INTERNET` permission in V1 (verified by a manifest check in CI). No analytics, ads or crash-reporting SDKs. `android:allowBackup` is set to `false` in V1 so financial data isn't copied to cloud backups without the user knowing. Export is the user-controlled way to back up.

## 6. Navigation map

```text
Onboarding (first launch only) ──► Main
Main (bottom bar): Home │ Calendar │ Goals │ Rewards │ Profile     + quick-add button
 Home      → Add/Edit transaction, Transaction list → Details, Can I afford it?, Daily check-in
 Calendar  → Day details → Transaction details; Edit weekly target
 Goals     → Goal editor, Goal details → Allocate / Withdraw / History
 Rewards   → Badges list
 Profile   → Nickname, Currency, Budget, Categories, Privacy info, Export, Delete all data, Demo mode
```
