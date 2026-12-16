package com.example.turnipcrossing.ui.export

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import com.example.turnipcrossing.R
import com.example.turnipcrossing.data.db.IslandSetEntity
import com.example.turnipcrossing.data.db.StalkRecordEntity
import com.example.turnipcrossing.data.db.UserEntity
import com.example.turnipcrossing.data.db.highestPrice
import com.example.turnipcrossing.data.db.matchesSet
import com.example.turnipcrossing.data.db.sellPrices
import com.example.turnipcrossing.domain.PriceRules
import com.example.turnipcrossing.domain.PriceStats
import com.example.turnipcrossing.util.formatIsoDate
import java.util.Locale
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

enum class CardAspect { FOUR_THREE, SIXTEEN_NINE }

data class ExportStyle(
    val dark: Boolean = false,
    val landscape: Boolean = false,
    val aspect: CardAspect = CardAspect.FOUR_THREE,
)

fun renderStatsCard(
    context: Context,
    user: UserEntity,
    records: List<StalkRecordEntity>,
    accent: Int,
    showX: Boolean,
    sets: List<IslandSetEntity> = emptyList(),
    style: ExportStyle = ExportStyle(),
    periodLabel: String? = null,
): Bitmap {
    val stats = PriceRules.stats(records.map { it.highestPrice() })
    val withPrice = records.count { it.highestPrice() != null }
    val poster = Poster(accent, style.dark, style.landscape, style.aspect)
    poster.header(context.getString(R.string.counts_title), user.nickname)
    if (!periodLabel.isNullOrBlank()) {
        poster.gap(8f)
        poster.body(periodLabel)
    }
    poster.gap(36f)
    val countItems = listOf(
        context.getString(R.string.stat_500) to context.getString(R.string.times, stats.atLeast500),
        context.getString(R.string.stat_600) to context.getString(R.string.times, stats.atLeast600),
        context.getString(R.string.stat_mid) to context.getString(R.string.times, stats.from500to599),
    )
    if (style.landscape) poster.statRow(countItems) else countItems.forEach { poster.stat(it.first, it.second) }
    poster.gap(12f)
    poster.body(context.getString(R.string.stats_note))
    poster.body(context.getString(R.string.stats_caption, withPrice, records.size))
    if (sets.isNotEmpty()) {
        poster.gap(16f)
        poster.body(context.getString(R.string.counts_by_set), bold = true)
        sets.forEach { set ->
            val line = listOf(set.islandName, set.playerName).filter { it.isNotBlank() }.joinToString(" / ")
            if (line.isBlank()) return@forEach
            val setStats = PriceRules.stats(records.filter { it.matchesSet(set) }.map { it.highestPrice() })
            poster.meta(line, countSummary(context, setStats))
        }
        val other = records.filter { record -> sets.none { record.matchesSet(it) } }
        if (other.isNotEmpty()) {
            poster.meta(
                context.getString(R.string.counts_other),
                countSummary(context, PriceRules.stats(other.map { it.highestPrice() })),
            )
        }
    }
    if (showX && user.xUsername.isNotBlank()) poster.meta("X", "@${user.xUsername}")
    poster.gap(28f)
    poster.footer(context.getString(R.string.app_name))
    return poster.finish()
}

