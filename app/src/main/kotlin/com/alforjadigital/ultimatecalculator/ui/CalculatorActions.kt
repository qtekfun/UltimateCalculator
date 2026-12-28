// SPDX-FileCopyrightText: 2026 UltimateCalculator contributors
// SPDX-License-Identifier: GPL-3.0-or-later

package com.alforjadigital.ultimatecalculator.ui

import com.alforjadigital.ultimatecalculator.calculator.Key
import com.alforjadigital.ultimatecalculator.data.HistoryEntry

/** Everything the calculator screen can ask for. */
data class CalculatorActions(
    val press: (Key) -> Unit = {},
    val moveCursor: (Int) -> Unit = {},
    val recall: (HistoryEntry) -> Unit = {},
    val delete: (HistoryEntry) -> Unit = {},
    val clearHistory: () -> Unit = {},
    val copy: (String) -> Unit = {},
    val paste: () -> Unit = {},
    val openConverter: () -> Unit = {},
    val openSettings: () -> Unit = {}
)
