package com.nazrul.nextrack.features.work.data

data class WorkFilter(
    val status: String? = null,
    val category: String? = null,
    val clientId: Long? = null,
    val fromDate: Long? = null,
    val toDate: Long? = null,
    val minIncome: Double? = null,
    val maxIncome: Double? = null,
    val search: String? = null,
    val sortBy: WorkSortType = WorkSortType.DATE_DESC
)

enum class WorkSortType(val value: String) {
    DATE_DESC("DATE_DESC"),
    DATE_ASC("DATE_ASC"),
    INCOME_DESC("INCOME_DESC"),
    INCOME_ASC("INCOME_ASC")
}
