package com.example.turnipcrossing.domain

data class OcrToken(
    val text: String,
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int,
) {
    val centerX: Int get() = (left + right) / 2
    val centerY: Int get() = (top + bottom) / 2
    val height: Int get() = (bottom - top).coerceAtLeast(1)
}

object TurnipLogParser {
    private val datePattern = Regex("""\d{1,2}/\d{1,2}""")
    private val pricePattern = Regex("""\d{1,3}""")

    fun parse(tokens: List<OcrToken>, imageHeight: Int): List<Int?> {
        val normalized = tokens.map { it.copy(text = normalize(it.text)) }
        val prices = normalized.mapNotNull { token ->
            val value = token.text.takeIf { pricePattern.matches(it) }?.toIntOrNull() ?: return@mapNotNull null
            if (value in PriceRules.MIN_BELLS..PriceRules.MAX_BELLS) token to value else null
        }
        if (prices.isEmpty()) return List(12) { null }

        val am = normalized.firstOrNull { isAm(it.text) }
        val pm = normalized.firstOrNull { isPm(it.text) }
        val rows = if (am != null && pm != null && pm.centerY > am.centerY) {
            val tolerance = ((pm.centerY - am.centerY) / 2).coerceAtLeast(am.height)
            listOf(
                prices.filter { kotlin.math.abs(it.first.centerY - am.centerY) <= tolerance && it.first.centerX > am.left },
                prices.filter { kotlin.math.abs(it.first.centerY - pm.centerY) <= tolerance && it.first.centerX > pm.left },
            )
        } else {
            fallbackRows(prices, imageHeight)
        }
        if (rows.all { it.isEmpty() }) return List(12) { null }

        val columns = columnCenters(normalized, rows)
        if (columns.isEmpty()) return List(12) { null }
        val result = MutableList<Int?>(12) { null }
        rows.forEachIndexed { row, cells ->
            cells.forEach { (token, value) ->
                val column = columns.indices.minBy { kotlin.math.abs(columns[it] - token.centerX) }
                if (column in 0..5) result[column * 2 + row] = value
            }
        }
        return result
    }

    private fun fallbackRows(
        prices: List<Pair<OcrToken, Int>>,
        imageHeight: Int,
    ): List<List<Pair<OcrToken, Int>>> {
        val usable = prices.filter { it.first.centerY > imageHeight * 0.2f }
        if (usable.isEmpty()) return listOf(emptyList(), emptyList())
        val sorted = usable.sortedBy { it.first.centerY }
        val rows = mutableListOf<MutableList<Pair<OcrToken, Int>>>()
        sorted.forEach { cell ->
            val row = rows.lastOrNull()
            val tolerance = (cell.first.height * 1.4f).toInt().coerceAtLeast(12)
            if (row != null && kotlin.math.abs(row.map { it.first.centerY }.average() - cell.first.centerY) <= tolerance) {
                row += cell
            } else {
                rows += mutableListOf(cell)
            }
        }
        val substantial = rows.filter { it.size >= 2 }.sortedBy { row -> row.map { it.first.centerY }.average() }
        val chosen = substantial.takeLast(2)
        return when (chosen.size) {
            2 -> chosen
            1 -> listOf(chosen[0], emptyList())
            else -> listOf(emptyList(), emptyList())
        }
    }

    private fun columnCenters(
        tokens: List<OcrToken>,
        rows: List<List<Pair<OcrToken, Int>>>,
    ): List<Int> {
        val dates = tokens.filter { datePattern.matches(it.text) }.sortedBy { it.centerX }
        if (dates.size in 2..6) return dates.map { it.centerX }
        val xs = rows.flatten().map { it.first.centerX }.sorted()
        if (xs.isEmpty()) return emptyList()
        val clusters = mutableListOf<MutableList<Int>>()
        xs.forEach { x ->
            val cluster = clusters.lastOrNull()
            if (cluster != null && x - cluster.average() <= 28) cluster += x else clusters += mutableListOf(x)
        }
        return clusters.map { it.average().toInt() }.take(6)
    }

    private fun isAm(text: String): Boolean = text == "AM" || text == "午前"
    private fun isPm(text: String): Boolean = text == "PM" || text == "午後"

    private fun normalize(raw: String): String {
        val builder = StringBuilder()
        raw.trim().forEach { ch ->
            builder.append(
                when (ch) {
                    in '０'..'９' -> '0' + (ch - '０')
                    '／' -> '/'
                    else -> ch
                },
            )
        }
        return builder.toString().uppercase().replace(" ", "")
    }
}
