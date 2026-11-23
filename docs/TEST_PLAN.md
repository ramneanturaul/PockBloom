# PockBloom — Test Plan (V1)

**Status:** Approved (M0, 2026-11-23). No tests exist yet. Actual results go only into [TEST_REPORT.md](TEST_REPORT.md).

## 1. Test levels

| Level | What | Tools | Where it runs | Command (from M1) |
| --- | --- | --- | --- | --- |
| Unit (JVM) | Domain: money, calculators, validation, use cases with fake repositories, ViewModels | JUnit 4, kotlinx-coroutines-test | Locally + every CI run | `./gradlew testDebugUnitTest` |
| Database (instrumented) | Room DAOs, constraints, transactions, migrations | AndroidX Test, in-memory Room, `MigrationTestHelper` | Emulator: locally + separate CI workflow | `./gradlew connectedDebugAndroidTest` |
| UI (instrumented) | Critical user flows | Compose UI test (`createAndroidComposeRule`), test tags | Emulator: locally + separate CI workflow | `./gradlew connectedDebugAndroidTest` |
| Static | Lint, manifest permission check | Android Lint, script | Every CI run | `./gradlew lintDebug` |
| Manual | Visual quality, real-device behavior, accessibility | Checklist below | Owner / agent on emulator and phone | — |

Rules: tests use a fixed `Clock` and fixed time zone (also run a subset in a non-UTC zone such as `Pacific/Kiritimati` and `America/Los_Angeles` to catch date bugs). No test depends on the real current date. Results are reported per level; "build passed" never means "UI tests passed".

## 2. Unit test scenarios (by rule)

| Area | Key cases |
| --- | --- |
| Money (R1) | Parse `12`, `12.5`, `12,50`, `0.01`, max `1000000.00`; reject `0`, `-1`, `12.505`, `1000000.01`, `abc`, `""`, `1.2.3`, whitespace; formatting; sum of many max values doesn't overflow |
| Budget (R6) | Worked example from FINANCIAL_RULES; no budget set; carry-forward across months and across years; R negative (over budget); starting balance excluded from monthly income but included in T; S = min(R, F) with each side smaller; daily guide on the last day of month, in February 28/29 |
| Transactions (R4) | Backdating allowed; future rejected; date before 2000 rejected; editing moves the amount between months; deletion effect on totals |
| Categories (R5) | Duplicate name (case-insensitive) rejected; delete unused → removed; delete used → archived; protected categories can't be removed |
| Goals (R7) | Progress floor + cap; allocate > F rejected; allocate beyond target rejected; withdraw > saved rejected; reversal; conservation `F + Σ saved = T` after random operation sequences (property-style loop with a fixed seed); completion first time only; target lowered below saved; goal deletion returns money |
| Weekly (R8) | Week Mon–Sun; week spanning Dec→Jan; target carry-forward; negative actual → 0%; reached exactly at target |
| Calendar (R9) | Each status; boundaries at exactly 85% and exactly 100%; no budget; future days; saved overrides pace |
| Streak (R10) | Same-day duplicates; gap of one day breaks; today not yet active keeps yesterday's streak; across month/year; backdated transactions don't create activity; longest streak |
| Rewards (R10) | Each reward key granted once; milestone 3/7/30; editing/deleting does not remove coins |
| Affordability (R12) | All four outcomes with boundaries (`p = S`, `p = R`, `p = F`, `R − p = B/10`); weekly target effect; no side effects |
| Currency (R11) | Totals exclude other-currency records; switching back includes them again; no amount ever changes |

## 3. Database test scenarios

Insert/read each entity; transaction persists after closing and reopening a file-based database (the "app restart" test); update changes only the target row; delete affects only the intended row; `RESTRICT` blocks deleting a used category; `CASCADE` removes a goal's allocations; unique `rewardKey` ignores duplicates; unique `reversesAllocationId`; allocation limit check inside `withTransaction` under two concurrent attempts; seed categories present exactly once; migration tests from M1's v1 onward whenever the schema changes.

## 4. UI test flows (Compose)

