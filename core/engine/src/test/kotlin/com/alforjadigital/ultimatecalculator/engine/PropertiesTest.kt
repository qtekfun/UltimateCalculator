// SPDX-FileCopyrightText: 2026 UltimateCalculator contributors
// SPDX-License-Identifier: GPL-3.0-or-later

package com.alforjadigital.ultimatecalculator.engine

import java.math.BigDecimal
import java.math.BigInteger
import java.time.Duration
import kotlin.random.Random
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTimeoutPreemptively
import org.junit.jupiter.api.Test

/** Random expressions against an independent reckoning, and random garbage against the limits. */
class PropertiesTest {
    private class Sample(val text: String, val value: Rational)

    private fun number(random: Random): Sample {
        val cents = random.nextLong(1, 100_000)
        val text = BigDecimal.valueOf(cents, 2).toPlainString()
        return Sample(text, Rational.of(BigDecimal.valueOf(cents, 2)))
    }

    /** A random tree of the four operations, written with the parentheses that keep its shape. */
    private fun tree(random: Random, depth: Int): Sample {
        if (depth == 0 || random.nextInt(3) == 0) return number(random)
        val a = tree(random, depth - 1)
        val b = tree(random, depth - 1)
        return when (random.nextInt(4)) {
            0 -> Sample("(${a.text}+${b.text})", a.value + b.value)

            1 -> Sample("(${a.text}−${b.text})", a.value - b.value)

            2 -> Sample("(${a.text}×${b.text})", a.value * b.value)

            else -> if (b.value.num == BigInteger.ZERO) {
                a
            } else {
                Sample("(${a.text}÷${b.text})", a.value / b.value)
            }
        }
    }

    @Test
    fun `the four operations are exact`() {
        val random = Random(1)
        repeat(3_000) {
            val sample = tree(random, 4)
            val outcome = Evaluator.evaluate(Tokenizer.tokenize(sample.text)!!)
            assertEquals(Outcome.Success(Value.Exact(sample.value)), outcome, sample.text)
        }
    }

    @Test
    fun `precedence matches a sum of products`() {
        val random = Random(2)
        repeat(2_000) {
            var total = Rational.of(0)
            val text = StringBuilder()
            repeat(random.nextInt(1, 6)) { term ->
                val first = number(random)
                val second = number(random)
                val negative = term > 0 && random.nextBoolean()
                if (term > 0) text.append(if (negative) '−' else '+')
                text.append(first.text).append('×').append(second.text)
                val product = first.value * second.value
                total = if (negative) total - product else total + product
            }
            assertEquals(ResultFormat.format(Value.Exact(total)), calc(text.toString()))
        }
    }

    @Test
    fun `identities of the functions hold to every shown digit`() {
        val random = Random(3)
        repeat(100) {
            val x = BigDecimal.valueOf(random.nextLong(1, 10_000_000), 4).toPlainString()
            val shown = calc(x)
            assertEquals(shown, calc("√($x)^2"), x)
            assertEquals(shown, calc("10^log($x)"), x)
            assertEquals(shown, calc("e^ln($x)"), x)
            assertEquals("1", calc("sin($x)^2+cos($x)^2"), x)
        }
    }

    @Test
    fun `random keys never crash or hang`() {
        val random = Random(4)
        val keys = (
            "0 1 2 3 4 5 6 7 8 9 9 9 . E + − × ÷ ^ ^ % ! ! ( ( ) ) " +
                "sin( cos( tan( asin( acos( atan( ln( log( √( π e Ans"
            ).split(' ')
        assertTimeoutPreemptively(Duration.ofSeconds(120)) {
            repeat(20_000) {
                val text = buildString {
                    repeat(random.nextInt(1, 40)) { append(keys.random(random)) }
                }
                AngleUnit.entries.forEach { calc(text, it) }
            }
        }
    }

    @Test
    fun `the worst expressions answer quickly`() {
        val heavy = listOf(
            "3000!+".repeat(80) + "1",
            "9^9999+".repeat(70) + "1",
            "π^20000×".repeat(60) + "1",
            "1.0000001^999999+".repeat(25) + "1",
            "sin(".repeat(100) + "1",
            "ln(".repeat(3) + "10^9999",
            "1÷3000!+".repeat(60) + "1",
            "10^9999.5÷".repeat(30) + "1",
            "e^22000+".repeat(30) + "1",
            "99999^0.999+".repeat(40) + "1"
        )
        heavy.forEach { text ->
            assertTimeoutPreemptively(Duration.ofSeconds(10), { calc(text) }, text.take(30))
        }
    }
}
