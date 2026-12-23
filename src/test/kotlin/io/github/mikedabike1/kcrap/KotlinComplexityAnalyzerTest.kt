package io.github.mikedabike1.kcrap

import kotlin.test.Test
import kotlin.test.assertEquals

class KotlinComplexityAnalyzerTest {
    @Test
    fun `counts branches and ignores comments and strings`() {
        val source = """
            package com.example

            class Demo {
                fun simple(): Int {
                    // if for while && ||
                    val msg = "if (a && b) { while (true) {} }"
                    return msg.length
                }

                fun branchy(x: Int, y: Boolean): Int {
                    if (x > 0 && y) {
                        for (i in 0..x) {
                            if (i == 2) return i
                        }
                    }
                    return 0
                }
            }
        """.trimIndent()

        val metrics = KotlinComplexityAnalyzer.analyzeSource("Demo.kt", source)
        assertEquals(2, metrics.size)
        assertEquals("com.example.Demo", metrics[0].className)
        assertEquals("simple", metrics[0].methodName)
        assertEquals(1, metrics[0].cyclomaticComplexity)
        assertEquals("branchy", metrics[1].methodName)
        // base 1 + if + && + for + if = 5
        assertEquals(5, metrics[1].cyclomaticComplexity)
    }

    @Test
    fun `ignores char literals lambdas and function types`() {
        val source = """
            package com.example

            class Parser {
                fun classify(ch: Char, transform: (Int) -> String): String {
                    val isBrace = ch == '{' || ch == '}'
                    val items = listOf(1, 2, 3).map { value -> transform(value) }
                    return if (isBrace) items.first() else "none"
                }
            }
        """.trimIndent()

        val metrics = KotlinComplexityAnalyzer.analyzeSource("Parser.kt", source)
        assertEquals(1, metrics.size)
        // base 1 + || + if = 3 (function type arrow and lambda arrow are NOT counted)
        assertEquals(3, metrics[0].cyclomaticComplexity)
    }

    @Test
    fun `handles when branches elvis catch and else`() {
        val source = """
            package com.example

            fun describe(value: Int?): String {
                val safe = value ?: return "null"
                return try {
                    when (safe) {
                        0 -> "zero"
                        1 -> "one"
                        else -> "many"
                    }
                } catch (e: Exception) {
                    "error"
                }
            }
        """.trimIndent()

        val metrics = KotlinComplexityAnalyzer.analyzeSource("describe.kt", source)
        assertEquals(1, metrics.size)
        assertEquals("com.example.DescribeKt", metrics[0].className)
        // base 1 + ?: + 2 non-else when entries + catch = 5
        assertEquals(5, metrics[0].cyclomaticComplexity)
    }

    @Test
    fun `resolves nested classes and companion objects`() {
        val source = """
            package com.example

            class Outer {
                class Inner {
                    fun run() = Unit
                }

                companion object {
                    fun create() = Outer()
                }
            }
        """.trimIndent()

        val metrics = KotlinComplexityAnalyzer.analyzeSource("Outer.kt", source)
        assertEquals(2, metrics.size)
        assertEquals("com.example.Outer\$Inner", metrics[0].className)
        assertEquals("run", metrics[0].methodName)
        assertEquals("com.example.Outer\$Companion", metrics[1].className)
        assertEquals("create", metrics[1].methodName)
    }
}
