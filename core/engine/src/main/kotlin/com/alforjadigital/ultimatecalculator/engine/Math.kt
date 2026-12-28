// SPDX-FileCopyrightText: 2026 UltimateCalculator contributors
// SPDX-License-Identifier: GPL-3.0-or-later

package com.alforjadigital.ultimatecalculator.engine

import ch.obermuhlner.math.big.BigDecimalMath
import java.math.BigDecimal
import java.math.BigInteger
import kotlin.math.abs
import kotlin.math.log10

/** Whether trigonometric functions read and give degrees or radians. */
enum class AngleUnit { DEGREES, RADIANS }

/**
 * The arithmetic, with the limits that keep every operation quick: nothing beyond 10^±10000, no
 * factorial above 3000, and fractions that grow too long continue as decimals.
 */
internal object Arithmetic {
    private const val MAX_MAGNITUDE = 9_999L
    private const val MAX_EXACT_BITS = 40_000
    private const val MAX_FACTORIAL = 3_000
    private const val CANCELLED_DIGITS = 45
    private const val TINY_DIGITS = 30
    private const val MAX_TRIG_MAGNITUDE = 15L
    private val MAX_EXPONENT = BigInteger.valueOf(1_000_000)
    private val LOG10_2 = log10(2.0)
    private val HALF_TURN = BigDecimal(180)

    fun check(value: Value): Value = when (value) {
        is Value.Exact -> {
            val r = value.rational
            val digits = (r.num.bitLength() - r.den.bitLength()) * LOG10_2
            when {
                r.num.signum() == 0 -> value
                digits > MAX_MAGNITUDE -> fail(CalcError.TOO_LARGE)
                r.bits > MAX_EXACT_BITS -> check(Value.Approx(value.toDecimal()))
                else -> value
            }
        }

        is Value.Approx -> {
            val d = value.decimal
            when {
                d.signum() == 0 -> Value.ZERO
                d.magnitude() > MAX_MAGNITUDE -> fail(CalcError.TOO_LARGE)
                d.magnitude() < -MAX_MAGNITUDE -> Value.ZERO
                else -> value
            }
        }
    }

    fun add(a: Value, b: Value): Value {
        if (a is Value.Exact && b is Value.Exact) return check(Value.Exact(a.rational + b.rational))
        val x = a.toDecimal()
        val y = b.toDecimal()
        val sum = x.add(y, WORKING)
        // What is left after two inexact terms cancel is rounding noise: √2×√2−2 is zero.
        val largest = maxOf(x.magnitude(), y.magnitude())
        val noise = sum.signum() != 0 && sum.magnitude() < largest - CANCELLED_DIGITS
        return if (noise) Value.ZERO else check(Value.Approx(sum))
    }

    fun subtract(a: Value, b: Value): Value = add(a, negate(b))

    fun negate(a: Value): Value = when (a) {
        is Value.Exact -> Value.Exact(-a.rational)
        is Value.Approx -> Value.Approx(a.decimal.negate())
    }

    fun multiply(a: Value, b: Value): Value = check(
        if (a is Value.Exact && b is Value.Exact) {
            Value.Exact(a.rational * b.rational)
        } else {
            Value.Approx(a.toDecimal().multiply(b.toDecimal(), WORKING))
        }
    )

    fun divide(a: Value, b: Value): Value {
        if (b.signum == 0) fail(CalcError.DIVIDE_BY_ZERO)
        return check(
            if (a is Value.Exact && b is Value.Exact) {
                Value.Exact(a.rational / b.rational)
            } else {
                Value.Approx(a.toDecimal().divide(b.toDecimal(), WORKING))
            }
        )
    }

    private fun wholeNumber(v: Value): BigInteger? = when (v) {
        is Value.Exact -> v.rational.num.takeIf { v.rational.isInteger }

        is Value.Approx -> v.decimal.takeIf { it.stripTrailingZeros().scale() <= 0 }
            ?.toBigInteger()
    }

    private fun log10Of(d: BigDecimal): Double {
        val magnitude = d.magnitude()
        return magnitude + log10(d.abs().scaleByPowerOfTen(-magnitude.toInt()).toDouble())
    }

    fun power(base: Value, exponent: Value): Value {
        val whole = wholeNumber(exponent)
        if (base.signum == 0) {
            return when (exponent.signum) {
                1 -> Value.ZERO
                0 -> Value.of(1)
                else -> fail(CalcError.DIVIDE_BY_ZERO)
            }
        }
        if (whole != null) return wholePower(base, whole)
        if (base.signum < 0) fail(CalcError.OUT_OF_DOMAIN)
        val x = base.toDecimal()
        val y = exponent.toDecimal()
        val estimate = log10Of(x) * y.toDouble()
        if (estimate > MAX_MAGNITUDE) fail(CalcError.TOO_LARGE)
        if (estimate < -MAX_MAGNITUDE) return Value.ZERO
        return check(Value.Approx(BigDecimalMath.pow(x, y, WORKING)))
    }

