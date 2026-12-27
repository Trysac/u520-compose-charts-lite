package io.github.trysac.compose_charts_lite

private const val DEFAULT_WIDTH = 320.0
private const val DEFAULT_HEIGHT = 200.0

/** A touch target; at least 48 units wide and high and inside the scene. */
public data class TouchRect(
    /** Left edge. */
    val x: Double,
    /** Top edge. */
    val y: Double,
    /** Width. */
    val width: Double,
    /** Height. */
    val height: Double,
)

/** Description of one data point for a screen reader. */
public data class PointSemantics(
    /** Name of the series. */
    val series: String,
    /** Zero-based position in the series. */
    val index: Int,
    /** Spoken label, for example `Sales, point 1 of 3: 1`. */
    val label: String,
    /** The value, or `null` for no data. */
    val value: Double?,
    /** Horizontal position of the point. */
    val x: Double,
    /** Vertical position of the point, `null` for no data. */
    val y: Double?,
    /** Touch target of the point. */
    val touch: TouchRect,
)

/** Spoken description of a chart. */
public data class ChartSemantics(
    /** One sentence per series, joined by `; `. */
    val summary: String,
    /** Every point of every series, in order. */
    val points: List<PointSemantics>,
)

/** A chart as plain data: draw commands plus the description. */
public data class ChartScene(
    /** Draw commands in painting order. */
    val commands: List<DrawCommand>,
    /** Spoken description. */
    val semantics: ChartSemantics,
    /** Scene width. */
    val width: Double = DEFAULT_WIDTH,
    /** Scene height. */
    val height: Double = DEFAULT_HEIGHT,
    /** Background colour. */
    val background: String = "#FFFFFF",
    /** Text colour. */
    val foreground: String = "#000000",
    /** The plot area inside the scene. */
    val plotArea: Rect = Rect(0.0, 0.0, DEFAULT_WIDTH, DEFAULT_HEIGHT),
)
