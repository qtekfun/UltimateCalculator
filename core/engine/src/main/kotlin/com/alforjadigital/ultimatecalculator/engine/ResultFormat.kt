// SPDX-FileCopyrightText: 2026 UltimateCalculator contributors
// SPDX-License-Identifier: GPL-3.0-or-later

package com.alforjadigital.ultimatecalculator.engine

import java.math.MathContext
import java.math.RoundingMode

/**
 * Writes a value the way it is shown: up to 15 significant digits, and scientific notation from
 * 10^15 up and below 10^-9. The text uses "." and "E", whatever the language.
 */
object ResultFormat {
    const val DIGITS = 15
    private const val SMALLEST_PLAIN = -9L
    private val SHOWN = MathContext(DIGITS, RoundingMode.HALF_EVEN)

    fun format(value: Value): String {
        val rounded = value.toDecimal().round(SHOWN).stripTrailingZeros()
        if (rounded.signum() == 0) return "0"
        val magnitude = rounded.magnitude()
        if (magnitude < DIGITS && magnitude >= SMALLEST_PLAIN) return rounded.toPlainString()
        val mantissa = rounded.scaleByPowerOfTen(-magnitude.toInt()).toPlainString()
        return "${mantissa}E$magnitude"
    }

    /** [value] as a token to go on calculating with. */
    fun token(value: Value): Token.Number = Token.Number(value, format(value).replace('-', '−'))
}
