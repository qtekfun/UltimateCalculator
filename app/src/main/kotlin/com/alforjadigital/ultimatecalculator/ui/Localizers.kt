// SPDX-FileCopyrightText: 2026 UltimateCalculator contributors
// SPDX-License-Identifier: GPL-3.0-or-later

package com.alforjadigital.ultimatecalculator.ui

import com.alforjadigital.ultimatecalculator.engine.Localizer
import java.text.DecimalFormatSymbols
import java.util.Locale

/** The separators of [locale]; digits are always 0 to 9. */
fun localizer(locale: Locale): Localizer {
    val symbols = DecimalFormatSymbols.getInstance(locale)
    // Some languages write the decimal mark or the grouping with marks nobody can type.
    val decimal = if (symbols.decimalSeparator == ',') ',' else '.'
    val grouping = symbols.groupingSeparator.takeUnless { it == decimal }
        ?: if (decimal == ',') '.' else ','
    return Localizer(decimal, grouping)
}
