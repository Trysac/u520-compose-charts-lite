package io.github.trysac.compose_charts_lite

private const val TOUCH_SIZE = 48.0
private const val NO_DATA = "no data"

/** One sentence about a series, for example `Sales: 3 points, minimum 1, maximum 3, last 2`. */
internal fun describe(item: Series): String {
    val count = item.values.size
    val head = "${item.name}: $count ${if (count == 1) "point" else "points"}"
    val present = item.values.filterNotNull()
    if (present.isEmpty()) return "$head, $NO_DATA"
    val missing = count - present.size
    val tail = if (missing > 0) ", $missing with $NO_DATA" else ""
    val stats =
        "minimum ${formatNumber(present.min())}, maximum ${formatNumber(present.max())}, " +
            "last ${formatNumber(present.last())}"
    return "$head, $stats$tail"
}

/** The semantics of every point of one series. */
internal fun seriesPoints(
    l: Layout,
    item: Series,
    index: Int,
): List<PointSemantics> = item.values.indices.map { pointOf(l, item, index, it) }

private fun pointOf(
    l: Layout,
    item: Series,
    index: Int,
    i: Int,
): PointSemantics {
    val value = item.values[i]
    val x = if (l.kind == Kind.BAR) l.barX(i, index) + l.barWidth / 2 else l.lineX(i)
    val y = value?.let { l.y(it) }
    val said = value?.let { formatNumber(it) } ?: NO_DATA
    val label = "${item.name}, point ${i + 1} of ${item.values.size}: $said"
    val centerY = y ?: ((l.top + l.bottom) / 2)
    return PointSemantics(item.name, i, label, value, x, y, touchAround(l, x, centerY))
}

private fun touchAround(
    l: Layout,
    centerX: Double,
    centerY: Double,
): TouchRect {
    val x = (centerX - TOUCH_SIZE / 2).coerceIn(0.0, l.width - TOUCH_SIZE)
    val y = (centerY - TOUCH_SIZE / 2).coerceIn(0.0, l.height - TOUCH_SIZE)
    return TouchRect(x, y, TOUCH_SIZE, TOUCH_SIZE)
}
