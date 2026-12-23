# kotlin-crap

A starter CRAP (**Change Risk Anti-Patterns**) analysis CLI tool for Kotlin projects.

## What is CRAP?

The CRAP metric combines a method's cyclomatic complexity and test coverage to highlight risky code that is both complex and poorly tested:

```
CRAP(m) = comp(m)^2 * (1 - cov(m))^3 + comp(m)
```

- `comp(m)`: Cyclomatic complexity of method `m` (`>= 1`)
- `cov(m)`: Test coverage ratio of method `m` (`0.0` to `1.0`)

Commonly, a score above **30.0** is flagged as high risk.

## Requirements

- JDK 21+

## Build & Test

```bash
./gradlew check
```

## Usage

```bash
./gradlew run --args="--source src/main/kotlin --threshold 30.0 --format table"
```

With a JaCoCo XML coverage report:

```bash
./gradlew run --args="--source src/main/kotlin --jacoco build/reports/jacoco/test/jacocoTestReport.xml --fail-on-threshold"
```

### Options

| Flag | Description | Default |
| --- | --- | --- |
| `--source <path>` | Kotlin source file or directory to analyze | `.` |
| `--jacoco <path>` | Optional JaCoCo XML coverage report path | none (0% coverage) |
| `--threshold <number>` | CRAP score threshold for `HIGH` risk | `30.0` |
| `--format <table\|json>` | Output format | `table` |
| `--fail-on-threshold` | Exit with code `1` if any method exceeds threshold | `false` |
| `-h, --help` | Show usage help | — |

## Project Structure

- `CrapCalculator.kt` — Core CRAP score calculation and threshold evaluation
- `JacocoXmlParser.kt` — Parses JaCoCo XML reports into method coverage entries
- `KotlinComplexityAnalyzer.kt` — Lightweight zero-dependency complexity estimator
- `ReportFormatter.kt` — Table and JSON output formatters
- `Main.kt` — CLI entry point

## Roadmap

- Replace the starter lexical complexity estimator with Kotlin compiler AST (PSI/FIR) analysis
- Add Gradle plugin wrapper for seamless CI integration
- Support Kover XML coverage reports and per-class overrides
- Support baseline files and HTML report output

## License

MIT
