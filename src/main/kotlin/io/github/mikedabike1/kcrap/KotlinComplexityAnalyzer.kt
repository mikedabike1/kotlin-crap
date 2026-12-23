package io.github.mikedabike1.kcrap

import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.extension
import kotlin.io.path.isRegularFile

/**
 * Lightweight lexical estimator for Kotlin function cyclomatic complexity.
 *
 * Designed as an initial zero-dependency analyzer for the starter scaffold;
 * it can be swapped out for a Kotlin compiler PSI/FIR AST analyzer in future releases.
 */
object KotlinComplexityAnalyzer {
    private val packageRegex = Regex("""^\s*package\s+([A-Za-z0-9_.]+)""", RegexOption.MULTILINE)
    private val classRegex = Regex("""\b(?:class|object|interface)\s+([A-Za-z_][A-Za-z0-9_]*)""")
    private val funRegex = Regex("""\bfun\s+(?:<[^>]*>\s*)?(?:[A-Za-z0-9_.*<>]+\.)?([A-Za-z_][A-Za-z0-9_]*)\s*\(""")
    private val branchRegex = Regex("""\b(?:if|for|while|catch)\b|&&|\|\||\?:|->""")

    fun analyzeDirectory(root: Path): List<MethodMetrics> {
        if (!Files.exists(root)) return emptyList()
        val files = if (root.isRegularFile()) {
            listOf(root)
        } else {
            Files.walk(root).use { stream ->
                stream
                    .filter { it.isRegularFile() && it.extension == "kt" }
                    .toList()
            }
        }
        return files.flatMap { file ->
            val content = Files.readString(file)
            analyzeSource(file.toString(), content)
        }
    }

    fun analyzeSource(fileLabel: String, source: String): List<MethodMetrics> {
        val cleaned = stripCommentsAndStrings(source)
        val pkg = packageRegex.find(cleaned)?.groupValues?.get(1).orEmpty()
        val defaultClass = classRegex.find(cleaned)?.groupValues?.get(1) ?: fileLabel.substringAfterLast('/')
            .removeSuffix(".kt") + "Kt"
        val qualifiedClass = if (pkg.isNotEmpty()) "$pkg.$defaultClass" else defaultClass

        val matches = funRegex.findAll(cleaned).toList()
        val results = mutableListOf<MethodMetrics>()

        for ((index, match) in matches.withIndex()) {
            val methodName = match.groupValues[1]
            val bodyStart = match.range.last + 1
            val bodyEnd = if (index + 1 < matches.size) matches[index + 1].range.first else cleaned.length
            val body = extractFunctionBody(cleaned, bodyStart, bodyEnd)
            val complexity = 1 + branchRegex.findAll(body).count()
            results.add(
                MethodMetrics(
                    file = fileLabel,
                    className = qualifiedClass,
                    methodName = methodName,
                    cyclomaticComplexity = complexity,
                ),
            )
        }
        return results
    }

    private fun extractFunctionBody(source: String, startIndex: Int, fallbackEnd: Int): String {
        var idx = startIndex
        var parenDepth = 1
        while (idx < source.length && parenDepth > 0) {
            when (source[idx]) {
                '(' -> parenDepth++
                ')' -> parenDepth--
            }
            idx++
        }
        while (idx < fallbackEnd) {
            when (source[idx]) {
                '{' -> return extractBracedBlock(source, idx)
                '=' -> return source.substring(idx + 1, fallbackEnd)
            }
            idx++
        }
        return ""
    }

    private fun extractBracedBlock(source: String, openBraceIndex: Int): String {
        var depth = 0
        for (i in openBraceIndex until source.length) {
            when (source[i]) {
                '{' -> depth++
                '}' -> {
                    depth--
                    if (depth == 0) {
                        return source.substring(openBraceIndex + 1, i)
                    }
                }
            }
        }
        return source.substring(openBraceIndex + 1)
    }

    internal fun stripCommentsAndStrings(source: String): String {
        val out = StringBuilder(source.length)
        var i = 0
        while (i < source.length) {
            val c = source[i]
            val next = source.getOrNull(i + 1)
            when {
                c == '/' && next == '/' -> {
                    while (i < source.length && source[i] != '\n') i++
                }
                c == '/' && next == '*' -> {
                    i += 2
                    while (i + 1 < source.length && !(source[i] == '*' && source[i + 1] == '/')) i++
                    i += 2
                }
                c == '"' && source.startsWith("\"\"\"", i) -> {
                    i += 3
                    while (i < source.length && !source.startsWith("\"\"\"", i)) i++
                    i += 3
                }
                c == '"' -> {
                    i++
                    while (i < source.length) {
                        if (source[i] == '\\') {
                            i += 2
                            continue
                        }
                        if (source[i] == '"') {
                            i++
                            break
                        }
                        i++
                    }
                }
                else -> {
                    out.append(c)
                    i++
                }
            }
        }
        return out.toString()
    }
}
