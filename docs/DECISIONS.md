# PockBloom — Decisions Log

Status of each entry: **Proposed** (M0, awaiting owner approval), **Approved**, or **Superseded**.

## D1. Source documents and missing files — Approved 2026-11-23

MASTER_PROMPT names `docs/PRODUCT_PLAN.md`, `docs/BRAND_GUIDELINES.md` and a `design/` folder. **None of them exist.** Their content currently lives in:
- [PockBloom_Product_Plan.md](PockBloom_Product_Plan.md) (Romanian), which covers the product plan **and** the brand guidelines (section 6)
- `docs/a_clean_modern_brand_guideline_poster_on_a_warm_o.png`, the brand poster (logo, icon, palette)
- `docs/a_polished_marketing_mockup_ui_concept_image_for.png`, the six-screen UI mockup (labelled "visual prototype, not a functioning app")

Decision: treat `PockBloom_Product_Plan.md` as both PRODUCT_PLAN and BRAND_GUIDELINES. Don't duplicate it. The owner created `design/` on 2026-11-23. In M1 the two reference PNGs move there with clear names.

**Logo asset (added 2026-11-23):** `design/PockBloom_Logo.png`, 915×320 px, RGB on a cream background (no transparency). Decision:
- The in-app logo (onboarding, splash) uses this PNG, with the background made transparent or matched to Warm Cream.
- The pocket symbol in the file is only about 270 px wide. That is too small for a sharp adaptive launcher icon (432 px foreground) and the Play Store icon (512 px). M1 therefore redraws the **symbol as a vector drawable** (pocket, sprout, coin, sparks) in the brand colors, on a Deep Plum background as on the poster, and shows it to the owner for approval. A vector source file from the designer would still be welcome later.

## D2. Conflicts between documents and how they are resolved — Approved 2026-11-23

| # | Conflict | Resolution |
| --- | --- | --- |
| C1 | MASTER_PROMPT requires a **virtual coin balance** in V1. The product plan puts "virtual coins … for the cosmetic shop" in V2 and "simple virtual rewards and badges" in V1. | V1 has a coin balance that is **earned only and can't be spent**, plus badges. The shop and spending coins stay V2. (Q3) |
| C2 | The mockup shows a coin **Shop**, avatar **Level**, "**Save Together**", **widgets**, a **notification bell**, and `$` amounts. | All of these are V2 or excluded. They won't be built from the mockup. Amounts use the active currency (RON by default). |
| C3 | The product plan's Profile screen lists **notifications**; MASTER_PROMPT's V1 features don't. | **No notifications in V1.** This avoids the notification permission and any "insistent notifications" risk. (Q4) |
| C4 | Default expense category "impulse purchases 🛍️" (product plan) vs "Shopping" (MASTER_PROMPT). | **Shopping 🛍️**, which is neutral and non-judgmental. |
| C5 | Goal-completion copy: "officially blooming! 🎉" (MASTER) vs "Your goal is blooming! 🌼" (product plan). | Use the product plan's version (primary source): "You did it! Your goal is blooming! 🌼". |
| C6 | Taglines: "Grow your money. Grow your world." (product plan) and "Budget. Save. Grow." (MASTER, poster). | Both, as in the README: the first is the main tagline, the second the secondary message. |
| C7 | Mockup headline "Budget left **today**" (daily). The specs speak of monthly budgets. | The headline is **Available to spend** this month (R6.6), plus a smaller "about X per day" guide (R6.7). |
| C8 | Product plan: "granular control over what is shared." | V1 shares nothing, so Privacy is an information screen plus export and delete. Sharing controls arrive with social features in V2. |
| C9 | The product plan mentions legal review for minors. | Outside engineering scope. V1 collects no account, no legal name and no data off-device, which keeps the risk low. **Legal review is still required before any Google Play release.** |

## D3. Technology versions — Proposed (to be confirmed by a real build in M1)

Checked on **2026-11-23** against official release pages. These are candidates: M1 pins them in `gradle/libs.versions.toml` only after a successful build. If a combination fails, M1 drops to the previous stable version and records it here.

