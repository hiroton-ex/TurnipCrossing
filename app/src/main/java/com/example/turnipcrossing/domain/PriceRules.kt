package com.example.turnipcrossing.domain

data class PriceStats(
    val atLeast500: Int,
    val atLeast600: Int,
    val from500to599: Int,
)

object PriceRules {
    const val MIN_BELLS = 1
    const val MAX_BELLS = 999

    fun maxOf(prices: List<Int?>): Int? = prices.filterNotNull().maxOrNull()

    fun stats(maxPrices: List<Int?>): PriceStats {
        val values = maxPrices.filterNotNull()
        return PriceStats(
            atLeast500 = values.count { it >= 500 },
            atLeast600 = values.count { it >= 600 },
            from500to599 = values.count { it in 500..599 },
        )
    }
}

fun parseBellInput(text: String): Int? {
    val trimmed = text.trim()
    if (trimmed.isEmpty()) return null
    return trimmed.toIntOrNull()
}

fun isValidBellInput(text: String): Boolean {
    val trimmed = text.trim()
    if (trimmed.isEmpty()) return true
    val value = trimmed.toIntOrNull() ?: return false
    return value in PriceRules.MIN_BELLS..PriceRules.MAX_BELLS
}
