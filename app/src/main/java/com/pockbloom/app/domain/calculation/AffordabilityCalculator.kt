package com.pockbloom.app.domain.calculation

import com.pockbloom.app.domain.money.Money

/** The four R12 outcomes, plus one for users who haven't set a budget yet (DECISIONS D11). */
sealed interface AffordabilityOutcome {
    /** `p ≤ S` and `R − p ≥ B / 10`. */
    data class Comfortable(val leftThisMonth: Money) : AffordabilityOutcome

    /** `p ≤ S` and `R − p < B / 10`. */
    data class Tight(val leftThisMonth: Money) : AffordabilityOutcome

    /** `p > R` and `p ≤ F`: the purchase would put the user [overBy] past the monthly plan. */
    data class OverPlan(val overBy: Money) : AffordabilityOutcome

    /** `p > F`: [missing] more would need to be saved first. */
    data class MoreThanFree(val missing: Money) : AffordabilityOutcome

    /** No budget was ever set, so only the free balance can be compared (`p ≤ F`). */
    data object NoBudget : AffordabilityOutcome
}

/** R12.1: the current week has a target that isn't reached yet. */
data class WeeklyEffect(
    /** What is still missing to reach this week's target. */
    val remainingToTarget: Money,
    /** `F − p ≥ remainingToTarget`. */
    val stillCovered: Boolean,
)

data class AffordabilityResult(
    val price: Money,
    val outcome: AffordabilityOutcome,
    /** R12.1: `F − p`; can be negative. */
    val freeAfter: Money,
    val weekly: WeeklyEffect?,
)

/**
 * FINANCIAL_RULES R12. A pure calculation: it reads the month and week summaries and records nothing
 * (R12.2). The wording is chosen by the UI, always as guidance, never as a verdict (R12.3).
 */
object AffordabilityCalculator {

    fun evaluate(price: Money, month: MonthSummary, week: WeekSummary?): AffordabilityResult {
        require(price.isPositive) { "Prices are validated as positive before reaching the rules (R1.4)" }
        val free = month.freeBalance
        val budget = month.budget
        val remaining = month.remaining
        val outcome = when {
            price > free -> AffordabilityOutcome.MoreThanFree(price - free)
            budget == null || remaining == null -> AffordabilityOutcome.NoBudget
            price > remaining -> AffordabilityOutcome.OverPlan(price - remaining)
            // Here p ≤ R and p ≤ F, so p ≤ S = max(0, min(R, F)).
            remaining - price >= Money(budget.minor / 10) -> AffordabilityOutcome.Comfortable(remaining - price)
            else -> AffordabilityOutcome.Tight(remaining - price)
        }
        val freeAfter = free - price
        val weekly = week
            ?.takeIf { it.hasTarget && !it.isReached }
            ?.remainingToTarget
            ?.let { WeeklyEffect(it, stillCovered = freeAfter >= it) }
        return AffordabilityResult(price, outcome, freeAfter, weekly)
    }
}
