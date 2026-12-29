// SPDX-FileCopyrightText: 2026 UltimateCalculator contributors
// SPDX-License-Identifier: GPL-3.0-or-later

package com.alforjadigital.ultimatecalculator.engine

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.DynamicTest
import org.junit.jupiter.api.DynamicTest.dynamicTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestFactory

internal fun calc(
    text: String,
    angle: AngleUnit = AngleUnit.DEGREES,
    ans: Value = Value.ZERO
): String {
    val tokens = Tokenizer.tokenize(text) ?: return "unreadable"
    return when (val outcome = Evaluator.evaluate(tokens, angle, ans)) {
        is Outcome.Success -> ResultFormat.format(outcome.value)
        is Outcome.Failure -> outcome.error.name
    }
}

private fun table(vararg cases: Pair<String, String>, angle: AngleUnit = AngleUnit.DEGREES) =
    cases.map { (input, expected) ->
        dynamicTest("$input = $expected") { assertEquals(expected, calc(input, angle), input) }
    }

class EvaluatorTest {
    @TestFactory
    fun `four operations and precedence`(): List<DynamicTest> = table(
        "1+1" to "2",
        "1.250×3" to "3.75",
        "1250×3+18.5" to "3768.5",
        "2+3×4" to "14",
        "(2+3)×4" to "20",
        "10−4−3" to "3",
        "100÷10÷5" to "2",
        "7÷2" to "3.5",
        "0.1+0.2" to "0.3",
        "0.3−0.1−0.2" to "0",
        "1÷3×3" to "1",
        "1÷3+1÷3+1÷3" to "1",
        "1÷7×7−1" to "0",
        ".5+.5" to "1",
        "5.+1" to "6",
        "-3+1" to "-2",
        "−−3" to "3",
        "+3" to "3",
        "2×−3" to "-6",
        "2÷3" to "0.666666666666667",
        "−2÷3" to "-0.666666666666667",
        "999999999999999+1" to "1E15",
        "123456789×987654321" to "1.21932631112635E17",
        "1÷1000000000" to "0.000000001",
        "1÷10000000000" to "1E-10",
        "0×5" to "0"
    )

    @TestFactory
    fun percent(): List<DynamicTest> = table(
        "200+10%" to "220",
        "200−10%" to "180",
        "200×10%" to "20",
        "200÷10%" to "2000",
        "50%" to "0.5",
        "200+10%+10%" to "242",
        "200+−10%" to "180",
        "200+10%×2" to "200.2",
        "100+(5+5)%" to "110",
        "10%%" to "0.001",
        "50%4" to "2"
    )

    @TestFactory
    fun `powers, signs and implied products`(): List<DynamicTest> = table(
        "2^10" to "1024",
        "−2^2" to "-4",
        "(−2)^2" to "4",
        "2^−2" to "0.25",
        "2^3^2" to "512",
        "4^0.5" to "2",
        "8^(1÷3)" to "2",
        "0^0" to "1",
        "0^3" to "0",
        "1^999999999999" to "1",
        "(−1)^999999999999" to "-1",
        "2^−999999999999" to "0",
        "0.5^999999999999" to "0",
        "10^−20000" to "0",
        "0.5^100000" to "0",
        "1.5^2" to "2.25",
        "(1÷3)^2×9" to "1",
        "3(4+1)" to "15",
        "(2)(3)" to "6",
        "(2)3" to "6",
        "2π" to "6.28318530717959",
        "π2" to "6.28318530717959",
        "2√(9)" to "6",
        "1.00000001^1000000" to "1.01005016703367"
    )

    @TestFactory
    fun `roots, logarithms and factorials`(): List<DynamicTest> = table(
        "√(16)" to "4",
        "√(2)×√(2)" to "2",
        "√(2)×√(2)−2" to "0",
        "√(1÷4)" to "0.5",
        "√(0)" to "0",
        "√(2)" to "1.4142135623731",
        "ln(e)" to "1",
        "ln(1)" to "0",
        "log(1000)" to "3",
        "log(0.001)" to "-3",
        "e^1" to "2.71828182845905",
        "10^log(7)" to "7",
        "0!" to "1",
        "5!" to "120",
        "3!!" to "720",
        "20!÷18!" to "380",
        "25!" to "1.5511210043331E25",
        "1000!÷999!" to "1000"
    )