| # | Flow | Milestone |
| --- | --- | --- |
| U1 | App opens; bottom-bar navigation works | M1 |
| U2 | Complete onboarding; restart → onboarding not shown again | M6 |
| U3 | Add an expense via quick-add | M2 |
| U4 | Dashboard totals update after U3 | M2 |
| U5 | Validation: empty/zero/too-large amount shows inline error | M2 |
| U6 | Calendar: navigate to the day, find the transaction from U3 | M3 |
| U7 | Create a savings goal | M4 |
| U8 | Allocate to the goal; progress text updates | M4 |
| U9 | Edit a transaction, then delete it with confirmation | M2 |
| U10 | Can I afford it? → "Not now" creates no transaction | M5 |
| U11 | Daily check-in twice → streak increases once | M5 |
| U12 | Rotation keeps entered form data | M2 |

## 5. Manual test checklist (for a non-developer)

Each item will be expanded in M2–M6 with the format below. Example:

> **MT-03 Add an expense**
> **Start:** app installed, onboarding finished, budget 500 RON, no transactions.
> **Do:** tap the round **+** button → type `12.50` → choose **Food 🍔** → tap **Save expense**.
> **Expect:** you return to Home; "Expenses this month" shows 12.50 RON; "Available to spend" dropped by 12.50.
> **Failure looks like:** the numbers don't change, the app closes, or a different amount appears.

### M2 manual checks (written 2026-11-23)

> **MT-01 Install and open**
> **Start:** app not installed. **Do:** install the debug APK (README → "Build and run") and open PockBloom.
> **Expect:** Home opens with "Hi there! 👋", the logo, a "Set your monthly budget" card, income and expenses 0.00 RON and "No transactions yet".
> **Failure looks like:** the app closes, a blank screen, or numbers other than 0.00.

> **MT-03 Add an expense**
> **Start:** budget 500 RON, no transactions. **Do:** tap **+** → type `12.50` → tap **🍔 Food** → tap **Save expense**.
> **Expect:** back on Home; "Expenses this month" 12.50 RON; "487.50 RON left in your monthly plan"; the bar shows 2%; the transaction is listed under Recent transactions as "−12.50 RON".
> **Failure looks like:** numbers don't change, a different amount appears, or the app closes.

> **MT-04 Add income**
> **Do:** tap **+** → **Income** → `200` → **💵 Allowance** → **Save income**.
> **Expect:** "Income this month" 200.00 RON; "Available to spend" becomes 187.50 RON (200 − 12.50, still within the 487.50 left in the budget).

> **MT-05 Edit and delete**
> **Do:** tap the Food transaction → **Edit** → change the amount to `20` → **Save expense**. Then **Delete** → **Delete** in the dialog.
> **Expect:** after editing, details show −20.00 RON and Home totals change; after deleting, the transaction is gone and the totals return to their previous values. Cancel in the dialog keeps it.

> **MT-06 Categories**
> **Do:** Profile → Categories → **Add category** → name `Snacks`, emoji 🍿 → **Save**. Then add another named `snacks`. Then remove **Beauty** after logging one Beauty expense.
> **Expect:** Snacks appears; the second one shows "You already have a category with this name."; Beauty moves to "Archived (kept for past transactions)" and the Beauty expense still shows "Beauty (archived)". "Other" has no bin icon.

> **MT-07 Over budget message**
> **Start:** budget 500 RON and no expenses this month. **Do:** add an expense of `600`.
> **Expect:** "Over budget by 100.00 RON" with an arrow icon and "You're a little over budget. Let's make a plan!"; available to spend 0.00 RON. The expense is saved anyway.

> **Validation (U5)**
> **Do:** tap **+** and tap **Save expense** with no amount; then try `0`, `12.505` and `1000001`.
> **Expect:** a message under the amount for each case and a "Please choose a category." message; nothing is saved.

> **MT-20 Rotation** — type an amount and description, rotate the phone. **Expect:** what you typed is still there.
> **MT-21 Largest font** — Android Settings → Display → Font size → largest. **Expect:** Home and the add form remain readable and scrollable; nothing is cut off.
> **MT-24 Restart keeps data** — add a transaction, close the app from Recents, open it again. **Expect:** the transaction and totals are still there.

