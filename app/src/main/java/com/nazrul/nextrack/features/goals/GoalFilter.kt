package com.nazrul.nextrack.features.goals

data class GoalFilter(
    val status: String? = null,
    val sortBy: GoalSortType = GoalSortType.DATE_DESC
)

enum class GoalSortType {
    DATE_DESC,
    DATE_ASC,
    AMOUNT_DESC,
    AMOUNT_ASC,
    PROGRESS_DESC
}
