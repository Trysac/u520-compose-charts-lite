package io.github.trysac.compose_charts_lite

/** A drawing instruction of a [ChartScene]; every coordinate is finite and inside the scene. */
public sealed interface DrawCommand

/** Starts a new sub-path at the given point. */
public data class MoveTo(
    /** Horizontal position. */
    val x: Double,
    /** Vertical position. */
    val y: Double,
) : DrawCommand

/** Extends the current sub-path with a straight line to the given point. */
public data class LineTo(
    /** Horizontal position. */
    val x: Double,
    /** Vertical position. */
    val y: Double,
) : DrawCommand

/** Adds a rectangle to the pending geometry. */
public data class Rect(
    /** Left edge. */
    val x: Double,
    /** Top edge. */
    val y: Double,
    /** Width, never negative. */
    val width: Double,
    /** Height, never negative. */
    val height: Double,
) : DrawCommand

/** Draws a text label. */
public data class Text(
    /** Anchor position, horizontal. */
    val x: Double,
    /** Baseline position, vertical. */
    val y: Double,
    /** The label. */
    val text: String,
    /** Text anchor: `start`, `middle` or `end`. */
    val anchor: String = "start",
) : DrawCommand

/** The way a [Fill] paints the pending geometry. */
public enum class FillKind {
    /** Strokes the pending path with a line. */
    STROKE,

    /** Fills the pending path as an area. */
    AREA,

    /** Fills the pending rectangles. */
    SHAPE,
}

/** Paints the geometry collected since the previous [Fill], then clears it. */
public data class Fill(
    /** Paint colour as `#RGB` or `#RRGGBB`. */
    val color: String,
    /** What is painted. */
    val kind: FillKind,
    /** Dash lengths for strokes; empty means a solid line. */
    val dash: List<Double> = emptyList(),
    /** Texture name: `solid`, `stripes`, `dots` or `grid`. */
    val pattern: String = "solid",
    /** Opacity from 0 to 1. */
    val opacity: Double = 1.0,
) : DrawCommand
