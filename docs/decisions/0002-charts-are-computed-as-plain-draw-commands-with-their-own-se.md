# Charts are computed as plain draw commands with their own semantics

Status: accepted (generated, pending human review)

## Context

Chart libraries draw pixels a screen reader cannot describe, and their layout cannot be tested without a device.

## Decision

Chart functions return a ChartScene of plain data: draw commands (MoveTo, LineTo, Rect, Text, Fill) and semantics (summary, per-point label and 48 unit touch rectangle). The same commands are rendered as SVG. Series are separated by colour plus a dash or pattern, and series colours must reach a 3.0 contrast ratio. Validation happens when a chart function is called.

## Consequences

Layout is testable on the JVM and a Compose Canvas only has to replay the commands. The number of series is limited to four so colour, dash and pattern stay unique. Rendering on real devices is not covered by tests.
