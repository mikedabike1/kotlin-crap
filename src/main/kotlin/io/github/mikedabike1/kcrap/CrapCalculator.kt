package io.github.mikedabike1.kcrap

import kotlin.math.pow

/**
 * Calculates the Change Risk Anti-Patterns (CRAP) metric:
 *
 * `CRAP(m) = comp(m)^2 * (1 - cov(m))^3 + comp(m)`
 *
 * where `comp(m)` is cyclomatic complexity (>= 1) and `cov(m)` is coverage in `[0.0, 1.0]`.
 */
object CrapCalculator {
    const val DEFAULT_THRESHOLD = 30.0

    fun calculate(cyclomaticComplexity: Int, coverage: Double): Double {
        require(cyclomaticComplexity >= 1) {
            "Cyclomatic complexity must be at least 1, was $cyclomaticComplexity"
        }
        require(coverage in 0.0..1.0) {
            "Coverage must be between 0.0 and 1.0, was $coverage"
        }
        val comp = cyclomaticComplexity.toDouble()
        val uncovered = 1.0 - coverage
        return comp.pow(2) * uncovered.pow(3) + comp
    }

    fun evaluate(
        metrics: MethodMetrics,
        coverage: Double,
        threshold: Double = DEFAULT_THRESHOLD,
    ): CrapResult {
        val score = calculate(metrics.cyclomaticComplexity, coverage)
        val risk = if (score > threshold) RiskLevel.HIGH else RiskLevel.OK
        return CrapResult(
            file = metrics.file,
            className = metrics.className,
            methodName = metrics.methodName,
            complexity = metrics.cyclomaticComplexity,
            coverage = coverage,
            crapScore = score,
            riskLevel = risk,
        )
    }
}
