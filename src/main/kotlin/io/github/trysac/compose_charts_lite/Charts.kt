package io.github.trysac.compose_charts_lite

private const val MIN_WIDTH = 120.0
private const val MIN_HEIGHT = 160.0
private const val MAX_SIZE = 10_000.0
private const val MAX_POINTS = 10_000
private const val MAX_NAME = 100
private const val TICK_INTERVALS = 5

/**
 * Builds a line chart; a `null` value makes a gap.
 *
 * @throws ChartException for invalid size, style or series, or for NaN and infinite values
 */
public fun lineChart(
    series: List<Series>,
    size: ChartSize,
    style: ChartStyle = ChartStyle(),
): ChartScene = build(Kind.LINE, series, size, style)

/**
 * Builds a bar chart; the value axis always includes zero and negative bars hang below it.
 *
 * @throws ChartException for invalid size, style or series, or for NaN and infinite values
 */
public fun barChart(
    series: List<Series>,
    size: ChartSize,
    style: ChartStyle = ChartStyle(),
): ChartScene = build(Kind.BAR, series, size, style)

/**
 * Builds an area chart; the value axis includes zero.
 *
 * @throws ChartException for invalid size, style or series, or for NaN and infinite values
 */
public fun areaChart(
    series: List<Series>,
    size: ChartSize,
    style: ChartStyle = ChartStyle(),
): ChartScene = build(Kind.AREA, series, size, style)

private fun build(
    kind: Kind,
    series: List<Series>,
    size: ChartSize,
    style: ChartStyle,
): ChartScene {
    validate(series, size, style)
    val layout =
        Layout(
            kind,
            size.width,
            size.height,
            series.size,
            series.maxOf { it.values.size },
            scaleTicks(kind, series),
        )
    val commands = mutableListOf<DrawCommand>()
    frame(commands, layout, style)
    legend(commands, layout, style, series)
    val points = mutableListOf<PointSemantics>()
    series.forEachIndexed { index, item ->
        drawSeries(commands, layout, item, index, style.palette[index])
        points += seriesPoints(layout, item, index)
    }
    val semantics = ChartSemantics(series.joinToString("; ") { describe(it) }, points.toList())
    return ChartScene(
        commands = commands.toList(),
        semantics = semantics,
        width = size.width,
        height = size.height,
        background = style.background,
        foreground = style.foreground,
        plotArea = layout.plot,
    )
}

private fun scaleTicks(
    kind: Kind,
    series: List<Series>,
): List<Double> {
    val present = series.flatMap { it.values }.filterNotNull()
    val low = present.minOrNull() ?: 0.0
    val high = present.maxOrNull() ?: 0.0
    return if (kind == Kind.LINE) {
        if (low == high) niceTicks(low - HALF, high + HALF, TICK_INTERVALS) else niceTicks(low, high, TICK_INTERVALS)
    } else {
        niceTicks(minOf(low, 0.0), maxOf(high, 0.0), TICK_INTERVALS)
    }
}

private fun validate(
    series: List<Series>,
    size: ChartSize,
    style: ChartStyle,
) {
    checkSize(size)
    style.validate()
    if (series.isEmpty() || series.size > style.palette.size) {
        throw ChartException("invalid_series", "1 to ${style.palette.size} series are required")
    }
    series.forEachIndexed { index, item -> checkSeries(index, item) }
}

private fun checkSize(size: ChartSize) {
    if (size.width !in MIN_WIDTH..MAX_SIZE || size.height !in MIN_HEIGHT..MAX_SIZE) {
        throw ChartException("invalid_size", "size must be $MIN_WIDTH..$MAX_SIZE by $MIN_HEIGHT..$MAX_SIZE")
    }
}

private fun checkSeries(
    index: Int,
    item: Series,
) {
    if (item.name.isBlank() || item.name.length > MAX_NAME || item.values.size > MAX_POINTS) {
        throw ChartException(
            "invalid_series",
            "series $index needs a name of 1..$MAX_NAME characters, <= $MAX_POINTS values",
        )
    }
    if (item.values.any { it != null && !it.isFinite() }) {
        throw ChartException("invalid_value", "series $index contains NaN or infinity")
    }
}
