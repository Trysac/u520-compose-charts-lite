# Testing

## Running

```sh
java scripts/Gradle.java test   # JUnit 5 and jqwik tests
java scripts/Check.java         # every gate, as CI and the factory run it
```

## Test files

- `src/test/kotlin/io/github/trysac/compose_charts_lite/TextTest.kt`: example tests of the chart functions (`ChartsTest`: scene data, bar zero and negatives, gaps, NaN and infinity, summary and touch rectangles, dash and pattern differences, size and series limits, the README example), of ticks, contrast and style validation (`ScaleAndStyleTest`), and of the SVG writer (`SvgTest`: a golden SVG, roles and titles, escaping, patterns, refused scenes).
- `src/test/kotlin/io/github/trysac/compose_charts_lite/TextPropertiesTest.kt`: property tests. `ChartPropertiesTest.pointsStayInPlot` checks that random series keep point order and stay inside the plot area; `TickPropertiesTest.ticksCoverTheRange` checks that ticks cover the input range.

The tests run on the JUnit Platform with JUnit 5 and jqwik. No test uses the network.

## Policy

- Line coverage of the library (measured by Kover) must stay at or above 80 %; the gate fails below it.
- Tests exercise the public API and assert returned values, thrown exceptions and their messages.
- Property tests state invariants of random inputs.
- Tests are deterministic: no network, no wall clock.

## Layout

Tests live in `src/test/kotlin/` in the library's package.
