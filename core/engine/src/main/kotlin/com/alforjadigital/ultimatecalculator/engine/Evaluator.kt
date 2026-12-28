// SPDX-FileCopyrightText: 2026 UltimateCalculator contributors
// SPDX-License-Identifier: GPL-3.0-or-later

package com.alforjadigital.ultimatecalculator.engine

/** What an evaluation gives. */
sealed interface Outcome {
    data class Success(val value: Value) : Outcome

    data class Failure(val error: CalcError) : Outcome
}

/**
 * Recursive descent over the tokens. From loosest to tightest: + −, then × ÷ and implied products
 * (2π), then the sign, then ^ (right to left, so −2^2 is −4), then ! and %.
 *
 * A term that is only a percentage, added or subtracted, is a share of what comes before it:
 * 200+10% is 220. Anywhere else % divides by a hundred. Parentheses left open close at the end.
 */
object Evaluator {
    /** Longest expression taken, so that no input can keep the phone busy. */
    const val MAX_TOKENS = 500
    private const val MAX_DEPTH = 100
    private val HUNDRED = Value.of(100)

    fun evaluate(
        tokens: List<Token>,
        angle: AngleUnit = AngleUnit.DEGREES,
        ans: Value = Value.ZERO
    ): Outcome = try {
        if (tokens.isEmpty()) fail(CalcError.INCOMPLETE)
        if (tokens.size > MAX_TOKENS) fail(CalcError.TOO_LARGE)
        Outcome.Success(Parse(tokens, angle, ans).all())
    } catch (e: CalcException) {
        Outcome.Failure(e.error)
    } catch (ignored: ArithmeticException) {
        // A value past what BigDecimal or big-math can hold.
        Outcome.Failure(CalcError.TOO_LARGE)
    }

    /** A term, and whether it was a bare percentage such as `10%`. */
    private data class Term(val value: Value, val percentOf: Value? = null)

    private class Parse(
        private val tokens: List<Token>,
        private val angle: AngleUnit,
        private val ans: Value
    ) {
        private var at = 0
        private var depth = 0

        private val next: Token? get() = tokens.getOrNull(at)

        fun all(): Value {
            val value = sum()
            if (at < tokens.size) fail(CalcError.SYNTAX)
            return value
        }

        private fun take(operator: Operator): Boolean {
            val found = (next as? Token.Binary)?.operator == operator
            if (found) at++
            return found
        }

        private fun sum(): Value {
            var total = product().value
            while (true) {
                val subtract = when {
                    take(Operator.ADD) -> false
                    take(Operator.SUBTRACT) -> true
                    else -> return total
                }
                val term = product()
                val amount = term.percentOf
                    ?.let { Arithmetic.multiply(total, term.value) }
                    ?: term.value
                total = if (subtract) {
                    Arithmetic.subtract(total, amount)
                } else {
                    Arithmetic.add(total, amount)
                }
            }
        }

        private fun product(): Term {
            var term = signed()
            while (true) {
                val value = when {
                    take(Operator.MULTIPLY) -> Arithmetic.multiply(term.value, signed().value)
                    take(Operator.DIVIDE) -> Arithmetic.divide(term.value, signed().value)
                    startsOperand(next) -> Arithmetic.multiply(term.value, signed().value)
                    else -> return term
                }
                term = Term(value)
            }
        }

        /** Whether [token] can follow a value without a sign, meaning a product. */
        private fun startsOperand(token: Token?): Boolean = when (token) {
            Token.Pi, Token.Euler, Token.Ans, Token.Open, is Token.Apply, is Token.Number -> true

            // "2 3" is nothing, but ")3" and "50%3" are products.
            is Token.Digit, Token.Point -> tokens[at - 1].let {
                it !is Token.Digit && it != Token.Point
            }

            else -> false
        }

        private fun signed(): Term {
            val negative = when {
                take(Operator.SUBTRACT) -> true
                take(Operator.ADD) -> false
                else -> return power()
            }
            val term = nested { signed() }
            return if (negative) term.copy(value = Arithmetic.negate(term.value)) else term
        }

        private fun power(): Term {
            val base = postfix()
            if (!take(Operator.POWER)) return base
            val exponent = nested { signed() }
            return Term(Arithmetic.power(base.value, exponent.value))
        }

        private fun postfix(): Term {
            var term = Term(primary())
            while (true) {
                term = when (next) {
                    Token.Factorial -> Term(Arithmetic.factorial(term.value))

                    Token.Percent ->
                        Term(Arithmetic.divide(term.value, HUNDRED), percentOf = term.value)

                    else -> return term
                }
                at++
            }
        }

        private fun primary(): Value {
            val token = next ?: fail(CalcError.INCOMPLETE)
            at++
            return when (token) {
                is Token.Digit, Token.Point -> {
                    at--
                    number()
                }

                is Token.Number -> token.value

                Token.Pi -> Arithmetic.pi()

                Token.Euler -> Arithmetic.e()

                Token.Ans -> ans

                Token.Open -> group()

                is Token.Apply -> apply(token.function, group())

                is Token.Binary, Token.Close, Token.Percent, Token.Factorial, Token.Exponent ->
                    fail(CalcError.SYNTAX)
            }
        }

        private fun group(): Value {
            val value = nested { sum() }
            if (next == Token.Close) {
                at++
            } else if (next != null) {
                fail(CalcError.SYNTAX)
            }
            return value
        }

        private fun <T> nested(block: () -> T): T {
            if (++depth > MAX_DEPTH) fail(CalcError.SYNTAX)
            val result = block()
            depth--
            return result
        }

        private fun number(): Value {
            val text = StringBuilder()
            var point = false
            while (true) {
                val token = next
                if (token is Token.Digit) {
                    text.append(token.digit)
                } else if (token == Token.Point) {
                    if (point) fail(CalcError.SYNTAX)
                    point = true
                    text.append('.')
                } else {
                    break
                }
                at++
            }
            if (text.none { it.isDigit() }) fail(CalcError.INCOMPLETE)
            if (next == Token.Exponent) text.append('E').append(exponent())
            return Arithmetic.check(Value.Exact(Rational.of(text.toString().toBigDecimal())))
        }

        private fun exponent(): Int {
            at++
            val negative = take(Operator.SUBTRACT)
            if (!negative) take(Operator.ADD)
            var exponent = 0
            var digits = 0
            while (true) {
                val token = next as? Token.Digit ?: break
                exponent = exponent * 10 + token.digit.digitToInt()
                if (++digits > 4) fail(CalcError.TOO_LARGE)
                at++
            }
            if (digits == 0) fail(CalcError.INCOMPLETE)
            return if (negative) -exponent else exponent
        }

        private fun apply(function: Function, x: Value): Value = when (function) {
            Function.SIN -> Arithmetic.sine(x, angle)
            Function.COS -> Arithmetic.cosine(x, angle)
            Function.TAN -> Arithmetic.tangent(x, angle)
            Function.ASIN -> Arithmetic.arcSine(x, angle)
            Function.ACOS -> Arithmetic.arcCosine(x, angle)
            Function.ATAN -> Arithmetic.arcTangent(x, angle)
            Function.LN -> Arithmetic.naturalLog(x)
            Function.LOG -> Arithmetic.decimalLog(x)
            Function.SQRT -> Arithmetic.squareRoot(x)
        }
    }
}
