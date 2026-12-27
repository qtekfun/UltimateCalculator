// SPDX-FileCopyrightText: 2026 UltimateCalculator contributors
// SPDX-License-Identifier: GPL-3.0-or-later

package com.qtekfun.ultimatecalculator.ui

import com.qtekfun.ultimatecalculator.calculator.Key
import com.qtekfun.ultimatecalculator.data.HistoryEntry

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
