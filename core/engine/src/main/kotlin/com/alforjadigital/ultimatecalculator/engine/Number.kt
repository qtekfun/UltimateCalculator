// SPDX-FileCopyrightText: 2026 UltimateCalculator contributors
// SPDX-License-Identifier: GPL-3.0-or-later

package com.alforjadigital.ultimatecalculator.engine

import java.math.BigDecimal
import java.math.BigInteger
import java.math.MathContext
import java.math.RoundingMode

/** Why a calculation has no result. The UI turns each one into words. */
enum class CalcError { DIVIDE_BY_ZERO, TOO_LARGE, OUT_OF_DOMAIN, INCOMPLETE, SYNTAX }

/** Carries a [CalcError] out of the recursive evaluation; never leaves the engine. */
internal class CalcException(val error: CalcError) : RuntimeException(error.name)

internal fun fail(error: CalcError): Nothing = throw CalcException(error)

/** Working precision of the inexact values, well above the digits ever shown. */
internal val WORKING: MathContext = MathContext(60, RoundingMode.HALF_EVEN)

/** A fraction in lowest terms with a positive denominator. */
@ConsistentCopyVisibility
data class Rational private constructor(val num: BigInteger, val den: BigInteger) {
    operator fun plus(other: Rational) = of(num * other.den + other.num * den, den * other.den)

    operator fun minus(other: Rational) = of(num * other.den - other.num * den, den * other.den)

    operator fun times(other: Rational) = of(num * other.num, den * other.den)

    operator fun div(other: Rational) = of(num * other.den, den * other.num)

    operator fun unaryMinus() = Rational(num.negate(), den)

    val isInteger: Boolean get() = den == BigInteger.ONE

    val bits: Int get() = num.bitLength() + den.bitLength()

    companion object {
        fun of(num: BigInteger, den: BigInteger = BigInteger.ONE): Rational {
            require(den.signum() != 0) { "zero denominator" }
            val gcd = num.gcd(den)
            val sign = den.signum().toBigInteger()
            return Rational(num / gcd * sign, den / gcd * sign)
        }

        fun of(value: Long) = of(BigInteger.valueOf(value))

        fun of(value: BigDecimal): Rational = if (value.scale() <= 0) {
            of(value.toBigIntegerExact())
        } else {
            of(value.unscaledValue(), BigInteger.TEN.pow(value.scale()))
        }
    }
}

/**
 * A number: an exact fraction while only the four operations and whole powers are involved, a long
 * decimal once something irrational (a root, a logarithm, π) takes part.
 */
sealed interface Value {
    data class Exact(val rational: Rational) : Value

    data class Approx(val decimal: BigDecimal) : Value

    fun toDecimal(): BigDecimal = when (this) {
        is Exact -> if (rational.isInteger) {
            BigDecimal(rational.num).round(WORKING)
        } else {
            BigDecimal(rational.num).divide(BigDecimal(rational.den), WORKING)
        }

        is Approx -> decimal
    }

    val signum: Int
        get() = when (this) {
            is Exact -> rational.num.signum()
            is Approx -> decimal.signum()
        }

    /** A text that [Value.restore] turns back into the same value, to keep `Ans` between runs. */
    fun save(): String = when (this) {
        is Exact -> "${rational.num}/${rational.den}"
        is Approx -> decimal.toString()
    }

    companion object {
        val ZERO: Value = Exact(Rational.of(0))

        fun of(value: Long): Value = Exact(Rational.of(value))

        fun restore(saved: String): Value? = runCatching {
            val parts = saved.split('/')
            if (parts.size == 2) {
                Exact(Rational.of(BigInteger(parts[0]), BigInteger(parts[1])))
            } else {
                Approx(BigDecimal(saved))
            }
        }.getOrNull()
    }
}

/** Power of ten of the first significant digit. */
internal fun BigDecimal.magnitude(): Long = precision().toLong() - scale() - 1
