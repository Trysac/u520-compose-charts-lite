# Architecture

compose-charts-lite is a pure Kotlin/JVM library with no dependencies beyond the standard library; it uses no Android or Compose code.

- `Charts.kt`: the three public chart functions, input validation and the value scale.
- `Layout.kt`: plot geometry shared by all drawing steps (margins, value to coordinate mapping).
- `Drawing.kt`: grid, axes, legend and series drawing as `DrawCommand`s.
- `Semantics.kt`: summary sentences, point labels and 48 unit touch rectangles.
- `Ticks.kt`: `niceTicks` using exact `BigDecimal` arithmetic.
- `Contrast.kt`: WCAG contrast ratio rounded to two decimals.
- `Svg.kt`: `toSvg` renders the same commands as SVG.
- `Text.kt`: the `DrawCommand` types and `FillKind`.
- `BlankInputException.kt`: `ChartException`, `Series`, `ChartSize` and `ChartStyle`.

Limits: at most 4 series, 10000 points per series, series names of 1 to 100 characters, scene sizes from 120 by 160 to 10000, and 500000 commands for `toSvg`. Every failure is a `ChartException` with a stable `code`.

Series are told apart by colour, dash (lines) and pattern (bars, areas). Style and series are validated when a chart function is called.