### M3 manual checks (written 2026-11-23)

> **MT-08 Calendar and day details**
> **Start:** budget 500 RON, one Food expense of 12.50 today (MT-03). **Do:** tap **Calendar**. Tap today's date.
> **Expect:** the current month, Monday first; today is filled lilac with a green ✓ under it. Below: today's full date, "✓ On track", "Expenses: 12.50 RON", and the Food row. Tapping the row opens its details.
> **Then:** tap **+** → `120` → **🥂 Outings** → tap the date → pick the 1st of this month → **Save expense**. Back on the Calendar, tap the 1st.
> **Expect:** the 1st shows a coral ↑ and "Over plan" (120 is more than the plan for the 1st). Tap **‹**: the previous month opens on its 1st and **Today** appears; tap **Today** to come back. **›** is greyed out on the current month.
> **Failure looks like:** the transaction is missing, the wrong day is marked, a marker without a label, or the app closes.

> **MT-09 Weekly target**
> **Do:** on the Calendar, scroll to **Weekly savings target** → **Set a weekly target** → type `0` → **Save target**; then `70` → **Save target**.
> **Expect:** `0` shows "The amount needs to be more than 0." and stays on the screen; after `70`, the card shows "0.00 RON of 70.00 RON", 0% and "70.00 RON to go this week". Tap a day of a previous week: its card shows no target and no buttons. Back on today: **Edit target** → **Remove target** shows "No weekly target yet" again.
> **Failure looks like:** the target doesn't appear, shows on past weeks after being set this week, or 0 is accepted.

> **MT-21 (M3) Largest font** — with the largest font size, the Calendar shows one-letter weekday names, every day number fits its circle and markers stay visible.

### M4 manual checks (written 2026-11-23)

> **MT-10 Create a goal with a photo**
> **Start:** a few photos in the phone's gallery; income of 350 RON logged (MT-04). **Do:** tap **Goals** → **New goal** → name `Headphones`, amount `200` → **Choose a photo** → pick a photo (tap **Done** if your phone shows it) → **Save goal**.
> **Expect:** no permission question; the goal opens with your photo, "0.00 RON of 200.00 RON", 0% and "200.00 RON to go". Back on Goals the tile shows the photo, slightly faded. Also try **Save goal** with no name: "Give your goal a name."
> **Failure looks like:** a permission request, the app closes, the photo is missing or another photo appears.

> **MT-11 Photo deleted from the gallery** — after MT-10, delete that photo in the Photos/Gallery app, then reopen PockBloom. **Expect:** the goal still shows the photo.

> **MT-12 Add to goal, undo and take out**
> **Start:** MT-10 done (income 350 RON, goal Headphones 200 RON, nothing saved).
> 1. Open Headphones → **Add to goal** → type `250` → **Set aside**. **Expect:** "That's more than this goal still needs." and nothing saved.
> 2. Change it to `100` → **Set aside**. **Expect:** "Your dream just got a little closer! 🌱". Tap **Done**: "100.00 RON of 200.00 RON", 50%, "100.00 RON to go". Goals shows "Free to set aside: 250.00 RON"; Home shows "Set aside for goals: 100.00 RON" and the tracked balance is still 350.00 RON.
> 3. In **Savings history** tap **Undo** next to "+100.00 RON" → **Undo**. **Expect:** saved goes back to 0.00 RON; the history keeps "+100.00 RON … Undone" and adds "−100.00 RON · Undo of an earlier amount".
> 4. **Add to goal** `100` again, then **Take out** → `120` → **Take out**. **Expect:** "That's more than is saved in this goal." Change it to `20`: "Done! 20.00 RON went back to your free balance."; the goal shows 80.00 RON, Goals shows free 270.00 RON.
> 5. Open **Calendar**: today shows 🌱 "Saved", and the weekly card counts the money set aside today.
> **Failure looks like:** free balance + all goals not equal to the tracked balance on Home, money set aside beyond the free balance, or an entry disappearing from the history.

