package io.github.trysac.compose_charts_lite

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

internal const val PATTERN_SOLID = "solid"
internal const val PATTERN_STRIPES = "stripes"
internal const val PATTERN_DOTS = "dots"
internal const val PATTERN_GRID = "grid"

private const val ANCHOR_END = "end"
private const val ANCHOR_MIDDLE = "middle"
private const val LABEL_GAP = 4.0
private const val LABEL_DROP = 4.0
private const val X_LABEL_RISE = 12.0
private const val MAX_LABELS = 10
private const val LEGEND_SAMPLE = 32.0
private const val LEGEND_BOX = 10.0
private const val LEGEND_RISE = 4.0
private const val AREA_OPACITY = 0.25
private const val DASH_SHORT = 2.0
private const val DASH_GAP = 3.0
private const val DASH_LONG = 6.0
private const val DASH_XLONG = 8.0

private val DASHES: List<List<Double>> =
    listOf(
        emptyList(),
        listOf(DASH_LONG, DASH_GAP),
        listOf(DASH_SHORT, DASH_SHORT),
        listOf(DASH_XLONG, DASH_GAP, DASH_SHORT, DASH_GAP),
    )

private val PATTERNS: List<String> = listOf(PATTERN_SOLID, PATTERN_STRIPES, PATTERN_DOTS, PATTERN_GRID)

internal fun dashOf(index: Int): List<Double> = DASHES[index % DASHES.size]

internal fun patternOf(index: Int): String = PATTERNS[index % PATTERNS.size]

/** Grid, axes, zero line and tick labels. */
internal fun frame(
    sink: MutableList<DrawCommand>,
    l: Layout,
    style: ChartStyle,
) {
    for (tick in l.ticks) {
        val y = l.y(tick)
        sink += MoveTo(l.left, y)
        sink += LineTo(l.right, y)
    }
    sink += Fill(style.gridColor, FillKind.STROKE)
    sink += MoveTo(l.left, l.top)
    sink += LineTo(l.left, l.bottom)
    sink += LineTo(l.right, l.bottom)
    if (l.ticks.first() < 0.0 && l.ticks.last() > 0.0) {
        sink += MoveTo(l.left, l.y(0.0))
        sink += LineTo(l.right, l.y(0.0))
    }
    sink += Fill(style.foreground, FillKind.STROKE)
    for (tick in l.ticks) {
        val y = (l.y(tick) + LABEL_DROP).coerceIn(0.0, l.height)
        sink += Text(l.left - LABEL_GAP, y, formatNumber(tick), ANCHOR_END)
    }
    xLabels(sink, l)
}

private fun xLabels(
    sink: MutableList<DrawCommand>,
    l: Layout,
) {
    val every = max(1, (l.pointCount + MAX_LABELS - 1) / MAX_LABELS)
    for (i in 0 until l.pointCount step every) {
        sink += Text(l.labelX(i), l.height - X_LABEL_RISE, (i + 1).toString(), ANCHOR_MIDDLE)
    }
}

/** One legend row per series, drawn with the series' own dash or pattern. */
internal fun legend(
    sink: MutableList<DrawCommand>,
    l: Layout,
    style: ChartStyle,
    series: List<Series>,
) {
    series.forEachIndexed { index, item ->
        val y = LEGEND_ROW * (index + 1)
        val color = style.palette[index]
        if (l.kind == Kind.BAR) {
            sink += Rect(l.left, y - LEGEND_BOX, LEGEND_SAMPLE, LEGEND_BOX)
            sink += Fill(color, FillKind.SHAPE, pattern = patternOf(index))
        } else {
            sink += MoveTo(l.left, y - LEGEND_RISE)
            sink += LineTo(l.left + LEGEND_SAMPLE, y - LEGEND_RISE)
            sink += Fill(color, FillKind.STROKE, dash = dashOf(index))
        }
        sink += Text(l.left + LEGEND_SAMPLE + LABEL_GAP, y, item.name)
    }
}

/** Draws one series. */
internal fun drawSeries(
    sink: MutableList<DrawCommand>,
    l: Layout,
    item: Series,
    index: Int,
    color: String,
) {
    if (l.kind == Kind.BAR) {
        drawBars(sink, l, item, index, color)
    } else {
        drawLine(sink, l, item, index, color)
    }
}

private fun drawBars(
    sink: MutableList<DrawCommand>,
    l: Layout,
    item: Series,
    index: Int,
    color: String,
) {
    val zero = l.y(0.0)
    val before = sink.size
    for ((i, value) in item.values.withIndex()) {
        if (value != null) {
            val edge = l.y(value)
            sink += Rect(l.barX(i, index), min(edge, zero), l.barWidth, abs(edge - zero))
        }
    }
    if (sink.size > before) {
        sink += Fill(color, FillKind.SHAPE, pattern = patternOf(index))
    }
}

private fun drawLine(
    sink: MutableList<DrawCommand>,
    l: Layout,
    item: Series,
    index: Int,
    color: String,
) {
    val segments = segmentsOf(l, item.values)
    if (segments.isEmpty()) return
    if (l.kind == Kind.AREA) {
        val base = l.y(0.0)
        for (segment in segments) {
            sink += MoveTo(segment.first().x, base)
            segment.forEach { sink += LineTo(it.x, it.y) }
            sink += LineTo(segment.last().x, base)
        }
        sink += Fill(color, FillKind.AREA, pattern = patternOf(index), opacity = AREA_OPACITY)
    }
    for (segment in segments) {
        sink += MoveTo(segment.first().x, segment.first().y)
        val rest = if (segment.size == 1) segment else segment.drop(1)
        rest.forEach { sink += LineTo(it.x, it.y) }
    }
    sink += Fill(color, FillKind.STROKE, dash = dashOf(index))
}

private fun segmentsOf(
    l: Layout,
    values: List<Double?>,
): List<List<Point>> {
    val result = mutableListOf<List<Point>>()
    var current = mutableListOf<Point>()
    for ((i, value) in values.withIndex()) {
        if (value != null) {
            current.add(Point(l.lineX(i), l.y(value)))
        } else if (current.isNotEmpty()) {
            result.add(current)
            current = mutableListOf()
        }
    }
    if (current.isNotEmpty()) result.add(current)
    return result
}
