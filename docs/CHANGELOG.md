# Changelog

## [Unreleased]

### M1 — Android foundation (2026-11-23)
- Android project: Gradle 9.9.2 wrapper, version catalog, single `app` module, package `com.pockbloom.app`, minSdk 26, compileSdk 37.1, targetSdk 36.
- Design system: brand colors, Poppins and Nunito Sans fonts (bundled, SIL OFL), shapes, cards, buttons, progress bar, empty, loading and error states.
- Navigation 3 shell with a 5-tab bottom bar and a quick-add button. Feature screens are placeholders that say which milestone delivers them.
- Room database v1 with every V1 table from DATA_MODEL; default categories seeded once; DataStore preferences.
- `Money` value class, input parser and formatter (FINANCIAL_RULES R1).
- Vector adaptive launcher icon redrawn from the logo; in-app logo with transparent background.
- Logo v2 (owner feedback): starting from the original logo, only the coin (rim, inner ring, star, raised slightly) and the pocket's stitching (now a zipper) changed. Applied to the launcher icon, the themed (monochrome) icon and the in-app logo. Sources: `design/PockBloom_Logo_v2.png`, `design/PockBloom_Icon_v2.svg`.
- Privacy: no permissions, backups and device transfer disabled.
- Tests: 38 JVM unit tests, 9 emulator tests (database + navigation). Permission check script.
- GitHub Actions: `ci.yml` (build, unit tests, lint, permission check, APK artifact) and `android-tests.yml` (emulator tests).
- Docs: README build/run instructions, AGENTS.md; design PNGs moved to `design/`.
- Decision changes: compileSdk 37 → 37.1 (required by Compose 1.13).

### M0 — Planning (2026-11-23)
- Added planning documents: FINANCIAL_RULES, DATA_MODEL, ARCHITECTURE, DECISIONS, IMPLEMENTATION_PLAN, TEST_PLAN, TEST_REPORT.
- Key proposed decisions: money stored as integer minor units; all totals derived from records; append-only goal allocation ledger; single `app` module with manual DI; Navigation 3; minSdk 26 / targetSdk 36; no internet permission, no notifications, light theme only in V1.
- No application code yet.
