// SPDX-FileCopyrightText: 2026 UltimateCalculator contributors
// SPDX-License-Identifier: GPL-3.0-or-later

package com.alforjadigital.ultimatecalculator.converter

import com.alforjadigital.ultimatecalculator.calculator.Key
import com.alforjadigital.ultimatecalculator.engine.MeasureUnit
import com.alforjadigital.ultimatecalculator.engine.Quantity
import com.alforjadigital.ultimatecalculator.engine.Rational
import com.alforjadigital.ultimatecalculator.engine.ResultFormat
import com.alforjadigital.ultimatecalculator.engine.Value
import java.math.BigDecimal

/** What the converter shows: a number being typed, its unit and the unit wanted. */
data class Conversion(
    /** The number as typed, with "." and "-" whatever the language. */
    val input: String = "1",
    val from: MeasureUnit = Quantity.LENGTH.usual.first,
    val to: MeasureUnit = Quantity.LENGTH.usual.second,
    /** The next digit starts a new number instead of going on with this one. */
    val fresh: Boolean = true,
    /** The number is the result of the calculation, so what comes back takes its place. */
    val fromResult: Boolean = false
) {
    val quantity: Quantity get() = from.quantity

    val result: Value get() = from.convert(Value.Exact(Rational.of(BigDecimal(input))), to)

    val shown: String get() = ResultFormat.format(result)

    fun press(key: Key): Conversion = when (key) {
        is Key.Digit -> digit(key.digit)
        Key.Point -> point()
        Key.Backspace -> backspace()
        Key.Clear -> copy(input = "0", fresh = true)
        Key.Negate -> negate()
        Key.Swap -> copy(from = to, to = from)
        else -> this
    }

    fun quantity(quantity: Quantity): Conversion = if (quantity == this.quantity) {
        this
    } else {
        copy(from = quantity.usual.first, to = quantity.usual.second)
    }

    /** Choosing the unit of the other side swaps them, rather than converting it into itself. */
    fun from(unit: MeasureUnit) = if (unit == to) copy(from = to, to = from) else copy(from = unit)

    fun to(unit: MeasureUnit) = if (unit == from) copy(from = to, to = from) else copy(to = unit)

    private fun digit(digit: Char): Conversion = when {
        fresh -> copy(input = digit.toString(), fresh = false)
        input.count(Char::isDigit) >= ResultFormat.DIGITS -> this
        input == "0" || input == "-0" -> copy(input = input.dropLast(1) + digit)
        else -> copy(input = input + digit)
    }

    private fun point(): Conversion = when {
        fresh -> copy(input = "0.", fresh = false)
        '.' in input -> this
        else -> copy(input = "$input.")
    }

    private fun backspace(): Conversion {
        // A result in scientific notation makes no sense with a digit less.
        val left = if ('E' in input) "" else input.dropLast(1)
        return if (left.none(Char::isDigit)) {
            copy(input = "0", fresh = true)
        } else {
            copy(input = left, fresh = false)
        }
    }

    private fun negate(): Conversion =
        copy(input = if (input.startsWith('-')) input.drop(1) else "-$input")
}
