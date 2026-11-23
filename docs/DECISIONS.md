# PockBloom — Decisions Log

Status of each entry: **Proposed** (M0, awaiting owner approval), **Approved**, or **Superseded**.

## D1. Source documents and missing files — Approved 2026-11-23

MASTER_PROMPT names `docs/PRODUCT_PLAN.md`, `docs/BRAND_GUIDELINES.md` and a `design/` folder. **None of them exist.** Their content currently lives in:
- [PockBloom_Product_Plan.md](PockBloom_Product_Plan.md) (Romanian), which covers the product plan **and** the brand guidelines (section 6)
- `design/brand_guideline_poster.png`, the brand poster (logo, icon, palette)
- `design/ui_mockup_six_screens.png`, the six-screen UI mockup (labelled "visual prototype, not a functioning app")

Decision: treat `PockBloom_Product_Plan.md` as both PRODUCT_PLAN and BRAND_GUIDELINES. Don't duplicate it. The owner created `design/` on 2026-11-23. In M1 the two reference PNGs moved there as `design/brand_guideline_poster.png` and `design/ui_mockup_six_screens.png`. The in-app copy of the logo (`res/drawable-nodpi/pockbloom_logo.png`) has a transparent background.

**Logo asset (added 2026-11-23):** `design/PockBloom_Logo.png`, 915×320 px, RGB on a cream background (no transparency). Decision:
- The in-app logo (onboarding, splash) uses this PNG, with the background made transparent or matched to Warm Cream.
- The pocket symbol in the file is only about 270 px wide. That is too small for a sharp adaptive launcher icon (432 px foreground) and the Play Store icon (512 px). M1 therefore redraws the **symbol as a vector drawable** (pocket, sprout, coin, sparks) in the brand colors, on a Deep Plum background as on the poster, and shows it to the owner for approval. A vector source file from the designer would still be welcome later.
- **Logo v2 (owner request, 2026-11-23):** `design/PockBloom_Logo_v2.png` is the original PNG with only two changes: the coin is raised slightly and has a rim, an inner ring, a star stamp and a shine, so it reads clearly as a coin; and the dashed stitching on the pocket is replaced by a **zipper** (interlocking teeth along the same U-shaped route, with a slider and pull tab at the top right). Everything else (pocket shape, sprout, sparks, wordmark) is unchanged, at the owner's request. The original `design/PockBloom_Logo.png` is kept. The in-app logo is a transparent copy of v2, and the launcher icon applies the same two changes to the M1 vector pocket (source: `design/PockBloom_Icon_v2.svg`).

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

## D3. Technology versions — Confirmed by a real build in M1 (2026-11-23)

Checked on **2026-11-23** against official release pages and Google Maven / Maven Central metadata, then pinned in `gradle/libs.versions.toml` after a successful build and test run in M1. The table below lists what is actually used.

| Component | Version | Note |
| --- | --- | --- |
| Android Gradle Plugin | 9.5.2 | Built-in Kotlin support; app module doesn't apply the Kotlin Android plugin |
| Gradle (wrapper) | 9.9.2 | Latest stable; distribution checksum pinned in `gradle-wrapper.properties` |
| JDK | Local: Android Studio's bundled JDK 25. CI: Temurin 17 | Java/Kotlin bytecode targets 17 |
| Kotlin + Compose compiler plugin | 2.4.21 | |
| KSP | 2.3.14 | Works with Kotlin 2.4.21 (the M0 risk did not materialize) |
| Compose BOM | 2026.11.01 | UI 1.13.0, Material3 1.5.0 |
| core-ktx | 1.19.1 | |
| Activity Compose | 1.13.0 | |
| Lifecycle | 2.11.1 | Including `lifecycle-viewmodel-navigation3` |
| Navigation 3 | 1.2.2 | |
| Room | 2.8.5 | Schema exported to `app/schemas/` |
| DataStore Preferences | 1.3.0 | |
| kotlinx.serialization | 1.13.0 | |
| kotlinx.coroutines | 1.11.0 | |
| JUnit | 4.13.2 | |
| AndroidX Test (ext-junit / runner / core) | 1.3.0 / 1.7.0 / 1.7.0 | |
| GitHub Actions | checkout v7, setup-java v6, gradle/actions v6, upload-artifact v7, android-emulator-runner v2 | Latest major tags on 2026-11-23 |

## D4. SDK levels — Approved 2026-11-23

| Setting | Value | Rationale |
| --- | --- | --- |
| `minSdk` | **26** (Android 8.0) | AndroidX now needs at least 24. 26 adds native `java.time` without desugaring and native adaptive icons, and still covers the very large majority of active devices. |
| `compileSdk` | **37.1** | Latest stable API. Changed from 37 in M1: Compose 1.13 libraries refuse to build against anything older than 37.1. Only affects which APIs the code may use, not which phones it runs on. |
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