    private fun wholePower(base: Value, exponent: BigInteger): Value {
        val one = BigDecimal.ONE
        val magnitude = base.toDecimal().abs()
        if (magnitude.compareTo(one) == 0) {
            val negative = base.signum < 0 && exponent.testBit(0)
            return Value.of(if (negative) -1 else 1)
        }
        if (exponent.abs() > MAX_EXPONENT) {
            val grows = (magnitude > one) == (exponent.signum() > 0)
            if (grows) fail(CalcError.TOO_LARGE)
            return Value.ZERO
        }
        val n = exponent.toInt()
        val estimate = log10Of(base.toDecimal()) * n
        if (estimate > MAX_MAGNITUDE) fail(CalcError.TOO_LARGE)
        if (estimate < -MAX_MAGNITUDE) return Value.ZERO
        if (base is Value.Exact && base.rational.bits.toLong() * abs(n) <= MAX_EXACT_BITS) {
            val r = base.rational
            val raised = Rational.of(r.num.pow(abs(n)), r.den.pow(abs(n)))
            return check(Value.Exact(if (n < 0) Rational.of(1) / raised else raised))
        }
        return check(Value.Approx(base.toDecimal().pow(n, WORKING)))
    }

    fun factorial(v: Value): Value {
        val n = wholeNumber(v) ?: fail(CalcError.OUT_OF_DOMAIN)
        if (n.signum() < 0) fail(CalcError.OUT_OF_DOMAIN)
        if (n > BigInteger.valueOf(MAX_FACTORIAL.toLong())) fail(CalcError.TOO_LARGE)
        var product = BigInteger.ONE
        for (i in 2..n.toInt()) product *= BigInteger.valueOf(i.toLong())
        return check(Value.Exact(Rational.of(product)))
    }

    fun squareRoot(v: Value): Value {
        if (v.signum < 0) fail(CalcError.OUT_OF_DOMAIN)
        if (v.signum == 0) return Value.ZERO
        if (v is Value.Exact) {
            val num = v.rational.num.sqrt()
            val den = v.rational.den.sqrt()
            if (num * num == v.rational.num && den * den == v.rational.den) {
                return Value.Exact(Rational.of(num, den))
            }
        }
        return check(Value.Approx(BigDecimalMath.sqrt(v.toDecimal(), WORKING)))
    }

    fun naturalLog(v: Value): Value = positive(v) { BigDecimalMath.log(it, WORKING) }

    fun decimalLog(v: Value): Value = positive(v) { BigDecimalMath.log10(it, WORKING) }

    private fun positive(v: Value, function: (BigDecimal) -> BigDecimal): Value {
        if (v.signum <= 0) fail(CalcError.OUT_OF_DOMAIN)
        return check(Value.Approx(function(v.toDecimal())))
    }

    fun pi(): Value = Value.Approx(BigDecimalMath.pi(WORKING))

    fun e(): Value = Value.Approx(BigDecimalMath.e(WORKING))

    fun sine(v: Value, unit: AngleUnit): Value {
        val x = radians(v, unit)
        return snapped(BigDecimalMath.sin(x, WORKING), x)
    }

    fun cosine(v: Value, unit: AngleUnit): Value {
        val x = radians(v, unit)
        return snapped(BigDecimalMath.cos(x, WORKING), x)
    }

    fun tangent(v: Value, unit: AngleUnit): Value {
        val cos = cosine(v, unit)
        if (cos.signum == 0) fail(CalcError.OUT_OF_DOMAIN)
        return divide(sine(v, unit), cos)
    }

    /** The angle in radians, less than one turn away from zero when it was given in degrees. */
    private fun radians(v: Value, unit: AngleUnit): BigDecimal {
        val given = v.toDecimal()
        if (given.signum() != 0 && given.magnitude() >= MAX_TRIG_MAGNITUDE) {
            fail(CalcError.OUT_OF_DOMAIN)
        }
        if (unit == AngleUnit.RADIANS) return given
        val reduced = given.remainder(HALF_TURN.add(HALF_TURN), WORKING)
        return reduced.multiply(BigDecimalMath.pi(WORKING), WORKING).divide(HALF_TURN, WORKING)
    }

    /** sin(π) and cos(90°) are zero, not the rounding noise of π. */
    private fun snapped(result: BigDecimal, angle: BigDecimal): Value {
        val noise = result.signum() != 0 &&
            result.magnitude() < -TINY_DIGITS &&
            angle.magnitude() > -TINY_DIGITS / 3
        return if (noise) Value.ZERO else check(Value.Approx(result))
    }

    fun arcSine(v: Value, unit: AngleUnit): Value = inverse(v, unit) {
        BigDecimalMath.asin(it, WORKING)
    }

    fun arcCosine(v: Value, unit: AngleUnit): Value = inverse(v, unit) {
        // big-math leaves rounding noise where the answer is exactly zero.
        if (it.compareTo(BigDecimal.ONE) == 0) return@inverse BigDecimal.ZERO
        BigDecimalMath.acos(it, WORKING)
    }

    fun arcTangent(v: Value, unit: AngleUnit): Value =
        angle(BigDecimalMath.atan(v.toDecimal(), WORKING), unit)

    private fun inverse(v: Value, unit: AngleUnit, function: (BigDecimal) -> BigDecimal): Value {
        val x = v.toDecimal()
        if (x.abs() > BigDecimal.ONE) fail(CalcError.OUT_OF_DOMAIN)
        return angle(function(x), unit)
    }

    private fun angle(radians: BigDecimal, unit: AngleUnit): Value = check(
        Value.Approx(
            if (unit == AngleUnit.RADIANS) {
                radians
            } else {
                radians.multiply(HALF_TURN).divide(BigDecimalMath.pi(WORKING), WORKING)
            }
        )
    )
}
