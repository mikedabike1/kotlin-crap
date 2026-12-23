package io.github.mikedabike1.kcrap

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class CrapCalculatorTest {
    @Test
    fun `full coverage equals cyclomatic complexity`() {
        val score = CrapCalculator.calculate(cyclomaticComplexity = 10, coverage = 1.0)
        assertEquals(10.0, score, 0.0001)
    }

    @Test
    fun `zero coverage equals comp squared plus comp`() {
        val score = CrapCalculator.calculate(cyclomaticComplexity = 5, coverage = 0.0)
        assertEquals(30.0, score, 0.0001)
    }

    @Test
    fun `partial coverage computes expected score`() {
        // 10^2 * (1 - 0.5)^3 + 10 = 100 * 0.125 + 10 = 22.5
        val score = CrapCalculator.calculate(cyclomaticComplexity = 10, coverage = 0.5)
        assertEquals(22.5, score, 0.0001)
    }

    @Test
    fun `evaluate flags high risk above threshold`() {
        val metrics = MethodMetrics("Foo.kt", "com.example.Foo", "bar", 6)
        val result = CrapCalculator.evaluate(metrics, coverage = 0.0, threshold = 30.0)
        assertEquals(42.0, result.crapScore, 0.0001)
        assertEquals(RiskLevel.HIGH, result.riskLevel)
    }

    @Test
    fun `invalid inputs throw IllegalArgumentException`() {
        assertFailsWith<IllegalArgumentException> {
            CrapCalculator.calculate(cyclomaticComplexity = 0, coverage = 0.5)
        }
        assertFailsWith<IllegalArgumentException> {
            CrapCalculator.calculate(cyclomaticComplexity = 2, coverage = 1.2)
        }
    }
}