fun renderStalkCard(
    context: Context,
    user: UserEntity?,
    record: StalkRecordEntity,
    accent: Int,
    style: ExportStyle = ExportStyle(),
): Bitmap {
    val locale = context.resources.configuration.locales[0] ?: Locale.getDefault()
    val days = listOf(
        R.string.monday, R.string.tuesday, R.string.wednesday,
        R.string.thursday, R.string.friday, R.string.saturday,
    ).map { context.getString(it) }
    val am = context.getString(R.string.am)
    val pm = context.getString(R.string.pm)
    val prices = record.sellPrices()
    val highest = record.highestPrice()
    val poster = Poster(accent, style.dark, style.landscape, style.aspect)
    poster.header(context.getString(R.string.record_detail), user?.nickname.orEmpty())
    poster.gap(28f)
    poster.meta(context.getString(R.string.real_date), formatIsoDate(record.realDate, locale))
    if (record.gameDate.isNotBlank()) {
        poster.meta(context.getString(R.string.game_date), formatIsoDate(record.gameDate, locale))
    }
    if (record.islandName.isNotBlank()) poster.meta(context.getString(R.string.island_name), record.islandName)
    if (record.playerName.isNotBlank()) poster.meta(context.getString(R.string.player_name), record.playerName)
    if (record.location.isNotBlank()) poster.meta(context.getString(R.string.location), record.location)
    if (record.memo.isNotBlank()) poster.meta(context.getString(R.string.memo), record.memo)
    poster.meta(
        context.getString(R.string.buy_price),
        record.buyPrice?.let { context.getString(R.string.bells_value, it) }
            ?: context.getString(R.string.not_entered),
    )
    poster.gap(16f)
    poster.body(context.getString(R.string.price_pattern), bold = true)
    poster.gap(8f)
    if (style.landscape) {
        poster.priceBoard(days, am, pm, prices, highest, context.getString(R.string.not_entered))
    } else {
        days.forEachIndexed { index, day ->
            poster.priceRow(
                day = day,
                amLabel = am,
                pmLabel = pm,
                am = prices[index * 2],
                pm = prices[index * 2 + 1],
                highest = highest,
                empty = context.getString(R.string.not_entered),
            )
        }
    }
    poster.gap(20f)
    poster.highlight(
        context.getString(R.string.highest_price),
        highest?.let { context.getString(R.string.bells_value, it) }
            ?: context.getString(R.string.not_entered),
    )
    if (style.landscape) {
        poster.pairedImages(
            context.getString(R.string.shop_screenshot),
            record.shopShotPath,
            context.getString(R.string.portal_screenshot),
            record.portalShotPath,
        )
    } else {
        poster.image(context.getString(R.string.shop_screenshot), record.shopShotPath)
        poster.image(context.getString(R.string.portal_screenshot), record.portalShotPath)
    }
    poster.gap(24f)
    poster.footer(context.getString(R.string.app_name))
    return poster.finish()
}