## D8. M2 implementation choices — Approved 2026-11-23 (with M2)

1. **Date, not time, is picked by the user.** New transactions get the current time of day; edits keep the original time. There is no time picker in V1, since grouping uses the local date only (R3.2).
2. **Totals are calculated in Kotlin from the records**, not with SQL `SUM`. All R6 formulas live in one unit-tested place (`BudgetCalculator`). This is fast enough for the expected volume (thousands of records); revisit if it ever becomes slow.
3. **Budget carry-forward (R6.2) is resolved in domain code** (`BudgetResolver`); the DAO only returns the stored rows.
4. **Transaction list period filter** offers This month, Last month, This year and All time. A custom date range is not in M2; single days are covered by the calendar in M3.
5. **Temporary settings entry points.** Until onboarding and settings arrive in M6, the monthly budget, categories and the full transaction list are reached from the Profile tab and from the dashboard.
6. **Dashboard items that belong to later milestones** (savings progress, active goal, streak) are not shown yet; they arrive with M4 and M5.
7. A `domain/validation` package holds the R4/R5 validators (ARCHITECTURE §3 updated).

## D9. M3 implementation choices — Approved 2026-11-23 (with M3)

1. **Calendar range:** from January 2000 to the current month. Records can't be dated before 2000 or in the future (R4.2, R4.3), so other months would always be empty. A "Today" button jumps back.
2. **Opening a month** selects today in the current month and the 1st in any other month.
3. **Only the current week's target can be set or removed** (R8.1). Past and future weeks show their (carried-forward) target read-only. "Remove target" stores 0, which means "no target" from this week on.
4. **Markers only on days with records** (R9 "No activity" row). A day with only income still shows the month's pace so far.
5. **Other currencies:** a record in a non-active currency still marks the day as having activity, but its amount is not counted (R11).
6. **Calendar and weekly figures are calculated in Kotlin** from the records, like D8.2.
7. **Weekly actual savings are 0 until M4**, because allocations can only be created once goals exist. The rule and the "Saved" day status are already tested with sample ledger data.
8. **Very large text (≥150%)**: weekday headers use one letter (M T W …) so they fit; each day still reads its full date and status to TalkBack.

## D10. M4 implementation choices — Approved 2026-11-23 (with M4)

