package io.github.trysac.compose_charts_lite

import net.jqwik.api.ForAll
import net.jqwik.api.Property
import net.jqwik.api.constraints.IntRange
import net.jqwik.api.constraints.Size
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import kotlin.math.max
import kotlin.math.min

private const val EPS = 1e-9

private fun chartOf(
    kind: Int,
    data: List<Series>,
): ChartScene =
    when (kind) {
        0 -> lineChart(data, SIZE)
        1 -> barChart(data, SIZE)
        else -> areaChart(data, SIZE)
    }

/** Property tests of the chart functions. */
class ChartPropertiesTest {
    @Property
    fun pointsStayInPlot(
        @ForAll @Size(max = 40) values: List<Int>,
        @ForAll @Size(max = 40) gaps: List<Boolean>,
        @ForAll @IntRange(min = 0, max = 2) kind: Int,
    ) {
        val data = values.mapIndexed { i, v -> if (gaps.getOrElse(i) { false }) null else v / 10.0 }
        val scene = chartOf(kind, listOf(Series("P", data)))
        assertInside(scene)
        val plot = scene.plotArea
        val points = scene.semantics.points
        assertEquals(data.size, points.size)
        points.forEachIndexed { i, point ->
            assertEquals(i, point.index)
            assertTrue(point.x >= plot.x - EPS && point.x <= plot.x + plot.width + EPS)
            val y = point.y
            assertEquals(data[i] == null, y == null)
            assertEquals(data[i] == null, point.label.endsWith("no data"))
            if (y != null) {
                assertTrue(y >= plot.y - EPS && y <= plot.y + plot.height + EPS)
            }
        }
        points.zipWithNext().forEach { (a, b) -> assertTrue(a.x <= b.x) }
    }
}

/** Property tests of the tick calculation against a simple oracle. */
class TickPropertiesTest {
    @Property
    fun ticksCoverTheRange(
        @ForAll @IntRange(min = -1_000_000, max = 1_000_000) a: Int,
        @ForAll @IntRange(min = -1_000_000, max = 1_000_000) b: Int,
        @ForAll @IntRange(min = 1, max = 20) count: Int,
    ) {
        val low = min(a, b).toDouble()
        val high = max(a, b).toDouble()
        val ticks = niceTicks(low, high, count)
        assertTrue(ticks.first() <= low && ticks.last() >= high)
        if (low == high) {
            assertEquals(count + 1, ticks.size)
        } else {
            assertTrue(ticks.zipWithNext().all { (x, y) -> x < y })
        }
    }
}
