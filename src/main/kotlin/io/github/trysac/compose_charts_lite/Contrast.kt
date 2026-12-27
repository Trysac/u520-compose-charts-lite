package io.github.trysac.compose_charts_lite

import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToLong

internal const val MAX_SERIES = 4
internal const val MIN_SERIES_CONTRAST = 3.0

private const val CHANNELS = 3
private const val SHORT_HEX = 3
private const val HEX_RADIX = 16
private const val MAX_CHANNEL = 255.0
private const val LINEAR_CUTOFF = 0.03928
private const val LINEAR_DIVISOR = 12.92
private const val GAMMA_OFFSET = 0.055
private const val GAMMA_DIVISOR = 1.055
private const val GAMMA = 2.4
private const val WEIGHT_RED = 0.2126
private const val WEIGHT_GREEN = 0.7152
private const val WEIGHT_BLUE = 0.0722
private const val LUMINANCE_OFFSET = 0.05
private const val HUNDRED = 100.0

private val HEX_COLOR = Regex("#(?:[0-9A-Fa-f]{3}|[0-9A-Fa-f]{6})")

/**
 * WCAG contrast ratio between two `#RGB` or `#RRGGBB` colours, rounded to two decimals.
 *
 * @throws ChartException with code `invalid_color` when a colour is malformed
 */
public fun contrastRatio(
    foreground: String,
    background: String,
): Double {
    val first = luminance(parseColor(foreground))
    val second = luminance(parseColor(background))
    val ratio = (max(first, second) + LUMINANCE_OFFSET) / (min(first, second) + LUMINANCE_OFFSET)
    return (ratio * HUNDRED).roundToLong() / HUNDRED
}

private fun parseColor(color: String): List<Int> {
    if (!HEX_COLOR.matches(color)) {
        throw ChartException("invalid_color", "colour must be #RGB or #RRGGBB")
    }
    val digits = color.substring(1)
    val hex = if (digits.length == SHORT_HEX) digits.map { "$it$it" }.joinToString("") else digits
    return List(CHANNELS) { hex.substring(it * 2, it * 2 + 2).toInt(HEX_RADIX) }
}

private fun luminance(rgb: List<Int>): Double =
    WEIGHT_RED * channel(rgb[0]) + WEIGHT_GREEN * channel(rgb[1]) + WEIGHT_BLUE * channel(rgb[2])

private fun channel(value: Int): Double {
    val unit = value / MAX_CHANNEL
    return if (unit <= LINEAR_CUTOFF) {
        unit / LINEAR_DIVISOR
    } else {
        ((unit + GAMMA_OFFSET) / GAMMA_DIVISOR).pow(GAMMA)
    }
}