> **MT-13 Goal completion** — add exactly what is still needed. **Expect:** after **Done**, a mint card "You did it! Your goal is officially blooming! 🎉" with a gently growing 🌼; **Yay!** closes it; the goal shows "Completed 🌼" and **Add to goal** is greyed out. Repeat with Android Settings → Accessibility → **Remove animations** on: the card appears without motion. Then delete the goal (bin icon): the dialog says how much goes back to your free balance, and Goals shows it there.

### M5 manual checks (written 2026-11-23)

> **MT-14 Streak and daily check-in**
> **Start:** fresh install, nothing logged today. **Do:** on Home, find **Your streak**. Tap **Daily check-in**.
> **Expect:** before: "No streak yet" and a green **Daily check-in** button. After: "🌱 1-day streak", "Longest streak: 1 day", "Checked in today ✓" and "Nice! Today counts for your streak. +5 coins 🪙". Open **Rewards**: the same streak, "🪙 5 coins", "Daily activity … +5 coins" under Recent rewards, every badge "Not yet".
> **Then:** add an expense (MT-03). **Expect:** Rewards shows 15 coins and **First Step: Earned**; the streak is still 1 day (one day counts once).
> **Then:** add an expense dated last week. **Expect:** the streak doesn't grow; last week doesn't become a streak day.
> **Next days (optional):** check in on three days in a row. **Expect:** day 3 shows "3-day streak", +20 coins and **3-Day Sprout: Earned**. Skip a day: Home shows "A fresh start is always possible. Your progress still counts."; coins, badges and the longest streak stay.
> **Failure looks like:** the streak grows twice in one day, coins appear twice for the same thing, or a badge disappears.

> **MT-15 Can I afford it?**
> **Start:** budget 500 RON, income 600 RON, no expenses and nothing set aside this month. **Do:** on Home tap **Can I afford it?** (the outlined button) → name `Sneakers`, price `100` → **Check**.
> **Expect:** "Fits · This fits in your plan. You'd still have 400.00 RON left this month." and "Free balance after this purchase: 500.00 RON". Then change the price and tap **Check** each time:
> `470` → "Tight · It would leave only 30.00 RON for the rest of the month." `550` → "Over plan · It would put you 50.00 RON over your monthly plan." `700` → "More than free balance · Saving 100.00 RON more would get you there." With a weekly target set (MT-09), a line says whether this week's target is still reachable.
> **Then:** tap **Not now**. **Expect:** back on Home; no new transaction.
> **Then:** check `100` again and tap **Record this expense**. **Expect:** the add form opens with 100.00 and "Sneakers" filled in; nothing is saved until you choose a category and tap **Save expense**.
> **Failure looks like:** a transaction appears without pressing Save, the message sounds like a verdict ("you can't afford this"), or the numbers don't match Home.

### M6 manual checks (written 2026-11-23)

> **MT-02 Onboarding**
> **Start:** app just installed (or after MT-18). **Do:** open PockBloom → **Let's start** → nickname `Ana`, keep **RON** → **Next** → budget `500`, money right now `350` → **Next** → goal `Headphones`, `200` → **Finish**.
> **Expect:** Home says "Hi, Ana! 👋", available to spend 350.00 RON, income this month 0.00 RON, tracked balance 350.00 RON; Goals shows Headphones. Close the app from Recents and open it again: Home opens directly, no setup. Also try: rotate the phone on step 2 (the nickname stays), type `0` as budget (a message appears and you stay on the step), **Skip for now** on step 4 (no goal is created).
> **Failure looks like:** the setup appears again after restarting, the starting balance shows as income this month, or a goal is created after skipping.

> **MT-16 Currency change**
> **Start:** at least one transaction in RON. **Do:** Profile → **Currency** → **EUR**.
> **Expect:** "Switch to EUR?" with "Your existing records stay in RON and won't be converted…". **Cancel** keeps RON. **Switch to EUR**: "Done! Totals now use EUR."; Home shows 0.00 EUR totals; All transactions still lists the RON entries with their own amounts and "not included in totals". Switch back to RON: the totals return.
> **Failure looks like:** any amount changes, or RON records are added into EUR totals.

