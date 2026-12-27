package io.github.trysac.compose_charts_lite

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

internal val SIZE = ChartSize(320.0, 200.0)

internal fun series(
    name: String,
    vararg values: Double?,
): Series = Series(name, values.toList())

internal fun assertPoint(
    scene: ChartScene,
    x: Double,
    y: Double,
) {
    assertTrue(x in 0.0..scene.width, "x=$x")
    assertTrue(y in 0.0..scene.height, "y=$y")
}

internal fun assertInside(scene: ChartScene) {
    for (command in scene.commands) {
        when (command) {
            is MoveTo -> {
                assertPoint(scene, command.x, command.y)
            }

            is LineTo -> {
                assertPoint(scene, command.x, command.y)
            }

            is Text -> {
                assertPoint(scene, command.x, command.y)
            }

            is Fill -> {
                assertTrue(command.opacity in 0.0..1.0)
            }

            is Rect -> {
                assertPoint(scene, command.x, command.y)
                assertPoint(scene, command.x + command.width, command.y + command.height)
            }
        }
    }
}

/** Tests of the chart functions. */
class ChartsTest {
    @Test
    fun `chart functions return plain scene data`() {
        val data = listOf(series("Sales", 1.0, 3.0, 2.0), series("Costs", 2.0, 2.5, 1.0))
        val scenes =
            listOf(
                lineChart(data, SIZE, ChartStyle()),
                barChart(data, SIZE, ChartStyle()),
                areaChart(data, SIZE, ChartStyle()),
            )
        for (scene in scenes) {
            assertTrue(scene.commands.isNotEmpty())
            assertInside(scene)
            assertEquals(6, scene.semantics.points.size)
        }
        assertTrue(scenes[2].commands.any { it is Fill && it.kind == FillKind.AREA })
        assertTrue(lineChart(data, SIZE).commands.any { it is Text })
    }

    @Test
    fun `bar chart includes zero and draws negatives below the zero line`() {
        val scene = barChart(listOf(series("Delta", -2.0, 3.0)), SIZE, ChartStyle())
        val bars = scene.commands.filterIsInstance<Rect>().drop(1)
        assertEquals(2, bars.size)
        val negative = bars[0]
        val positive = bars[1]
        assertEquals(positive.y + positive.height, negative.y, 1e-9)
        assertTrue(negative.height > 0.0)
        val up = barChart(listOf(series("Up", 5.0, 10.0)), SIZE, ChartStyle())
        assertTrue(up.commands.filterIsInstance<Text>().any { it.text == "0" })
        val zeros = barChart(listOf(series("Zero", 0.0)), SIZE, ChartStyle())
        assertInside(zeros)
    }

    @Test
    fun `null values make a gap described as no data`() {
        val full = lineChart(listOf(series("A", 1.0, 2.0, 3.0)), SIZE, ChartStyle())
        val gap = lineChart(listOf(series("A", 1.0, null, 3.0)), SIZE, ChartStyle())
        assertEquals(full.commands.count { it is MoveTo } + 1, gap.commands.count { it is MoveTo })
        val point = gap.semantics.points[1]
        assertEquals("A, point 2 of 3: no data", point.label)
        assertEquals(null, point.value)
        assertEquals(null, point.y)
        assertTrue(gap.semantics.summary.contains("1 with no data"))
        assertInside(gap)
        val area = areaChart(listOf(series("A", 1.0, null, 3.0, 4.0)), SIZE, ChartStyle())
        assertInside(area)
    }

    @Test
    fun `NaN or infinity throws ChartException`() {
        for (bad in listOf(Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY)) {
            val data = listOf(series("A", 1.0, bad))
            assertEquals("invalid_value", assertThrows<ChartException> { lineChart(data, SIZE, ChartStyle()) }.code)
            assertThrows<ChartException> { barChart(data, SIZE, ChartStyle()) }
            assertThrows<ChartException> { areaChart(data, SIZE, ChartStyle()) }
        }
        assertEquals("y", ChartException("x", "y").message)
    }