| Component | Version | Source / note |
| --- | --- | --- |
| Android Gradle Plugin | 9.5.x | developer.android.com/build/releases/gradle-plugin. Needs Gradle ≥ 9.6.0, JDK ≥ 17, supports up to API 37. AGP 9 has built-in Kotlin support |
| Gradle (wrapper) | 9.6.0 (AGP's documented default); newer 9.x if verified | gradle.org/releases (latest 9.9.2) |
| JDK | 17 (CI: Temurin 17) | AGP minimum |
| Kotlin + Compose compiler plugin | 2.4.21 | kotlinlang.org releases. The Compose compiler plugin ships with Kotlin and uses the same version |
| KSP (for Room) | 2.3.14 | github.com/google/ksp. **Risk:** the release page doesn't state Kotlin 2.4 compatibility. KSP 2.3+ versions independently of Kotlin; M1 verifies. Fallback: Kotlin 2.3.x |
| Compose BOM | 2026.11.01 (UI 1.13.0, Material3 1.5.0) | developer.android.com BOM mapping |
| Activity Compose | 1.13.0 | androidx releases |
| Lifecycle (ViewModel, runtime-compose) | 2.11.1 | androidx releases |
| Navigation 3 | 1.2.2 | androidx releases |
| Room | 2.8.5 | androidx releases (minSdk 23) |
| DataStore Preferences | 1.3.0 | androidx releases |
| kotlinx.serialization | 1.13.0 | GitHub releases (built on Kotlin 2.4.10) |
| Coroutines, AndroidX Test, JUnit | to be looked up in M1 | not checked in M0 |

## D4. SDK levels — Approved 2026-11-23

| Setting | Value | Rationale |
| --- | --- | --- |
| `minSdk` | **26** (Android 8.0) | AndroidX now needs at least 24. 26 adds native `java.time` without desugaring and native adaptive icons, and still covers the very large majority of active devices. |
| `compileSdk` | **37** | Latest stable API. Compose 1.13 libraries are built against 37.1. |
| `targetSdk` | **36** | Meets Google Play's requirement for new apps (API 36+ since 31 Aug 2026). Can move to 37 after its behavior changes are tested. |

## D5. Architecture choices — Approved 2026-11-23

| ID | Decision | Alternatives considered |
| --- | --- | --- |
| D5.1 | Single `app` module, layer + feature packages | Multi-module: premature for V1 |
| D5.2 | Manual dependency injection via `AppContainer` | Hilt: more build tooling and annotation processing, little gain at this size. Can be added later without rewriting features |
| D5.3 | Navigation 3 | Navigation 2 (Compose): officially in maintenance mode as of 2026 |
| D5.4 | Money as `Long` minor units in a `Money` value class | `BigDecimal`: exact but heavier and easy to misuse. Integer minor units are what MASTER_PROMPT prefers |
| D5.5 | Derived totals, no stored balances | Cached totals: faster, but they can drift and break the core invariant |
| D5.6 | Append-only allocation ledger with reversals | Editable allocations: loses history, risks creating or destroying money |
| D5.7 | Photo picker + copy to app files | Persisting URI permissions: fragile when the user deletes the photo |
| D5.8 | Bundled font files (Poppins, Nunito Sans, both SIL Open Font License from Google Fonts), with `OFL.txt` committed | Downloadable fonts: need Google Play services and a network call |
| D5.9 | Light theme only in V1 | Dark mode: deferred, allowed by MASTER_PROMPT |
| D5.10 | No `INTERNET` permission, `allowBackup=false` | Privacy by design |
| D5.11 | Demo mode = separate database file | Flags on records: risks mixing demo and real data |
| D5.12 | JSON export in M6; **import only if time allows** in M6 (a stretch goal) | Import is riskier (validation, duplicates) |

## D7. Continuous integration on this repository — Approved 2026-11-23

GitHub Actions runs in the **same GitHub repository** as the code (`origin`). Nothing else needs to be created. M1 adds workflow files under `.github/workflows/`, and GitHub runs them automatically when a branch is pushed or a pull request is opened.
- `ci.yml` runs on every push and PR: build, unit tests, lint, debug APK artifact.
- `android-tests.yml` runs on PRs to `main` and on manual start: emulator, database and UI tests.
- Cost: free for public repositories. Private repositories on a free personal plan include a monthly quota of free Actions minutes (GitHub's current numbers are checked in M1). The emulator workflow uses the most minutes, which is why it doesn't run on every push.
- Pushing to GitHub happens only with the owner's OK. `main` is protected by the workflow: merge only when checks are green.

## D6. Financial rules

All financial decisions are in [FINANCIAL_RULES.md](FINANCIAL_RULES.md) (R1–R13). Approving that document approves those decisions.

## Open questions for the owner

All questions are settled: Q1, Q5, Q6 and Q10 were answered by the owner; the others use their default, accepted with the M0 approval on 2026-11-23.

| # | Question | Default if no answer |
| --- | --- | --- |
| Q1 | Should onboarding ask for an optional **starting balance** ("How much money do you have right now?")? | ✅ **Answered 2026-11-23: Yes**, optional (R6.4) |
| Q2 | When the currency changes and records exist: keep old records unconverted and exclude them from totals (R11.5)? | Yes, as written |
| Q3 | Coins in V1: earned-only, no spending, no shop? (C1) | Yes |
| Q4 | No notifications in V1? (C3) | No notifications |
| Q5 | Do you have the logo/icon as a **vector file** (SVG/AI/Figma) or high-resolution PNG? | ✅ **Answered 2026-11-23:** `design/PockBloom_Logo.png` (see D1) |
| Q6 | App package name (`applicationId`), which can't be changed after a Play Store release. Do you own a domain? | ✅ **Answered 2026-11-23:** `com.pockbloom.app`, no own domain |
| Q7 | Streak qualifying actions: transaction, allocation, or tapping "Daily check-in" (R10.1)? | Yes, as written |
| Q8 | Calendar "on track" threshold: up to 85% of the prorated budget (R9)? | 85% |
| Q9 | Week starts Monday? | Monday |
| Q10 | GitHub: is there a remote repository for CI (GitHub Actions)? | ✅ **Answered 2026-11-23:** use this repository's existing GitHub remote (`origin`). Workflows run on GitHub when branches are pushed (see D7) |
