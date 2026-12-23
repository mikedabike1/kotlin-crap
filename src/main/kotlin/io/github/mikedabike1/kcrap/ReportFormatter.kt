package io.github.mikedabike1.kcrap

import java.util.Locale

object ReportFormatter {
    fun formatTable(report: CrapReport): String {
        if (report.results.isEmpty()) {
            return "No Kotlin functions found."
        }
        val sb = StringBuilder()
        sb.appendLine(
            String.format(
                Locale.US,
                "%-40s %-24s %6s %8s %8s %s",
                "CLASS",
                "METHOD",
                "COMP",
                "COV",
                "CRAP",
                "STATUS",
            ),
        )
        sb.appendLine("-".repeat(98))
        for (result in report.results) {
            val shortClass = result.className.takeLast(40)
            val shortMethod = result.methodName.take(24)
            sb.appendLine(
                String.format(
                    Locale.US,
                    "%-40s %-24s %6d %7.1f%% %8.2f %s",
                    shortClass,
                    shortMethod,
                    result.complexity,
                    result.coverage * 100.0,
                    result.crapScore,
                    result.riskLevel.name,
                ),
            )
        }
        sb.appendLine("-".repeat(98))
        sb.appendLine(
            String.format(
                Locale.US,
                "Analyzed %d method(s) | Threshold: %.1f | High risk: %d | Max CRAP: %.2f",
                report.results.size,
                report.threshold,
                report.failingCount,
                report.maxScore,
            ),
        )
        return sb.toString()
    }

    fun formatJson(report: CrapReport): String {
        val items = report.results.joinToString(",\n") { result ->
            """
            |    {
            |      "file": "${escapeJson(result.file)}",
            |      "className": "${escapeJson(result.className)}",
            |      "methodName": "${escapeJson(result.methodName)}",
            |      "complexity": ${result.complexity},
            |      "coverage": ${String.format(Locale.US, "%.4f", result.coverage)},
            |      "crapScore": ${String.format(Locale.US, "%.4f", result.crapScore)},
            |      "riskLevel": "${result.riskLevel.name}"
            |    }
            """.trimMargin()
        }
        return """
        |{
        |  "threshold": ${String.format(Locale.US, "%.2f", report.threshold)},
        |  "failingCount": ${report.failingCount},
        |  "maxScore": ${String.format(Locale.US, "%.4f", report.maxScore)},
        |  "results": [
        |$items
        |  ]
        |}
        """.trimMargin()
    }

    private fun escapeJson(value: String): String =
        buildString(value.length) {
            for (ch in value) {
                when (ch) {
                    '\\' -> append("\\\\")
                    '"' -> append("\\\"")
                    '\n' -> append("\\n")
                    '\r' -> append("\\r")
                    '\t' -> append("\\t")
                    else -> append(ch)
                }
            }
        }
}