    @Test
    fun `summary and touch rectangles`() {
        val scene = lineChart(listOf(series("Sales", 1.0, 3.0, 2.0)), SIZE, ChartStyle())
        assertEquals("Sales: 3 points, minimum 1, maximum 3, last 2", scene.semantics.summary)
        assertEquals(3, scene.semantics.points.size)
        assertEquals("Sales, point 1 of 3: 1", scene.semantics.points[0].label)
        for (point in scene.semantics.points) {
            assertTrue(point.touch.width >= 48.0 && point.touch.height >= 48.0)
            assertTrue(point.touch.x >= 0.0 && point.touch.x + point.touch.width <= SIZE.width)
            assertTrue(point.touch.y >= 0.0 && point.touch.y + point.touch.height <= SIZE.height)
        }
        val odd = lineChart(listOf(series("A", 2.5), series("B"), series("C", null, null)), SIZE)
        assertEquals(
            "A: 1 point, minimum 2.5, maximum 2.5, last 2.5; B: 0 points, no data; C: 2 points, no data",
            odd.semantics.summary,
        )
        assertInside(odd)
        assertInside(barChart(listOf(series("C", null, null)), SIZE))
    }

    @Test
    fun `series differ by dash or pattern and not only by colour`() {
        val data = listOf(series("A", 1.0, 2.0), series("B", 2.0, 3.0))
        val lines = lineChart(data, SIZE).commands.filterIsInstance<Fill>()
        val strokes = lines.filter { it.kind == FillKind.STROKE && it.color in ChartStyle.DEFAULT_PALETTE }
        assertEquals(2, strokes.map { it.dash }.toSet().size)
        val bars = barChart(data, SIZE).commands.filterIsInstance<Fill>().filter { it.kind == FillKind.SHAPE }
        assertEquals(2, bars.map { it.pattern }.toSet().size)
        val four = List(4) { series("S$it", 1.0, 2.0) }
        assertEquals(
            4,
            lineChart(four, SIZE)
                .commands
                .filterIsInstance<Fill>()
                .map { it.dash }
                .toSet()
                .size,
        )
        assertEquals(
            4,
            barChart(four, SIZE)
                .commands
                .filterIsInstance<Fill>()
                .map { it.pattern }
                .toSet()
                .size,
        )
    }

    @Test
    fun `invalid size is refused`() {
        val data = listOf(series("A", 1.0))
        for (size in listOf(
            ChartSize(100.0, 200.0),
            ChartSize(320.0, 100.0),
            ChartSize(Double.NaN, 200.0),
            ChartSize(20_000.0, 200.0),
        )) {
            assertEquals("invalid_size", assertThrows<ChartException> { lineChart(data, size) }.code)
        }
    }

    @Test
    fun `invalid series are refused`() {
        val big = Series("A", List(10_001) { null })
        val series =
            listOf(
                emptyList(),
                listOf(series(" ", 1.0)),
                listOf(series("x".repeat(101), 1.0)),
                listOf(big),
                List(5) { series("S$it", 1.0) },
            )
        for (item in series) {
            assertEquals("invalid_series", assertThrows<ChartException> { lineChart(item, SIZE) }.code)
        }
        assertEquals(10_000, lineChart(listOf(Series("A", List(10_000) { 1.0 })), SIZE).semantics.points.size)
    }

    @Test
    fun `many points keep the number of labels small and single points are centred`() {
        val many = lineChart(listOf(Series("A", List(25) { it.toDouble() })), SIZE)
        assertTrue(many.commands.filterIsInstance<Text>().count { it.anchor == "middle" } <= 10)
        val one = lineChart(listOf(series("A", 1.0)), SIZE)
        assertInside(one)
        assertEquals(one.plotArea.x + one.plotArea.width / 2, one.semantics.points[0].x, 1e-9)
        assertFalse(one.commands.isEmpty())
    }

    @Test
    fun `huge values stay inside the scene`() {
        val scene = lineChart(listOf(series("A", -1e300, 1e300)), SIZE)
        assertInside(scene)
        assertThrows<ChartException> { lineChart(listOf(series("A", -1.7e308, 1.7e308)), SIZE) }
    }