1. **Setting aside and taking out are dated today.** There is no date picker for them: they describe a decision made now, and the weekly target (R8.2) counts the week it was made in.
2. **Undo exists for "set aside" entries only** (R7.5). A "take out" is corrected by setting the money aside again.
3. **Order of refusals** when adding to a goal: nothing free (F ≤ 0), goal already complete, more than free, more than the goal still needs. Each has its own friendly message.
4. **The photo is copied as soon as it is picked**, so it can be previewed. If the editor is closed without saving, the copy is deleted. (If Android kills the app at that exact moment, one unused file can remain; M6's "Delete all data" removes the whole folder.)
5. **Photo rotation:** on Android 9 and later the photo's orientation is applied. On Android 8.0–8.1 a sideways photo may show sideways (no extra library added for it).
6. **"Brighter" effect:** at 0% the photo is shown at 35% color and 80% brightness, rising evenly to the original at 100%. The percentage is always also written as text.
7. **Celebration** plays when a goal first reaches its target while its details screen is open or underneath (after "Add to goal" or "Edit goal"). In V1 those are the only ways to complete a goal.
8. **Home highlights the first active goal** in Vision Board order (oldest first); if all are completed, the first completed one.
9. **Editing a target date:** an existing date that is now in the past may be kept; a newly picked date must be today or later (R7.1).
10. **Large text (≥150%):** the Vision Board shows one goal per row.

## D11. M5 implementation choices — Approved 2026-11-23 (with M5)

1. **Rewards are written after the money, in their own database transaction.** A transaction or allocation is saved first; then the activity day, coins and badges are saved together. If the reward step fails, the money record stays saved and nothing is shown to the user (ARCHITECTURE §5). This replaces the earlier idea of one shared transaction, which could have rolled back a financial write.
2. **What counts for each reward:** adding or editing a transaction, setting money aside, taking it out and undoing qualify the day (R10.1). Creating or editing a goal, setting a weekly target and deleting a transaction don't. The first goal, a goal completed by lowering its target, and reaching the weekly target by changing it still earn their one-time rewards.
3. **Streak milestones** are granted for every milestone the current run has reached, keyed by the run's start date (R10.9). After a break, a new run can earn the 20/50/150 coins again; each badge stays earned only once.
4. **"Daily check-in"** is on Home and on Rewards (same card). After checking in, the button is replaced by "Checked in today ✓". Logging a transaction or setting money aside also marks the day, so the button disappears then too.
5. **"Can I afford it?" without a budget:** R12 needs the monthly budget. If none was ever set, the result only compares with the free balance: "You haven't set a monthly budget yet. It fits in your free balance." (or the "more than your free balance" message). This is a fifth outcome, not in R12.
6. **Order of the R12 outcomes:** "more than your free balance" is checked first, so a price above both the plan and the free balance gets that message. If already over budget, "over your monthly plan by X" includes what was already over.
7. **"Record this expense"** closes the check and opens the add-expense form with the price and the product name (as description) filled in. No category is chosen and nothing is saved until the user taps **Save expense**.
8. **No change to the database schema** (still version 1): the three gamification tables were already created in M1.

## D12. M6 implementation choices — Proposed 2026-11-23 (awaiting owner approval with M6)

1. **Onboarding** has four steps: welcome with the "your data stays on this phone" explanation; nickname (optional, up to 20 characters) and currency; monthly budget and starting balance (both optional); first goal (optional, "Skip for now"). Nothing is saved until **Finish**; onboarding is marked complete last, so if anything fails it shows again. The starting balance is not a streak action and doesn't earn "First Step" (it isn't something the user logged in the app).
2. **Databases stay open.** The real and the demo database are each opened once and stay open while the app runs. "Delete all data" and turning demo mode off **empty** the tables (Room also compacts the file) instead of deleting the files. Found during M6 testing: closing an old connection after a file had been deleted and recreated could remove the new file's journal and lose data saved right after a reset. A regression test covers it.
3. **After "Delete all data" or a demo switch** the app rebuilds all screens (fresh screens and ViewModels), so nothing from the previous data stays visible.
4. **Demo mode** fills the demo database with fresh sample data every time it is turned on, in the active currency (two months of income and expenses, a 600 budget, three goals with one completed, a weekly target, a 4-day streak). A red "Demo mode · sample data" banner shows on Home and Profile. Nickname and currency are shared with the real data (they are settings, not records). Photos added to demo goals stay in the app's photo folder until "Delete all data".
5. **Export** writes one JSON file (format `pockbloom-export`, version 1) with the settings (nickname, currency), every table as stored, and a flag for demo data. Photos are not included; a goal keeps only its internal file name. Import was not built (D5.12).
6. **Currency change** with existing records asks first (R11.5) and never converts. "Records" means any transaction, goal, budget or weekly target.
7. **Accessibility:** text-only buttons are now Deep Plum instead of lilac (the contrast issue carried over from M2). Counted texts use plurals ("1 day", "5 coins").
8. **Version 1.0.0** (version code 1), shown at the bottom of Profile.

## Open questions for the owner

All questions are settled: Q1, Q5, Q6 and Q10 were answered by the owner; the others use their default, accepted with the M0 approval on 2026-11-23.

| # | Question | Default if no answer |
| --- | --- | --- |
| Q1 | Should onboarding ask for an optional **starting balance** ("How much money do you have right now?")? | ✅ **Answered 2026-11-23: Yes**, optional (R6.4) |
| Q2 | When the currency changes and records exist: keep old records unconverted and exclude them from totals (R11.5)? | Yes, as written |
| Q3 | Coins in V1: earned-only, no spending, no shop? (C1) | Yes |
| Q4 | No notifications in V1? (C3) | No notifications |
| Q5 | Do you have the logo/icon as a **vector file** (SVG/AI/Figma) or high-resolution PNG? | ✅ **Answered 2026-11-23:** `design/PockBloom_Logo.png` (see D1). Logo v2 and launcher icon approved by the owner (2026-11-23) |
| Q6 | App package name (`applicationId`), which can't be changed after a Play Store release. Do you own a domain? | ✅ **Answered 2026-11-23:** `com.pockbloom.app`, no own domain |
| Q7 | Streak qualifying actions: transaction, allocation, or tapping "Daily check-in" (R10.1)? | Yes, as written |
| Q8 | Calendar "on track" threshold: up to 85% of the prorated budget (R9)? | 85% |
| Q9 | Week starts Monday? | Monday |
| Q10 | GitHub: is there a remote repository for CI (GitHub Actions)? | ✅ **Answered 2026-11-23:** use this repository's existing GitHub remote (`origin`). Workflows run on GitHub when branches are pushed (see D7) |
| Q11 | Daily guide when no income is logged: keep R6.7 (remaining budget) or base it on available-to-spend? | ✅ **Answered 2026-11-23:** base it on available-to-spend, `floor(S / days left)` (R6.7 changed). Also added R6.11: when the plan has room but no money is logged, the dashboard explains why S is 0 and offers an "Add income" button |
