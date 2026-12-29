// SPDX-FileCopyrightText: 2026 UltimateCalculator contributors
// SPDX-License-Identifier: GPL-3.0-or-later

package com.alforjadigital.ultimatecalculator.engine

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** Types [keys] as the keypad would: digits, ".", operators, % ! ( "p" for ( ) and "<" to erase. */
private fun type(keys: String, start: Expression = Expression()): Expression =
    keys.fold(start) { e, key ->
        when (key) {
            in '0'..'9' -> e.insert(Token.Digit(key))
            '.' -> e.insert(Token.Point)
            '+' -> e.operator(Operator.ADD)
            '−' -> e.operator(Operator.SUBTRACT)
            '×' -> e.operator(Operator.MULTIPLY)
            '÷' -> e.operator(Operator.DIVIDE)
            '^' -> e.operator(Operator.POWER)
            '%' -> e.postfix(Token.Percent)
            '!' -> e.postfix(Token.Factorial)
            'p' -> e.parenthesis()
            '<' -> e.backspace()
            'π' -> e.insert(Token.Pi)
            else -> error(key)
        }
    }

private val Expression.text get() = tokens.written()

private fun result(value: Long) =
    Expression(listOf(ResultFormat.token(Value.of(value))), fresh = true)

class ExpressionTest {
    @Test
    fun `typing builds the expression`() {
        assertEquals("12+3.5×4", type("12+3.5×4").text)
        assertEquals("50%+2!", type("50%+2!").text)
    }

    @Test
    fun `a second operator takes the place of the first`() {
        assertEquals("2×3", type("2+×3").text)
        assertEquals("2×−3", type("2×−3").text)
        assertEquals("2+3", type("2×−+3").text)
        assertEquals("2−3", type("2+−3").text)
    }

    @Test
    fun `only a minus may start`() {
        assertEquals("", type("+×÷").text)
        assertEquals("−5", type("−5").text)
        assertEquals("(−5", type("p+−5").text)
        assertEquals("", type("−+").text.trim('−'))
    }

    @Test
    fun `one point per number, with its zero`() {
        assertEquals("0.5", type(".5").text)
        assertEquals("1.23", type("1.2.3").text)
        assertEquals("1+0.", type("1+.").text)
        assertEquals("1.2+3.4", type("1.2+3.4").text)
        assertEquals(
            "12",
            type("12").moveTo(1).let { type(".", type(".", it)) }.text.filter {
                it != '.'
            }
        )
    }

    @Test
    fun `postfix marks need a value`() {
        assertEquals("", type("%!").text)
        assertEquals("2+", type("2+%").text)
    }

    @Test
    fun `one key opens and closes parentheses`() {
        assertEquals("(2+3)", type("p2+3p").text)
        assertEquals("2×(3)", type("2×p3p").text)
        assertEquals("2(", type("2p").text)
        assertEquals("((1))", type("pp1pp").text)
        val sine = Expression().insert(Token.Apply(Function.SIN))
        assertEquals("sin(30)", type("30p", sine).text)
    }

    @Test
    fun `erasing and moving the cursor`() {
        assertEquals("12", type("123<").text)
        assertEquals("", type("<").text)
        val moved = type("13").moveTo(1)
        assertEquals("123", type("2", moved).text)
        assertEquals("3", type("<", moved).text)
        assertEquals(0, moved.moveTo(-4).cursor)
        assertEquals(2, moved.moveTo(9).cursor)
    }

    @Test
    fun `after equals a digit starts over and an operator goes on`() {
        assertEquals("7", type("7", result(42)).text)
        assertEquals("42+1", type("+1", result(42)).text)
        assertEquals("(", type("p", result(42)).text)
        assertEquals("4", type("<", result(42)).text)
        assertEquals("423", type("3", result(42).moveTo(1)).text)
        assertEquals("342", type("3", result(42).moveTo(0)).text)
        assertEquals("42.", type(".", result(42).moveTo(1)).text)
    }

    @Test
    fun `a negative result keeps its sign under a power`() {
        val squared = result(-3).raise(listOf(Token.Digit('2')))
        assertEquals("(−3)^2", squared.text)
        assertEquals(Outcome.Success(Value.of(9)), Evaluator.evaluate(squared.tokens))
        assertEquals("−3+1", type("+1", result(-3)).text)
        assertEquals("", Expression().raise(listOf(Token.Digit('2'))).text)
    }

    @Test
    fun `a carried result is never misread`() {
        val product = result(-3).moveTo(0).insert(Token.Pi)
        assertEquals("π(−3)", product.text)
        val pasted = result(9).moveTo(1).paste(Tokenizer.tokenize("5")!!)
        assertEquals("95", pasted.text)
        val answered = Tokenizer.tokenize("2Ans")!!.withAnswer(Value.of(-3))
        assertEquals("2(−3)", answered.written())
        assertEquals(Outcome.Success(Value.of(-6)), Evaluator.evaluate(answered))
    }

    @Test
    fun `pasting goes in at the cursor, up to the limit`() {
        val pasted = Tokenizer.tokenize("2+2")!!
        assertEquals("2+2", result(9).paste(pasted).text)
        assertEquals("12+23", type("13").moveTo(1).paste(pasted).text)
        val full = type("1".repeat(Evaluator.MAX_TOKENS + 5))
        assertEquals(Evaluator.MAX_TOKENS, full.tokens.size)
        assertEquals(full, full.paste(pasted))
        assertTrue(full.clear().isEmpty)
    }

    @Test
    fun `digits are grouped, decimals and exponents are not`() {
        val spanish = Localizer(',', '.')
        fun shown(text: String) = spanish.render(Tokenizer.tokenize(text)!!).text
        assertEquals("1.234.567,12345+1.000", shown("1234567.12345+1000"))
        assertEquals("1,5E12345", shown("1.5E12345"))
        assertEquals("1E−1234", shown("1E−1234"))
        assertEquals("sin(1.000)", shown("sin(1000)"))
        val carried = spanish.render(result(-1234).raise(listOf(Token.Digit('2'))).tokens)
        assertEquals("(−1.234)^2", carried.text)
        assertEquals("−1.234", spanish.render(result(-1234).tokens).text)
    }

    @Test
    fun `screen offsets map back to cursor positions`() {
        val rendered = Localizer('.', ',').render(Tokenizer.tokenize("1234+sin(5")!!)
        assertEquals("1,234+sin(5", rendered.text)
        assertEquals(listOf(0, 2, 3, 4, 5, 6, 10, 11), rendered.positions)
        assertEquals(0, rendered.positionAt(0))
        assertEquals(5, rendered.positionAt(7))
        assertEquals(6, rendered.positionAt(9))
        assertEquals(7, rendered.positionAt(99))
    }

    @Test
    fun `results are written in the language`() {
        val spanish = Localizer(',', '.')
        assertEquals("−1.234.567,5", spanish.number("-1234567.5"))
        assertEquals("1234,5", spanish.number("1234.5", grouped = false))
        assertEquals("1,5E−12", spanish.number("1.5E-12"))
    }

    @Test
    fun `pasted text is read with the separators of the language`() {
        val spanish = Localizer(',', '.')
        val english = Localizer('.', ',')
        fun read(l: Localizer, text: String) = l.parse(text)?.written()
        assertEquals("1234", read(spanish, "1.234"))
        assertEquals("1.234", read(spanish, "1,234"))
        assertEquals("3.14", read(spanish, "3.14"))
        assertEquals("1234.5", read(spanish, "1.234,5"))
        assertEquals("1234.5", read(spanish, "1,234.5"))
        assertEquals("1234567", read(spanish, "1,234,567"))
        assertEquals("1.234", read(english, "1.234"))
        assertEquals("1234", read(english, "1,234"))
        assertEquals("1.5", read(english, "1,5"))
        assertEquals("0.125", read(english, "0,125"))
        assertEquals("12.5×2÷4−1", read(spanish, " 12,5 € * 2 / 4 – 1 = "))
        assertEquals("2×3", read(english, "2 x 3"))
        assertNull(read(english, "hello"))
        assertNull(read(english, "   "))
        assertNull(read(english, "1".repeat(2_000)))
    }
}