private class Poster(
    accent: Int,
    dark: Boolean,
    private val landscape: Boolean,
    aspect: CardAspect,
) {
    private val width: Int
    private val canvasHeight: Int

    init {
        val longSide = 1920
        val shortSide = if (aspect == CardAspect.SIXTEEN_NINE) 1080 else 1440
        if (landscape) {
            width = longSide
            canvasHeight = shortSide
        } else {
            width = shortSide
            canvasHeight = longSide
        }
    }
    private val left = 56f
    private val right = width - 56f
    private val accent = accent
    private val onAccent = onColor(accent)
    private val ink = Color.parseColor(if (dark) "#E6EBE4" else "#1C241C")
    private val muted = Color.parseColor(if (dark) "#A8B0A6" else "#5C665C")
    private val paper = Color.parseColor(if (dark) "#121512" else "#F7F4EE")
    private val card = Color.parseColor(if (dark) "#1C211C" else "#FFFFFF")
    private val ops = mutableListOf<(Canvas) -> Unit>()
    private val recycle = mutableListOf<Bitmap>()
    private var y = 0f

    fun header(title: String, subtitle: String) {
        val top = y
        val height = if (subtitle.isBlank()) 180f else 230f
        ops += { canvas ->
            canvas.drawRect(0f, top, width.toFloat(), top + height, fill(accent))
        }
        y = top + 64f
        text(title, 54f, onAccent, bold = true, center = true)
        if (subtitle.isNotBlank()) text(subtitle, 36f, onAccent, center = true)
        y = top + height
    }

    fun gap(amount: Float) {
        y += amount
    }

    fun body(value: String, bold: Boolean = false) {
        text(value, 32f, ink, bold = bold)
        gap(8f)
    }

    fun meta(label: String, value: String) {
        text(label, 26f, muted, bold = true)
        text(value, 36f, ink)
        gap(14f)
    }

    fun stat(label: String, value: String) {
        val top = y
        val height = 150f
        ops += { canvas ->
            canvas.drawRoundRect(RectF(left, top, right, top + height), 28f, 28f, fill(card))
        }
        y = top + 28f
        text(label, 28f, muted, bold = true, inset = 28f)
        text(value, 52f, accent, bold = true, inset = 28f)
        y = top + height + 16f
    }

    fun highlight(label: String, value: String) {
        val top = y
        val height = 170f
        ops += { canvas ->
            canvas.drawRoundRect(RectF(left, top, right, top + height), 28f, 28f, fill(accent))
        }
        y = top + 32f
        text(label, 28f, onAccent, bold = true, center = true)
        text(value, 56f, onAccent, bold = true, center = true)
        y = top + height
    }

    fun priceRow(day: String, amLabel: String, pmLabel: String, am: Int?, pm: Int?, highest: Int?, empty: String) {
        val top = y
        val height = 92f
        text(day, 30f, ink, bold = true)
        val base = top
        val labelWidth = 200f
        val gap = 16f
        val cellWidth = (right - left - labelWidth - gap) / 2f
        cell(left + labelWidth, base, cellWidth, height, amLabel, am, highest, empty)
        cell(left + labelWidth + cellWidth + gap, base, cellWidth, height, pmLabel, pm, highest, empty)
        y = base + height + 12f
    }

    fun statRow(items: List<Pair<String, String>>) {
        val gap = 16f
        val colW = (right - left - gap * (items.size - 1)) / items.size
        val top = y
        val height = 180f
        items.forEachIndexed { index, (label, value) ->
            val x = left + index * (colW + gap)
            ops += { canvas ->
                canvas.drawRoundRect(RectF(x, top, x + colW, top + height), 28f, 28f, fill(card))
            }
            val labelPaint = paint(muted, 28f, true)
            val valuePaint = paint(accent, 52f, true)
            ops += { canvas ->
                canvas.drawText(label, x + 28f, top + 64f, labelPaint)
                canvas.drawText(value, x + 28f, top + 130f, valuePaint)
            }
        }
        y = top + height + 16f
    }

    fun priceBoard(
        days: List<String>,
        amLabel: String,
        pmLabel: String,
        prices: List<Int?>,
        highest: Int?,
        empty: String,
    ) {
        val gap = 12f
        val colW = (right - left - gap * (days.size - 1)) / days.size
        val top = y
        val height = 220f
        days.forEachIndexed { index, day ->
            val x = left + index * (colW + gap)
            val morning = prices[index * 2]
            val evening = prices[index * 2 + 1]
            ops += { canvas ->
                canvas.drawRoundRect(RectF(x, top, x + colW, top + height), 22f, 22f, fill(card))
            }
            val dayPaint = paint(ink, 28f, true)
            ops += { canvas -> canvas.drawText(day, x + 16f, top + 44f, dayPaint) }
            miniCell(x + 12f, top + 64f, colW - 24f, 64f, amLabel, morning, highest, empty)
            miniCell(x + 12f, top + 136f, colW - 24f, 64f, pmLabel, evening, highest, empty)
        }
        y = top + height
    }

    fun pairedImages(firstLabel: String, firstPath: String?, secondLabel: String, secondPath: String?) {
        val hasFirst = !firstPath.isNullOrBlank()
        val hasSecond = !secondPath.isNullOrBlank()
        if (!hasFirst && !hasSecond) return
        if (!hasFirst || !hasSecond) {
            image(if (hasFirst) firstLabel else secondLabel, if (hasFirst) firstPath else secondPath)
            return
        }
        val first = decode(firstPath!!) ?: return
        val second = decode(secondPath!!) ?: run {
            recycle += first
            image(firstLabel, firstPath)
            return
        }
        recycle += first
        recycle += second
        gap(20f)
        val labelPaint = paint(muted, 28f, true)
        val labelTop = y
        ops += { canvas ->
            canvas.drawText(firstLabel, left, labelTop + 32f, labelPaint)
            canvas.drawText(secondLabel, left + (right - left) / 2f + 8f, labelTop + 32f, labelPaint)
        }
        y = labelTop + 48f
        val top = y
        val height = 420f
        val gap = 16f
        val colW = (right - left - gap) / 2f
        drawCropped(first, RectF(left, top, left + colW, top + height))
        drawCropped(second, RectF(left + colW + gap, top, right, top + height))
        y += height
    }

    fun image(label: String, path: String?) {
        if (path.isNullOrBlank()) return
        val decoded = decode(path) ?: return
        recycle += decoded
        gap(20f)
        text(label, 28f, muted, bold = true)
        gap(8f)
        val top = y
        val height = 420f
        drawCropped(decoded, RectF(left, top, right, top + height))
        y += height
    }

    private fun drawCropped(bitmap: Bitmap, dst: RectF) {
        ops += { canvas ->
            canvas.save()
            canvas.clipRect(dst)
            val scale = max(dst.width() / bitmap.width, dst.height() / bitmap.height)
            val dw = bitmap.width * scale
            val dh = bitmap.height * scale
            val dx = dst.centerX() - dw / 2f
            val dy = dst.centerY() - dh / 2f
            canvas.drawBitmap(bitmap, null, RectF(dx, dy, dx + dw, dy + dh), null)
            canvas.restore()
        }
    }

    private fun miniCell(x: Float, top: Float, w: Float, h: Float, label: String, price: Int?, highest: Int?, empty: String) {
        val hot = price != null && price == highest
        ops += { canvas ->
            canvas.drawRoundRect(RectF(x, top, x + w, top + h), 14f, 14f, fill(if (hot) accent else paper))
        }
        val labelPaint = paint(if (hot) onAccent else muted, 20f, false)
        val valuePaint = paint(if (hot) onAccent else ink, 28f, true)
        ops += { canvas ->
            canvas.drawText(label, x + 12f, top + 24f, labelPaint)
            canvas.drawText(price?.toString() ?: empty, x + 12f, top + 52f, valuePaint)
        }
    }

    fun footer(value: String) {
        gap(12f)
        text(value, 26f, muted, center = true)
        gap(36f)
    }

    fun finish(): Bitmap {
        val contentHeight = y.roundToInt().coerceAtLeast(1)
        val content = Bitmap.createBitmap(width, contentHeight, Bitmap.Config.ARGB_8888)
        Canvas(content).apply {
            drawColor(paper)
            ops.forEach { it(this) }
        }
        val out = Bitmap.createBitmap(width, canvasHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        canvas.drawColor(paper)
        val scale = min(1f, canvasHeight.toFloat() / contentHeight)
        val drawnWidth = width * scale
        val drawnHeight = contentHeight * scale
        val dx = (width - drawnWidth) / 2f
        val dy = if (scale < 1f) (canvasHeight - drawnHeight) / 2f else 0f
        canvas.drawBitmap(
            content,
            null,
            RectF(dx, dy, dx + drawnWidth, dy + drawnHeight),
            Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG),
        )
        content.recycle()
        recycle.forEach { if (!it.isRecycled) it.recycle() }
        return out
    }

    private fun cell(x: Float, top: Float, w: Float, h: Float, label: String, price: Int?, highest: Int?, empty: String) {
        val hot = price != null && price == highest
        ops += { canvas ->
            canvas.drawRoundRect(RectF(x, top, x + w, top + h), 18f, 18f, fill(if (hot) accent else card))
        }
        val color = if (hot) onAccent else ink
        val labelPaint = paint(if (hot) onAccent else muted, 22f, false)
        val valuePaint = paint(color, 32f, true)
        val value = price?.toString() ?: empty
        ops += { canvas ->
            canvas.drawText(label, x + 16f, top + 32f, labelPaint)
            canvas.drawText(value, x + 16f, top + 70f, valuePaint)
        }
    }

    private fun text(value: String, size: Float, color: Int, bold: Boolean = false, center: Boolean = false, inset: Float = 0f) {
        val paint = paint(color, size, bold)
        val maxWidth = right - left - inset * 2
        val lines = wrap(value, paint, maxWidth)
        val lineHeight = paint.fontMetrics.descent - paint.fontMetrics.ascent + 6f
        val start = y
        lines.forEachIndexed { index, line ->
            val baseline = start + index * lineHeight - paint.fontMetrics.ascent
            val x = if (center) (width - paint.measureText(line)) / 2f else left + inset
            ops += { canvas -> canvas.drawText(line, x, baseline, paint) }
        }
        y = start + lines.size * lineHeight
    }

    private fun paint(color: Int, size: Float, bold: Boolean) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        textSize = size
        typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
    }

    private fun fill(color: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }

    private fun decode(path: String): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        if (bounds.outWidth <= 0) return null
        var sample = 1
        while (bounds.outWidth / sample > 1400) sample *= 2
        return BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sample })
    }
}

