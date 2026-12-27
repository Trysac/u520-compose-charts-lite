package io.github.trysac.compose_charts_lite

import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.floor
import kotlin.math.log10

private const val MAX_TICKS = 100
private const val NICE_FIVE = 5L
private const val NICE_TEN = 10L
private const val NICE_FIVE_LIMIT = 5.0

/**
 * Round tick values covering `min..max` with about [count] intervals; equal [min] and [max] give
 * a range of width 1 split into [count] intervals.
 *
 * @throws ChartException with code `invalid_ticks` for non-finite input, `min > max`, a [count]
 * outside 1..100 or a range that cannot be represented
 */
public fun niceTicks(
    min: Double,
    max: Double,
    count: Int,
): List<Double> {
    checkTickInput(min, max, count)
    if (min == max) return List(count + 1) { min + it.toDouble() / count }
    val rawStep = (max - min) / count
    if (!(rawStep > 0.0 && rawStep.isFinite())) {
        throw ChartException("invalid_ticks", "range is too small or too large")
    }
    val exponent = floor(log10(rawStep)).toInt()
    val residual = BigDecimal.valueOf(rawStep).scaleByPowerOfTen(-exponent).toDouble()
    val step = BigDecimal.valueOf(niceFactor(residual)).scaleByPowerOfTen(exponent)
    val first = BigDecimal(min).divide(step, 0, RoundingMode.FLOOR)
    val last = BigDecimal(max).divide(step, 0, RoundingMode.CEILING)
    val ticks =
        (0..last.subtract(first).toInt()).map {
            first.add(BigDecimal.valueOf(it.toLong())).multiply(step).toDouble()
        }
    if (ticks.any { !it.isFinite() }) {
        throw ChartException("invalid_ticks", "ticks are too large")
    }
    return ticks
}

private fun checkTickInput(
    min: Double,
    max: Double,
    count: Int,
) {
    if (!min.isFinite() || !max.isFinite() || min > max) {
        throw ChartException("invalid_ticks", "minimum and maximum must be finite, minimum <= maximum")
    }
    if (count !in 1..MAX_TICKS) {
        throw ChartException("invalid_ticks", "count must be between 1 and $MAX_TICKS")
    }
}

private fun niceFactor(residual: Double): Long =
    when {
        residual <= 1.0 -> 1L
        residual <= 2.0 -> 2L
        residual <= NICE_FIVE_LIMIT -> NICE_FIVE
        else -> NICE_TEN
    }

/** Plain decimal text of [value]: `1.0` becomes `1`, `2.5` stays `2.5`. */
internal fun formatNumber(value: Double): String = BigDecimal.valueOf(value).stripTrailingZeros().toPlainString()
