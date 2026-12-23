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
}