> **MT-17 Export**
> **Do:** Profile → **Export my data** → Android's save screen opens (no permission question) → **Save**.
> **Expect:** "Your data was saved. ✓". The file `pockbloom-export-<date>.json` is in the chosen folder; opened in a text app it lists your transactions with amounts in bani/cents (`"amountMinor": 1250` for 12.50).
> **Failure looks like:** a permission request, an error message, or an empty file.

> **MT-18 Delete all data**
> **Do:** Profile → **Delete all data** → **Cancel** (nothing happens); again → **Continue** → "Are you sure?" → **Delete everything**.
> **Expect:** the first-start setup appears; after finishing it, there are no transactions, goals, coins or badges.
> **Failure looks like:** anything from before is still there, or only one confirmation is asked.

> **MT-19 Demo mode**
> **Start:** some of your own data (note the tracked balance on Home). **Do:** Profile → **Demo mode** → **Show sample data**.
> **Expect:** a red "Demo mode · sample data" banner; Home shows sample numbers (for example 670.00 tracked, 150.00 available), a 4-day streak, Goals shows New headphones, Summer trip and Concert ticket (completed). Add an expense in demo mode. Then Profile → **Demo mode** → **Back to my data**.
> **Expect:** the banner disappears and your own numbers are back exactly as noted; the demo expense isn't in your data. Turning demo on again shows fresh sample data without your demo expense.
> **Failure looks like:** sample data mixed into your own data, or your data changed.

> **MT-22 Small screen** — Android Settings → Display → Display size → largest (or a small phone). **Expect:** every screen scrolls, nothing is cut off, the bottom bar labels fit.
> **MT-23 TalkBack** — Android Settings → Accessibility → TalkBack on. Move through Home, Calendar, Goals and Rewards. **Expect:** amounts, statuses ("On track", "Over plan", "Saved"), badges ("First Step badge, earned") and buttons are read out; nothing is announced only as "button" without a name.

Planned items: MT-01 install & open, MT-02 onboarding, MT-03 add expense, MT-04 add income, MT-05 edit/delete, MT-06 categories, MT-07 over budget message, MT-08 calendar & day details, MT-09 weekly target, MT-10 create goal with photo, MT-11 photo deleted from gallery afterwards, MT-12 allocate/withdraw, MT-13 goal completion animation (and with "Remove animations" on), MT-14 streak & check-in, MT-15 Can I afford it, MT-16 currency change, MT-17 export, MT-18 delete all data, MT-19 demo mode, MT-20 rotation, MT-21 largest font size, MT-22 small screen, MT-23 TalkBack reads statuses, MT-24 restart keeps data.

## 6. Error-handling coverage (from MASTER_PROMPT §11.E)

| Case | Covered by |
| --- | --- |
| Empty input, invalid amount, very large amount | Money unit tests, U5, MT-03 |
| No transaction history / no goals | Empty-state UI checks, MT-01 |
| Missing or inaccessible image | GoalImageStore test, MT-11 |
| App restart | DB restart test, U2, MT-24 |
| Device rotation | U12, MT-20 |
| Small screen, large font | MT-21, MT-22, Compose tests at font scale 2.0 |
| Changing calendar months | Calendar unit tests, U6 |
| Permission denial | Photo picker needs no permission; picker cancel tested in MT-10 |

## 7. Verification per milestone

| Milestone | Must pass before reporting done |
| --- | --- |
| M1 | assembleDebug, lintDebug, Money unit tests, DB smoke + seed test, U1, APK launches on emulator |
| M2 | M1 + R4/R5/R6 unit tests, transaction & category DB tests, U3–U5, U9, U12 |
| M3 | M2 + R8/R9 tests, U6 |
| M4 | M3 + R7 tests incl. conservation, goal DB tests, U7–U8 |
| M5 | M4 + R10/R12 tests, reward DB tests, U10–U11 |
| M6 | Everything + U2, R11 tests, full manual checklist on emulator |