    @Test
    fun `the README example runs`() {
        val sales = Series("Sales", listOf(1.0, 3.0, 2.0))
        val scene = lineChart(listOf(sales), ChartSize(320.0, 200.0), ChartStyle())
        assertEquals("Sales: 3 points, minimum 1, maximum 3, last 2", scene.semantics.summary)
        assertTrue(toSvg(scene).startsWith("<svg"))
    }
}

/** Tests of ticks, contrast and style validation. */
class ScaleAndStyleTest {
    @Test
    fun `nice ticks`() {
        assertEquals(listOf(0.0, 20.0, 40.0, 60.0, 80.0, 100.0), niceTicks(0.0, 97.0, 5))
        val flat = niceTicks(5.0, 5.0, 5)
        assertEquals(1.0, flat.last() - flat.first(), 1e-9)
        assertEquals(listOf(-4.0, -2.0, 0.0, 2.0, 4.0), niceTicks(-3.0, 3.0, 5))
        assertEquals(listOf(0.0, 0.2, 0.4, 0.6, 0.8, 1.0), niceTicks(0.0, 1.0, 5))
    }

    @Test
    fun `acceptance literals`() {
        // [0.0, 20.0, 40.0, 60.0, 80.0, 100.0] from niceTicks(0.0, 97.0, 5)
        assertEquals("[0.0, 20.0, 40.0, 60.0, 80.0, 100.0]", niceTicks(0.0, 97.0, 5).toString())
        // [1, 3, 2] named Sales; every coordinate inside 0..width and 0..height
        val scene = lineChart(listOf(series("Sales", 1.0, 3.0, 2.0)), SIZE)
        assertEquals("Sales: 3 points, minimum 1, maximum 3, last 2", scene.semantics.summary)
        assertTrue(scene.width > 0.0 && scene.height > 0.0)
        assertInside(scene)
    }

    @Test
    fun `nice ticks refuse bad input`() {
        val bad =
            listOf(
                Triple(Double.NaN, 1.0, 5),
                Triple(2.0, 1.0, 5),
                Triple(0.0, 1.0, 0),
                Triple(0.0, 1.0, 101),
                Triple(-1.7e308, 1.7e308, 5),
                Triple(0.0, 5e-324, 5),
            )
        for ((low, high, count) in bad) {
            assertEquals("invalid_ticks", assertThrows<ChartException> { niceTicks(low, high, count) }.code)
        }
    }

    @Test
    fun `contrast ratio`() {
        assertEquals(21.0, contrastRatio("#FFFFFF", "#000000"))
        assertEquals(21.0, contrastRatio("#fff", "#000"))
        assertEquals(1.0, contrastRatio("#336699", "#336699"))
        for (bad in listOf("red", "#12345", "", "#GGGGGG")) {
            assertEquals("invalid_color", assertThrows<ChartException> { contrastRatio(bad, "#FFFFFF") }.code)
        }
    }

    @Test
    fun `a low contrast series colour is refused with its value`() {
        val style = ChartStyle(palette = listOf("#FFFF00"))
        val error = assertThrows<ChartException> { lineChart(listOf(series("A", 1.0)), SIZE, style) }
        assertEquals("low_contrast", error.code)
        assertTrue(error.message!!.contains(contrastRatio("#FFFF00", "#FFFFFF").toString()))
        assertTrue(error.message!!.contains("1.07"))
    }

    @Test
    fun `bad styles are refused`() {
        val data = listOf(series("A", 1.0))
        val empty = assertThrows<ChartException> { lineChart(data, SIZE, ChartStyle(palette = emptyList())) }
        assertEquals("invalid_style", empty.code)
        val colour = assertThrows<ChartException> { lineChart(data, SIZE, ChartStyle(background = "white")) }
        assertEquals("invalid_color", colour.code)
        val five = ChartStyle(palette = List(5) { "#000000" })
        assertEquals("invalid_style", assertThrows<ChartException> { lineChart(data, SIZE, five) }.code)
        val dark = ChartStyle(background = "#000000", foreground = "#FFFFFF", palette = listOf("#FFFFFF"))
        assertInside(lineChart(data, SIZE, dark))
    }
}

