# PockBloom — User Guide

**Applies to:** the current development build (milestone M2). Features from later milestones are marked as coming.

PockBloom helps you plan your money. Everything you see is based only on what you log yourself. The app never connects to a bank and never moves real money.

## The Home screen

| What you see | What it means |
| --- | --- |
| **Available to spend** | How much you can still spend this month without going over your plan or beyond the money you've logged. It's the smaller of "left in your monthly plan" and your free balance, and never below 0. |
| **About X per day** | A guide: your available-to-spend amount divided by the days left in the month, today included. It's hidden when there is nothing available. |
| **Monthly budget** bar | How much of this month's budget you've spent, as a bar, a percentage and text ("Spent 12.50 RON of 500.00 RON"). |
| **X left in your monthly plan** | Budget minus this month's expenses. If you go over, you'll see "Over budget by X" with an arrow icon and the message "You're a little over budget. Let's make a plan!" Spending is never blocked. |
| **Income / Expenses this month** | Totals for the current calendar month. A starting balance doesn't count as income. |
| **Tracked balance** | All income you've logged minus all expenses. It's a plan, not a bank balance. If it drops below zero, the app suggests that some income may not be logged yet. |
| **Recent transactions** | Your five newest entries. Tap one to see details. **See all** opens the full list. |

If you haven't set a budget yet, Home shows **Set your monthly budget** instead of the budget numbers.

**Why is "Available to spend" 0.00 although my budget isn't used up?** Your budget is a plan, not money. PockBloom only counts money you've logged as income. If you haven't logged any, Home says "Log the money you have (income) to see how much you can spend." Tap **Add income** and enter the money you have.

## Set your monthly budget

1. On Home, tap **Set budget**. You can also go to **Profile → Monthly budget**.
2. Type the amount you plan to spend this month, for example `500`.
3. Tap **Save budget**.

The budget is saved for the current month. Following months reuse it until you change it. Past months keep the budget they had.

## Add an expense or income

1. Tap the round **+** button.
2. Choose **Expense** or **Income** at the top.
3. Type the amount, for example `12.50` or `12,50`. Use at most 2 decimals.
4. Tap a category. The last category you used is already selected.
5. The date is today. To log something from an earlier day, tap **Change date**. Future dates can't be picked.
6. Optionally add a description (up to 120 characters).
7. Tap **Save expense** or **Save income**.

If something is missing or wrong, a friendly message appears under the field and nothing is saved.

## See, edit or delete a transaction

- Tap a transaction on Home or in **All transactions** to open its details.
- Tap **Edit** to change it. All totals update, including past months.
- Tap **Delete**, then confirm. Only that transaction is removed.

## All transactions and filters

Open it from Home (**See all**) or from **Profile → All transactions**. Filter by:
- **Type:** All, Expense or Income
- **Period:** This month, Last month, This year or All time
- **Category**

The line above the list shows the income and expense totals of what's shown.

## Categories

Go to **Profile → Categories**. Switch between **Expense** and **Income** at the top.
- **Add category:** type a name and pick or type one emoji.
- **Edit (pencil):** rename it or change its emoji. Past transactions show the new name.
- **Remove (bin):** if no transaction uses the category, it is deleted. If transactions use it, it is **archived**: it disappears from the list for new entries, but past transactions keep it.
- "Other" can't be removed, so there is always a category to use.

## The Calendar

Tap **Calendar** in the bottom bar.
- Use **‹** and **›** to change the month; **Today** brings you back. You can go back to January 2000, but not past the current month.
- Tap a day to see its income, expenses and transactions underneath. Tap a transaction to open it.
- Small markers show how your spending is going compared with your monthly plan so far (the budget spread evenly over the month):
  - ✓ **On track**: you've spent up to 85% of the plan for that point of the month.
  - **!** **Near your limit**: between 85% and 100%.
  - ↑ **Over plan**: above the plan so far. You can still adjust!
  - 🌱 **Saved**: you set money aside for a goal that day.
  - • **Activity**: something was logged, but no monthly budget is set.
- Days with nothing logged and days that haven't happened yet have no marker. "What the markers mean" at the bottom repeats this in the app.

## Weekly savings target

On the Calendar, the green card shows the savings target for the week (Monday to Sunday) of the day you selected.
- Tap **Set a weekly target**, type an amount and tap **Save target**. It applies to this week and the next ones; past weeks keep the target they had.
- **Edit target** changes it, **Remove target** turns it off from this week on.
- Progress counts the money you set aside for your goals during that week (see Goals below).
- A target is a plan, not money moving anywhere.

## Goals (Vision Board)

Tap **Goals** in the bottom bar.
- **New goal**: type what you're saving for and the target amount. Optionally pick a target date and **Choose a photo** (Android's photo picker opens; PockBloom only sees the photo you pick). Tap **Save goal**.
- The photo is copied into PockBloom, so it stays even if you delete it from your gallery. It looks a bit faded at first and gets more colorful as the goal fills up.
- Tap a goal to open it:
  - **Add to goal**: set money aside. You can set aside up to your **free balance** (money you've logged that isn't set aside yet) and up to what the goal still needs.
  - **Take out**: put money back into your free balance, up to what is saved in the goal.
  - **Undo** next to an entry in the savings history puts that amount back. Both entries stay in the history.
  - The pencil edits the goal; the bin deletes it. The money saved in it goes back to your free balance.
- When a goal reaches its target you'll see "You did it! Your goal is officially blooming! 🎉". Want to buy it? Take the money out, then record the expense with **+**.
- Setting money aside is a plan inside PockBloom. No real money moves anywhere.
- Home shows your free balance, how much you've set aside in total and your first active goal.

## Coming in later updates

- Streaks, badges and "Can I afford it?" (M5)
- Onboarding, nickname, currency, privacy, export, delete all data and demo mode (M6)
