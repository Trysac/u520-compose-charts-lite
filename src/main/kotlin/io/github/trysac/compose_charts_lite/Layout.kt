package io.github.trysac.compose_charts_lite

import kotlin.math.max

private const val MARGIN_LEFT = 48.0
private const val MARGIN_RIGHT = 16.0
private const val MARGIN_TOP = 16.0
private const val MARGIN_BOTTOM = 32.0
private const val BAR_FILL = 0.8

internal const val LEGEND_ROW = 14.0
internal const val HALF = 0.5

/** The three chart kinds. */
internal enum class Kind {
    LINE,
    AREA,
    BAR,
}

/** Geometry shared by every drawing step of one chart. */
internal class Layout(
    val kind: Kind,
    val width: Double,
    val height: Double,
    val seriesCount: Int,
    val pointCount: Int,
    val ticks: List<Double>,
) {
    val left = MARGIN_LEFT
    val right = width - MARGIN_RIGHT
    val top = MARGIN_TOP + LEGEND_ROW * seriesCount
    val bottom = height - MARGIN_BOTTOM
    val groupWidth = (right - left) / max(pointCount, 1)
    val barWidth = groupWidth * BAR_FILL / max(seriesCount, 1)
    val plot = Rect(left, top, right - left, bottom - top)

    fun y(value: Double): Double {
        val low = ticks.first()
        val raw = bottom - (value - low) / (ticks.last() - low) * (bottom - top)
        if (!raw.isFinite()) throw ChartException("invalid_value", "value cannot be placed on the scale")
        return raw
    }

    fun lineX(index: Int): Double =
        if (pointCount <= 1) (left + right) / 2 else left + index.toDouble() / (pointCount - 1) * (right - left)

    fun labelX(index: Int): Double = if (kind == Kind.BAR) left + (index + HALF) * groupWidth else lineX(index)

    fun barX(
        index: Int,
        seriesIndex: Int,
    ): Double = left + index * groupWidth + groupWidth * (1 - BAR_FILL) / 2 + seriesIndex * barWidth
}

/** A point of a line. */
internal data class Point(
    val x: Double,
    val y: Double,
)
