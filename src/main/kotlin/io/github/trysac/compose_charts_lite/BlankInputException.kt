package io.github.trysac.compose_charts_lite

/** Error of this library; [code] is a stable machine-readable identifier. */
public class ChartException(
    /** Stable machine-readable error code, for example `invalid_value`. */
    public val code: String,
    message: String,
) : IllegalArgumentException(message)

/** A named data series; a `null` value is a gap described as no data. */
public data class Series(
    /** Series name, 1 to 100 characters. */
    val name: String,
    /** Values in order; at most 10000, each finite or `null`. */
    val values: List<Double?>,
)

/** Size of the scene in abstract units. */
public data class ChartSize(
    /** Width, 120 to 10000. */
    val width: Double,
    /** Height, 160 to 10000. */
    val height: Double,
)

/** Colours of a chart; series colours need a contrast ratio of at least 3.0 with [background]. */
public data class ChartStyle(
    /** Background colour. */
    val background: String = "#FFFFFF",
    /** Axis and label colour. */
    val foreground: String = "#000000",
    /** Grid line colour. */
    val gridColor: String = "#CCCCCC",
    /** Series colours, one to four. */
    val palette: List<String> = DEFAULT_PALETTE,
) {
    internal fun validate() {
        contrastRatio(foreground, background)
        contrastRatio(gridColor, background)
        if (palette.isEmpty() || palette.size > MAX_SERIES) {
            throw ChartException("invalid_style", "palette must hold 1 to $MAX_SERIES colours")
        }
        for (color in palette) {
            checkSeriesColor(color)
        }
    }

    private fun checkSeriesColor(color: String) {
        val ratio = contrastRatio(color, background)
        if (ratio < MIN_SERIES_CONTRAST) {
            throw ChartException(
                "low_contrast",
                "series colour $color has contrast ratio $ratio against the background, " +
                    "below $MIN_SERIES_CONTRAST",
            )
        }
    }

    /** Defaults of the style. */
    public companion object {
        /** Default series colours, all with a contrast ratio above 3.0 on white. */
        public val DEFAULT_PALETTE: List<String> = listOf("#1F77B4", "#D62728", "#2E7D32", "#6A1B9A")
    }
}
