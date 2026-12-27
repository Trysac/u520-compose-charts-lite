# Security notes

## Threat model

`io.github.trysac:compose-charts-lite` is a pure library without I/O.

Defended:

- **Untrusted input**: values, sizes, series names, palettes and colours are validated, and invalid input throws a documented `ChartException` with a stable `code`. NaN and infinite values are refused; series names are limited to 100 characters; series values to 10000 per series; at most 4 series.
- **SVG output**: text and series names are XML-escaped; colours and anchors are checked against a fixed pattern and set of values before they are written; `toSvg` refuses scenes with more than 500000 commands or any non-finite number.
- **Supply chain**: standard library only; every plugin and dependency pinned to an exact version in `build.gradle.kts`; every resolved configuration locked in `gradle.lockfile`; OSV-Scanner run over the locked dependencies; actions pinned by commit SHA.
- **Leaked secrets**: `gitleaks` runs locally and in CI.

Not defended:

- The library does not sanitise the content of rendered output beyond the escaping described above; callers rendering `Text` commands on a Compose canvas are responsible for their own output.
- Very large inputs within the limits are accepted and computed; no time or memory budget beyond these limits is enforced.
- No deserialization, network access or file I/O is performed, so those classes of risk do not apply.

## Publishing

The package is not published. Releases would be git tags; publishing to Maven Central would need a namespace account and a signing key, which are never stored in the repository.

To report a vulnerability, see [SECURITY.md](../SECURITY.md).