    @TestFactory
    fun `trigonometry in degrees`(): List<DynamicTest> = table(
        "sin(30)" to "0.5",
        "cos(60)" to "0.5",
        "tan(45)" to "1",
        "sin(0)" to "0",
        "sin(180)" to "0",
        "cos(90)" to "0",
        "sin(360000030)" to "0.5",
        "sin(−30)" to "-0.5",
        "tan(180)" to "0",
        "asin(0.5)" to "30",
        "acos(0.5)" to "60",
        "atan(1)" to "45",
        "asin(1)" to "90",
        "acos(−1)" to "180",
        "asin(−1)" to "-90",
        "acos(1)" to "0",
        "√(2)×sin(30)+π" to "3.84869943477634"
    )

    @TestFactory
    fun `trigonometry in radians`(): List<DynamicTest> = table(
        "sin(π)" to "0",
        "cos(π)" to "-1",
        "sin(π÷2)" to "1",
        "cos(π÷2)" to "0",
        "sin(1000000π)" to "0",
        "atan(1)×4−π" to "0",
        "sin(1)" to "0.841470984807897",
        angle = AngleUnit.RADIANS
    )

    @TestFactory
    fun errors(): List<DynamicTest> = table(
        "1÷0" to "DIVIDE_BY_ZERO",
        "1÷(2−2)" to "DIVIDE_BY_ZERO",
        "1÷sin(180)" to "DIVIDE_BY_ZERO",
        "0^−1" to "DIVIDE_BY_ZERO",
        "0^−0.5" to "DIVIDE_BY_ZERO",
        "√(−1)" to "OUT_OF_DOMAIN",
        "ln(0)" to "OUT_OF_DOMAIN",
        "log(−1)" to "OUT_OF_DOMAIN",
        "tan(90)" to "OUT_OF_DOMAIN",
        "tan(270)" to "OUT_OF_DOMAIN",
        "asin(2)" to "OUT_OF_DOMAIN",
        "sin(10^20)" to "OUT_OF_DOMAIN",
        "(−8)^0.5" to "OUT_OF_DOMAIN",
        "2.5!" to "OUT_OF_DOMAIN",
        "(−1)!" to "OUT_OF_DOMAIN",
        "π!" to "OUT_OF_DOMAIN",
        "3001!" to "TOO_LARGE",
        "9^9^9" to "TOO_LARGE",
        "10^10001" to "TOO_LARGE",
        "10^999999999" to "TOO_LARGE",
        "0.5^−999999999999" to "TOO_LARGE",
        "π^100000" to "TOO_LARGE",
        "10^9999.9×100" to "TOO_LARGE",
        "3000!×3000!" to "TOO_LARGE",
        "1E99999" to "TOO_LARGE",
        "1+" to "INCOMPLETE",
        "sin(" to "INCOMPLETE",
        "(" to "INCOMPLETE",
        "." to "INCOMPLETE",
        "1E" to "INCOMPLETE",
        "1)" to "SYNTAX",
        "1.2.3" to "SYNTAX",
        "×2" to "SYNTAX",
        "(1!)E" to "SYNTAX",
        "E" to "SYNTAX",
        "((1)2E)" to "INCOMPLETE"
    )

    @Test
    fun `open parentheses close at the end`() {
        assertEquals("14", calc("2×(3+4"))
        assertEquals("3", calc("√(√(81"))
    }

    @Test
    fun `scientific notation is read back`() {
        assertEquals("1500", calc("1.5E3"))
        assertEquals("0.0015", calc("1.5E−3"))
        assertEquals("2E20", calc("1E+20×2"))
    }

    @Test
    fun `ans keeps every digit`() {
        val third = Value.Exact(Rational.of(1) / Rational.of(3))
        assertEquals("1", calc("Ans×3", ans = third))
        assertEquals("0.666666666666667", calc("2Ans", ans = third))
    }

    @Test
    fun `limits of size`() {
        assertEquals("TOO_LARGE", calc("1+".repeat(Evaluator.MAX_TOKENS) + "1"))
        assertEquals("SYNTAX", calc("(".repeat(200) + "1"))
        assertEquals("SYNTAX", calc("−".repeat(200) + "1"))
        assertEquals("INCOMPLETE", calc(""))
    }

    @Test
    fun `unknown text is not an expression`() {
        assertNull(Tokenizer.tokenize("2+foo"))
    }

    @Test
    fun `values survive being saved`() {
        val values = listOf(
            Value.Exact(Rational.of(1) / Rational.of(-3)),
            Value.Approx(java.math.BigDecimal("3.14159265"))
        )
        values.forEach { assertEquals(it, Value.restore(it.save())) }
        assertNull(Value.restore("nonsense"))
        assertNull(Value.restore("1/0"))
    }
}