private fun countSummary(context: Context, stats: PriceStats): String = listOf(
    context.getString(R.string.stat_500) to stats.atLeast500,
    context.getString(R.string.stat_600) to stats.atLeast600,
    context.getString(R.string.stat_mid) to stats.from500to599,
).joinToString(" · ") { (label, count) -> "$label ${context.getString(R.string.times, count)}" }

private fun onColor(color: Int): Int {
    val luminance = 0.299f * Color.red(color) + 0.587f * Color.green(color) + 0.114f * Color.blue(color)
    return if (luminance > 170f) Color.BLACK else Color.WHITE
}

private fun wrap(text: String, paint: Paint, maxWidth: Float): List<String> {
    if (text.isBlank()) return listOf("")
    val lines = mutableListOf<String>()
    var current = ""
    text.split(' ').forEach { word ->
        val candidate = if (current.isEmpty()) word else "$current $word"
        if (paint.measureText(candidate) <= maxWidth) {
            current = candidate
        } else {
            if (current.isNotEmpty()) lines += current
            current = ""
            var chunk = ""
            word.forEach { ch ->
                val next = chunk + ch
                if (paint.measureText(next) > maxWidth && chunk.isNotEmpty()) {
                    lines += chunk
                    chunk = ch.toString()
                } else {
                    chunk = next
                }
            }
            current = chunk
        }
    }
    if (current.isNotEmpty()) lines += current
    return lines.ifEmpty { listOf("") }
}