/** Tests of the SVG writer. */
class SvgTest {
    @Test
    fun `golden svg of a tiny scene`() {
        val scene =
            ChartScene(
                commands =
                    listOf(
                        MoveTo(10.0, 10.0),
                        LineTo(20.0, 20.0),
                        Fill("#FF0000", FillKind.STROKE),
                        Text(5.0, 6.0, "A & B", "end"),
                    ),
                semantics = ChartSemantics("Tiny", emptyList()),
                width = 100.0,
                height = 100.0,
            )
        val expected =
            """<svg xmlns="http://www.w3.org/2000/svg" width="100" height="100" viewBox="0 0 100 100" role="img" """ +
                """aria-labelledby="chart-title"><title id="chart-title">Tiny</title>""" +
                """<rect width="100" height="100" fill="#FFFFFF"/>""" +
                """<path d="M10 10 L20 20" fill="none" stroke="#FF0000" stroke-width="2"/>""" +
                """<text x="5" y="6" text-anchor="end" font-family="sans-serif" """ +
                """font-size="12" fill="#000000">A &amp; B</text></svg>"""
        assertEquals(expected, toSvg(scene))
    }

    @Test
    fun `chart svg has role and title`() {
        val scene = lineChart(listOf(series("Sales", 1.0, 3.0, 2.0)), SIZE)
        val svg = toSvg(scene)
        assertTrue(svg.contains("""role="img""""))
        assertTrue(svg.contains("""<title id="chart-title">Sales: 3 points, minimum 1, maximum 3, last 2</title>"""))
        assertTrue(svg.contains("<path"))
        assertTrue(toSvg(areaChart(listOf(series("S", 1.0, 2.0)), SIZE)).contains("fill-opacity=\"0.25\""))
        val bars = toSvg(barChart(listOf(series("A", 1.0), series("B", 2.0)), SIZE))
        assertTrue(bars.contains("<pattern"))
        assertTrue(bars.contains("<rect x="))
        val dashed = toSvg(lineChart(listOf(series("A", 1.0, 2.0), series("B", 2.0, 1.0)), SIZE))
        assertTrue(dashed.contains("stroke-dasharray=\"6 3\""))
    }

    @Test
    fun `names are escaped`() {
        val scene = lineChart(listOf(series("A&B <x> 'q'", 1.0, 2.0)), SIZE)
        val svg = toSvg(scene)
        assertTrue(svg.contains("A&amp;B &lt;x&gt; &apos;q&apos;"))
        assertFalse(svg.contains("<x>"))
    }

    @Test
    fun `patterns strokes and empty paints`() {
        val rect = Rect(1.0, 2.0, 3.0, 4.0)
        val commands =
            listOf(
                rect,
                Fill("#112233", FillKind.SHAPE, pattern = "stripes"),
                rect,
                Fill("#112233", FillKind.SHAPE, pattern = "dots"),
                rect,
                Fill("#112233", FillKind.SHAPE, pattern = "grid"),
                rect,
                Fill("#112233", FillKind.SHAPE, pattern = "solid"),
                Fill("#112233", FillKind.SHAPE),
                Fill("#112233", FillKind.STROKE),
                Fill("#112233", FillKind.AREA),
                MoveTo(1.0, 1.0),
                LineTo(2.0, 2.0),
                Fill("#112233", FillKind.STROKE, dash = listOf(6.0, 3.0), opacity = 0.5),
            )
        val svg = toSvg(ChartScene(commands, ChartSemantics("P", emptyList())))
        assertTrue(svg.contains("url(#pattern-1)"))
        assertTrue(svg.contains("url(#pattern-3)"))
        assertFalse(svg.contains("pattern-4"))
        assertTrue(svg.contains("stroke-dasharray=\"6 3\""))
        assertTrue(svg.contains("stroke-opacity=\"0.5\""))
        assertEquals(1, Regex("<path").findAll(svg).count())
    }

    @Test
    fun `bad scenes are refused`() {
        val nan = ChartScene(listOf(MoveTo(Double.NaN, 0.0)), ChartSemantics("x", emptyList()))
        assertEquals("invalid_value", assertThrows<ChartException> { toSvg(nan) }.code)
        val many = ChartScene(List(500_001) { MoveTo(0.0, 0.0) }, ChartSemantics("x", emptyList()))
        assertEquals("limit_exceeded", assertThrows<ChartException> { toSvg(many) }.code)
    }
}
