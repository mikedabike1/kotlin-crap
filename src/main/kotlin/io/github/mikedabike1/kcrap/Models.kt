package io.github.mikedabike1.kcrap

enum class RiskLevel {
    OK,
    HIGH,
}

data class MethodMetrics(
    val file: String,
    val className: String,
    val methodName: String,
    val cyclomaticComplexity: Int,
)

data class CoverageEntry(
    val className: String,
    val methodName: String,
    val covered: Int,
    val missed: Int,
) {
    val ratio: Double
        get() {
            val total = covered + missed
            return if (total <= 0) 0.0 else covered.toDouble() / total.toDouble()
        }
}

data class CrapResult(
    val file: String,
    val className: String,
    val methodName: String,
    val complexity: Int,
    val coverage: Double,
    val crapScore: Double,
    val riskLevel: RiskLevel,
)

data class CrapReport(
    val threshold: Double,
    val results: List<CrapResult>,
) {
    val failingCount: Int
        get() = results.count { it.riskLevel == RiskLevel.HIGH }

    val maxScore: Double
        get() = results.maxOfOrNull { it.crapScore } ?: 0.0
}
