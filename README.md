# PockBloom

**Grow your money. Grow your world.** · *Budget. Save. Grow.*

PockBloom is an Android budgeting and saving app for teens and young adults. It makes managing money visual, quick and motivating: users log what they earn and spend in a few seconds, see their month on a calendar, and save toward goals they actually care about, such as a new phone, a trip or clothes. The app does this without shaming, pressure or social comparison.

![PockBloom brand guidelines: logo, app icon, color palette and brand feel](docs/a_clean_modern_brand_guideline_poster_on_a_warm_o.png)

> **Status: planning (milestone M0), no app code yet.** The tech stack is set: native Android with Kotlin and Jetpack Compose. Development will follow the milestones in [docs/MASTER_PROMPT.md](docs/MASTER_PROMPT.md). The full product plan is in [docs/PockBloom_Product_Plan.md](docs/PockBloom_Product_Plan.md) (in Romanian). Build, run and test instructions will be added here once the Android project exists (milestone M1).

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
- [ ] **M0:** requirements, architecture, data model, financial rules, implementation and test plans
- [ ] **M1:** Android foundation: project setup, theme, navigation, Room and DataStore, CI, first debug APK
- [ ] **M2:** transactions, categories, budget calculations and dashboard
- [ ] **M3:** monthly calendar and weekly savings targets
- [ ] **M4:** Vision Board: goals, images and savings allocations
- [ ] **M5:** streaks, badges, virtual rewards and "Can I afford it?"
- [ ] **M6:** onboarding and settings polish, accessibility and privacy checks, final debug APK
- [ ] Usability tests with teens and legal checks before publishing

## Repository contents

| File | Description |
| --- | --- |
| [docs/PockBloom_Product_Plan.md](docs/PockBloom_Product_Plan.md) | Full product plan and brand guidelines v1.0 (Romanian) |
| [docs/MASTER_PROMPT.md](docs/MASTER_PROMPT.md) | Engineering spec: V1 requirements, stack, testing, milestones |
| [docs/a_clean_modern_brand_guideline_poster_on_a_warm_o.png](docs/a_clean_modern_brand_guideline_poster_on_a_warm_o.png) | Brand guideline poster: logo, app icon, palette, brand feel |
| [docs/a_polished_marketing_mockup_ui_concept_image_for.png](docs/a_polished_marketing_mockup_ui_concept_image_for.png) | Six-screen UI concept mockup. It's a visual reference only and includes some V2 features. |
| [CLAUDE.md](CLAUDE.md) | Guidance for Claude Code working in this repo |

---

*PockBloom is a working name. Before launch it still has to be checked for trademarks, domain availability and availability on Google Play.*
