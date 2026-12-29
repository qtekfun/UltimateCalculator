// SPDX-FileCopyrightText: 2026 UltimateCalculator contributors
// SPDX-License-Identifier: GPL-3.0-or-later

package com.alforjadigital.ultimatecalculator.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.alforjadigital.ultimatecalculator.engine.AngleUnit
import com.alforjadigital.ultimatecalculator.engine.MeasureUnit
import com.alforjadigital.ultimatecalculator.engine.Quantity
import com.alforjadigital.ultimatecalculator.engine.Value
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

enum class ThemeMode { SYSTEM, LIGHT, DARK }

data class Settings(
    val theme: ThemeMode = ThemeMode.SYSTEM,
    val pureBlack: Boolean = false,
    val systemColors: Boolean = false,
    val haptics: Boolean = true,
    val angle: AngleUnit = AngleUnit.DEGREES,
    val scientificOpen: Boolean = false,
    /** The units used last in the converter, always of the same quantity. */
    val convertFrom: MeasureUnit = Quantity.LENGTH.usual.first,
    val convertTo: MeasureUnit = Quantity.LENGTH.usual.second
)

/** What the user chose, and the last answer (`Ans`). */
class SettingsStore(private val store: DataStore<Preferences>) {
    val settings: Flow<Settings> = store.safeData().map { it.toSettings() }

    suspend fun update(change: (Settings) -> Settings) {
        store.edit { preferences ->
            val new = change(preferences.toSettings())
            preferences[THEME] = new.theme.name
            preferences[PURE_BLACK] = new.pureBlack
            preferences[SYSTEM_COLORS] = new.systemColors
            preferences[HAPTICS] = new.haptics
            preferences[ANGLE] = new.angle.name
            preferences[SCIENTIFIC] = new.scientificOpen
            preferences[CONVERT_FROM] = new.convertFrom.name
            preferences[CONVERT_TO] = new.convertTo.name
        }
    }

    suspend fun answer(): Value = store.safeData().first()[ANSWER]?.let(Value::restore)
        ?: Value.ZERO

    suspend fun saveAnswer(value: Value) {
        store.edit { it[ANSWER] = value.save() }
    }

    /** The number kept with the memory keys, or null. */
    suspend fun memory(): Value? = store.safeData().first()[MEMORY]?.let(Value::restore)

    suspend fun saveMemory(value: Value?) {
        store.edit { if (value == null) it.remove(MEMORY) else it[MEMORY] = value.save() }
    }

    private fun Preferences.toSettings(): Settings {
        val defaults = Settings()
        val from = unit(CONVERT_FROM)
        val to = unit(CONVERT_TO)
        val usable = from != null && to != null && from.quantity == to.quantity
        return Settings(
            theme = ThemeMode.entries.firstOrNull { it.name == this[THEME] } ?: defaults.theme,
            pureBlack = this[PURE_BLACK] ?: defaults.pureBlack,
            systemColors = this[SYSTEM_COLORS] ?: defaults.systemColors,
            haptics = this[HAPTICS] ?: defaults.haptics,
            angle = AngleUnit.entries.firstOrNull { it.name == this[ANGLE] } ?: defaults.angle,
            scientificOpen = this[SCIENTIFIC] ?: defaults.scientificOpen,
            convertFrom = from.takeIf { usable } ?: defaults.convertFrom,
            convertTo = to.takeIf { usable } ?: defaults.convertTo
        )
    }

    private fun Preferences.unit(key: Preferences.Key<String>): MeasureUnit? =
        MeasureUnit.entries.firstOrNull { it.name == this[key] }

    private companion object {
        val THEME = stringPreferencesKey("theme")
        val PURE_BLACK = booleanPreferencesKey("pure_black")
        val SYSTEM_COLORS = booleanPreferencesKey("system_colors")
        val HAPTICS = booleanPreferencesKey("haptics")
        val ANGLE = stringPreferencesKey("angle")
        val SCIENTIFIC = booleanPreferencesKey("scientific_open")
        val ANSWER = stringPreferencesKey("answer")
        val MEMORY = stringPreferencesKey("memory")
        val CONVERT_FROM = stringPreferencesKey("convert_from")
        val CONVERT_TO = stringPreferencesKey("convert_to")
    }
}

/** An unreadable file means defaults, not a crash. */
internal fun DataStore<Preferences>.safeData(): Flow<Preferences> = data.catch {
    if (it is IOException) {
        emit(androidx.datastore.preferences.core.emptyPreferences())
    } else {
        throw it
    }
}
