package io.github.mikedabike1.kcrap

import java.nio.file.Path
import kotlin.system.exitProcess

private data class CliOptions(
    val sourcePath: Path = Path.of("."),
    val jacocoPath: Path? = null,
    val threshold: Double = CrapCalculator.DEFAULT_THRESHOLD,
    val format: String = "table",
    val failOnThreshold: Boolean = false,
    val showHelp: Boolean = false,
)

fun main(args: Array<String>) {
    val options = parseArgs(args)
    if (options.showHelp) {
        printUsage()
        return
    }

    val methods = KotlinComplexityAnalyzer.analyzeDirectory(options.sourcePath)
    val coverageByKey = options.jacocoPath
        ?.let { JacocoXmlParser.parse(it) }
        ?.associateBy { "${it.className}#${it.methodName}" }
        .orEmpty()

    val results = methods.map { method ->
        val coverage = coverageByKey["${method.className}#${method.methodName}"]?.ratio ?: 0.0
        CrapCalculator.evaluate(method, coverage, options.threshold)
    }.sortedByDescending { it.crapScore }

    val report = CrapReport(threshold = options.threshold, results = results)
    val output = when (options.format.lowercase()) {
        "json" -> ReportFormatter.formatJson(report)
        "table" -> ReportFormatter.formatTable(report)
        else -> {
            System.err.println("Unsupported format: ${options.format}. Use 'table' or 'json'.")
            exitProcess(2)
        }
    }

    println(output)
    if (options.failOnThreshold && report.failingCount > 0) {
        exitProcess(1)
    }
}

private fun parseArgs(args: Array<String>): CliOptions {
    var options = CliOptions()
    var i = 0
    while (i < args.size) {
        when (val arg = args[i]) {
            "--source" -> {
                i++
                options = options.copy(sourcePath = Path.of(requireValue(args, i, arg)))
            }
            "--jacoco" -> {
                i++
                options = options.copy(jacocoPath = Path.of(requireValue(args, i, arg)))
            }
            "--threshold" -> {
                i++
                val value = requireValue(args, i, arg).toDoubleOrNull()
                    ?: error("Invalid threshold value: ${args[i]}")
                options = options.copy(threshold = value)
            }
            "--format" -> {
                i++
                options = options.copy(format = requireValue(args, i, arg))
            }
            "--fail-on-threshold" -> {
                options = options.copy(failOnThreshold = true)
            }
            "-h", "--help" -> {
                options = options.copy(showHelp = true)
            }
            else -> {
                System.err.println("Unknown option: $arg")
                printUsage()
                exitProcess(2)
            }
        }
        i++
    }
    return options
}

private fun requireValue(args: Array<String>, index: Int, flag: String): String {
    if (index >= args.size) {
        System.err.println("Missing value for $flag")
        printUsage()
        exitProcess(2)
    }
    return args[index]
}

private fun printUsage() {
    println(
        """
        kotlin-crap - CRAP (Change Risk Anti-Patterns) analysis tool for Kotlin

        Usage:
          kotlin-crap [options]

        Options:
          --source <path>        Kotlin source file or directory to analyze (default: .)
          --jacoco <path>        Optional JaCoCo XML coverage report path
          --threshold <number>   CRAP risk threshold (default: 30.0)
          --format <table|json>  Output format (default: table)
          --fail-on-threshold    Exit with code 1 if any method exceeds threshold
          -h, --help             Show this help message
        """.trimIndent(),
    )
}
