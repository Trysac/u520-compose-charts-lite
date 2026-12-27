# compose-charts-lite

Computes accessible line, bar and area charts as draw commands and spoken descriptions that a Compose canvas can render directly. The layout is plain Kotlin data, so it can be tested on the JVM without a device.

## Installation

The package is not published. Install it from the repository:

```
git clone https://github.com/Trysac/u520-compose-charts-lite
cd u520-compose-charts-lite
java scripts/Gradle.java jar
```

The jar is written under `build/libs/`. It has no runtime dependencies.

## Usage

```kotlin
import io.github.trysac.compose_charts_lite.ChartSize
import io.github.trysac.compose_charts_lite.ChartStyle
import io.github.trysac.compose_charts_lite.Series
import io.github.trysac.compose_charts_lite.lineChart
import io.github.trysac.compose_charts_lite.toSvg

fun main() {
    val sales = Series("Sales", listOf(1.0, 3.0, 2.0))
    val scene = lineChart(listOf(sales), ChartSize(320.0, 200.0), ChartStyle())
    println(scene.semantics.summary) // Sales: 3 points, minimum 1, maximum 3, last 2
    println(toSvg(scene).startsWith("<svg"))
}
```

## Public API

- `lineChart`, `barChart`, `areaChart(series, size, style)` return a `ChartScene` holding `commands` (`MoveTo`, `LineTo`, `Rect`, `Text`, `Fill`) and `semantics` (a summary and one labelled point per data value, each with a touch rectangle of 48 by 48 units).
- `niceTicks(min, max, count)` returns round tick values; `contrastRatio(foreground, background)` returns the WCAG ratio rounded to two decimals.
- `toSvg(scene)` writes the commands as an SVG document with `role="img"` and a title.
- `ChartStyle` sets background, foreground, grid colour and a palette of one to four colours. `Series` holds a name of 1 to 100 characters and up to 10000 values.
- Limits: 1 to 4 series per chart; chart size from 120 by 160 to 10000; `toSvg` accepts up to 500000 commands.
- A `null` value is a gap, described as `no data`. `NaN` or infinity throws `ChartException`, which carries a stable `code` such as `invalid_value`, `invalid_size`, `invalid_series`, `low_contrast` or `invalid_color`.
- Series colours need a contrast ratio of at least 3.0 against the background. Series also differ by dash (lines) or pattern (bars and areas).
- `barChart` always includes zero, and negative bars hang below the zero line.

### Drawing on a Compose Canvas (untested)

This snippet was not compiled or run; the build has no Compose dependency.

```kotlin
Canvas(Modifier.fillMaxSize()) {
    val path = Path()
    for (c in scene.commands) when (c) {
        is MoveTo -> path.moveTo(c.x.toFloat(), c.y.toFloat())
        is LineTo -> path.lineTo(c.x.toFloat(), c.y.toFloat())
        is Fill -> { drawPath(path, Color.Black, style = Stroke(2f)); path.reset() }
        else -> Unit
    }
}
```

## What was tested

The logic ran on the JVM only. Nothing ran on a device, an emulator or iOS. No Compose rendering was tested.

## How to verify

```
java scripts/Gradle.java test
java scripts/Check.java
```

## Security

See [docs/SECURITY.md](docs/SECURITY.md).

## License

MIT.
