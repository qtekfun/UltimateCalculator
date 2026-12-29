// SPDX-FileCopyrightText: 2026 UltimateCalculator contributors
// SPDX-License-Identifier: GPL-3.0-or-later

package com.alforjadigital.ultimatecalculator.converter

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alforjadigital.ultimatecalculator.data.Settings
import com.alforjadigital.ultimatecalculator.data.SettingsStore
import com.alforjadigital.ultimatecalculator.engine.MeasureUnit
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

@HiltViewModel
class ConverterViewModel @Inject constructor(
    private val saved: SavedStateHandle,
    private val settingsStore: SettingsStore
) : ViewModel() {
    private val mutable = MutableStateFlow(restored())
    val state: StateFlow<Conversion> = mutable.asStateFlow()

    /** Starts with [result], the one on the calculator if any, and the units used last. */
    fun open(result: String?, settings: Settings) {
        change {
            Conversion(
                input = result ?: "1",
                from = settings.convertFrom,
                to = settings.convertTo,
                fromResult = result != null
            )
        }
    }

    fun change(edit: (Conversion) -> Conversion) {
        val before = mutable.value
        val after = edit(before)
        mutable.value = after
        saved[INPUT] = after.input
        saved[FROM] = after.from.name
        saved[TO] = after.to.name
        saved[FRESH] = after.fresh
        saved[FROM_RESULT] = after.fromResult
        if (after.from != before.from || after.to != before.to) {
            viewModelScope.launch {
                settingsStore.update { it.copy(convertFrom = after.from, convertTo = after.to) }
            }
        }
    }

    private fun restored(): Conversion {
        val input = saved.get<String>(INPUT) ?: return Conversion()
        return Conversion(
            input = input,
            from = MeasureUnit.valueOf(checkNotNull(saved[FROM])),
            to = MeasureUnit.valueOf(checkNotNull(saved[TO])),
            fresh = saved[FRESH] ?: true,
            fromResult = saved[FROM_RESULT] ?: false
        )
    }

    private companion object {
        const val INPUT = "input"
        const val FROM = "from"
        const val TO = "to"
        const val FRESH = "fresh"
        const val FROM_RESULT = "from_result"
    }
}
