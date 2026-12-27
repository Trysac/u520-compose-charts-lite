package io.github.trysac.compose_charts_lite

import java.math.BigDecimal
import java.math.RoundingMode

private const val MAX_COMMANDS = 500_000
private const val DECIMALS = 2
private const val QUOTE = '"'
private const val STROKE_WIDTH = "2"
private const val FONT_SIZE = "12"
private const val TILE = "6"
private const val TITLE_ID = "chart-title"
private const val SVG_NAMESPACE = "http://www.w3.org/2000/svg"

/**
 * Writes [scene] as an SVG document with `role="img"` and a `title` holding the summary.
 *
 * @throws ChartException when the scene has more than 500000 commands or a non-finite number
 */
public fun toSvg(scene: ChartScene): String {
    if (scene.commands.size > MAX_COMMANDS) {
        throw ChartException("limit_exceeded", "scene has more than $MAX_COMMANDS commands")
    }
    return SvgWriter(scene).render()
}

private fun num(value: Double): String {
    if (!value.isFinite()) {
        throw ChartException("invalid_value", "scene contains a non-finite number")
    }
    return BigDecimal
        .valueOf(value)
        .setScale(DECIMALS, RoundingMode.HALF_UP)
        .stripTrailingZeros()
        .toPlainString()
}

private val SVG_COLOR = Regex("#(?:[0-9A-Fa-f]{3}|[0-9A-Fa-f]{6})")
private val SVG_ANCHORS = setOf("start", "middle", "end")

private fun checkPaint(
    color: String,
    anchor: String,
) {
    if (!SVG_COLOR.matches(color)) throw ChartException("invalid_color", "colour must be #RGB or #RRGGBB")
    if (anchor !in SVG_ANCHORS) throw ChartException("invalid_anchor", "anchor must be start, middle or end")
}

private fun escapeXml(value: String): String =
    value
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace(QUOTE.toString(), "&quot;")
        .replace("'", "&apos;")

private fun element(
    name: String,
    attrs: List<Pair<String, String>>,
    body: String? = null,
): String {
    val sb = StringBuilder("<").append(name)
    for ((key, value) in attrs) {
        sb
            .append(' ')
            .append(key)
            .append('=')
            .append(QUOTE)
            .append(escapeXml(value))
            .append(QUOTE)
    }
    return if (body == null) {
        sb.append("/>").toString()
    } else {
        sb
            .append('>')
            .append(body)
            .append("</")
            .append(name)
            .append('>')
            .toString()
    }
}

private class SvgWriter(
    private val scene: ChartScene,
) {
    private val body = StringBuilder()
    private val path = StringBuilder()
    private val rects = mutableListOf<Rect>()
    private var patterns = 0

    fun render(): String {
        checkPaint(scene.background, "start")
        checkPaint(scene.foreground, "start")
        val width = num(scene.width)
        val height = num(scene.height)
        body.append(element("title", listOf("id" to TITLE_ID), escapeXml(scene.semantics.summary)))
        body.append(element("rect", listOf("width" to width, "height" to height, "fill" to scene.background)))
        scene.commands.forEach { write(it) }
        val attrs =
            listOf(
                "xmlns" to SVG_NAMESPACE,
                "width" to width,
                "height" to height,
                "viewBox" to "0 0 $width $height",
                "role" to "img",
                "aria-labelledby" to TITLE_ID,
            )
        return element("svg", attrs, body.toString())
    }

    private fun write(command: DrawCommand) {
        when (command) {
            is Text -> checkPaint(scene.foreground, command.anchor)
            is Fill -> checkPaint(command.color, "start")
            else -> Unit
        }
        when (command) {
            is MoveTo -> appendPath("M", command.x, command.y)
            is LineTo -> appendPath("L", command.x, command.y)
            is Rect -> rects.add(command)
            is Text -> text(command)
            is Fill -> paint(command)
        }
    }

    private fun appendPath(
        op: String,
        x: Double,
        y: Double,
    ) {
        if (path.isNotEmpty()) path.append(' ')
        path
            .append(op)
            .append(num(x))
            .append(' ')
            .append(num(y))
    }

    private fun text(command: Text) {
        val attrs =
            listOf(
                "x" to num(command.x),
                "y" to num(command.y),
                "text-anchor" to command.anchor,
                "font-family" to "sans-serif",
                "font-size" to FONT_SIZE,
                "fill" to scene.foreground,
            )
        body.append(element("text", attrs, escapeXml(command.text)))
    }

    private fun paint(fill: Fill) {
        when (fill.kind) {
            FillKind.STROKE -> strokePath(fill)
            FillKind.AREA -> areaPath(fill)
            FillKind.SHAPE -> shapes(fill)
        }
        path.setLength(0)
        rects.clear()
    }

    private fun strokePath(fill: Fill) {
        if (path.isEmpty()) return
        val attrs =
            mutableListOf(
                "d" to path.toString(),
                "fill" to "none",
                "stroke" to fill.color,
                "stroke-width" to STROKE_WIDTH,
            )
        if (fill.dash.isNotEmpty()) attrs.add("stroke-dasharray" to fill.dash.joinToString(" ") { num(it) })
        if (fill.opacity < 1.0) attrs.add("stroke-opacity" to num(fill.opacity))
        body.append(element("path", attrs))
    }

    private fun areaPath(fill: Fill) {
        if (path.isEmpty()) return
        val attrs =
            listOf(
                "d" to path.toString(),
                "fill" to paintOf(fill),
                "fill-opacity" to num(fill.opacity),
                "stroke" to "none",
            )
        body.append(element("path", attrs))
    }

    private fun shapes(fill: Fill) {
        if (rects.isEmpty()) return
        val paintValue = paintOf(fill)
        for (rect in rects) {
            val attrs =
                listOf(
                    "x" to num(rect.x),
                    "y" to num(rect.y),
                    "width" to num(rect.width),
                    "height" to num(rect.height),
                    "fill" to paintValue,
                    "fill-opacity" to num(fill.opacity),
                )
            body.append(element("rect", attrs))
        }
    }

    private fun paintOf(fill: Fill): String {
        val inner = patternBody(fill) ?: return fill.color
        patterns += 1
        val id = "pattern-$patterns"
        val attrs =
            listOf(
                "id" to id,
                "width" to TILE,
                "height" to TILE,
                "patternUnits" to "userSpaceOnUse",
            )
        val background = element("rect", listOf("width" to TILE, "height" to TILE, "fill" to scene.background))
        body.append(element("pattern", attrs, background + inner))
        return "url(#$id)"
    }

    private fun patternBody(fill: Fill): String? {
        val color = fill.color
        return when (fill.pattern) {
            PATTERN_STRIPES -> {
                element("rect", listOf("width" to "3", "height" to TILE, "fill" to color))
            }

            PATTERN_DOTS -> {
                element("circle", listOf("cx" to "3", "cy" to "3", "r" to "2", "fill" to color))
            }

            PATTERN_GRID -> {
                element("rect", listOf("width" to TILE, "height" to "2", "fill" to color)) +
                    element("rect", listOf("width" to "2", "height" to TILE, "fill" to color))
            }

            else -> {
                null
            }
        }
    }
}
