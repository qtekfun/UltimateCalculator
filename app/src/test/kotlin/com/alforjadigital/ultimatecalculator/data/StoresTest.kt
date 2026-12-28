// SPDX-FileCopyrightText: 2026 UltimateCalculator contributors
// SPDX-License-Identifier: GPL-3.0-or-later

package com.alforjadigital.ultimatecalculator.data

import androidx.datastore.preferences.core.mutablePreferencesOf
import androidx.datastore.preferences.core.stringPreferencesKey
import com.alforjadigital.ultimatecalculator.engine.AngleUnit
import com.alforjadigital.ultimatecalculator.engine.MeasureUnit
import com.alforjadigital.ultimatecalculator.engine.Value
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test

class StoresTest {
    @Test
    fun `settings are kept, one change at a time`() = runTest {
        val store = SettingsStore(FakeStore())
        assertEquals(Settings(), store.settings.first())
        val changed = Settings(
            theme = ThemeMode.DARK,
            pureBlack = true,
            systemColors = true,
            haptics = false,
            angle = AngleUnit.RADIANS,
            scientificOpen = true,
            convertFrom = MeasureUnit.CELSIUS,
            convertTo = MeasureUnit.KELVIN
        )
        store.update { changed }
        store.update { it.copy(haptics = true) }
        assertEquals(changed.copy(haptics = true), store.settings.first())
    }

    @Test
    fun `values from another version fall back to the defaults`() = runTest {
        val saved = mutablePreferencesOf(
            stringPreferencesKey("theme") to "SEPIA",
            stringPreferencesKey("angle") to "GRADIANS",
            stringPreferencesKey("answer") to "?",
            stringPreferencesKey("convert_from") to "METER",
            stringPreferencesKey("convert_to") to "LITER"
        )
        val store = SettingsStore(FakeStore(saved))
        assertEquals(Settings(), store.settings.first())
        assertEquals(Value.ZERO, store.answer())
    }

    @Test
    fun `the last answer is kept exactly`() = runTest {
        val store = SettingsStore(FakeStore())
        assertEquals(Value.ZERO, store.answer())
        store.saveAnswer(Value.of(42))
        assertEquals(Value.of(42), store.answer())
    }

    @Test
    fun `an unreadable file gives defaults, another failure is not hidden`() = runTest {
        assertEquals(Settings(), SettingsStore(BrokenStore()).settings.first())
        assertEquals(emptyList<HistoryEntry>(), HistoryStore(BrokenStore()).entries.first())
        assertThrows(IllegalStateException::class.java) {
            kotlinx.coroutines.runBlocking {
                SettingsStore(BrokenStore(IllegalStateException())).settings.first()
            }
        }
    }

    @Test
    fun `history is newest first and can be trimmed`() = runTest {
        val store = HistoryStore(FakeStore())
        store.add("1+1", "2", 10)
        store.add("2+2", "4", 20)
        assertEquals(listOf("2+2", "1+1"), store.entries.first().map { it.expression })
        store.delete(store.entries.first().first().id)
        assertEquals(listOf("1+1"), store.entries.first().map { it.expression })
        store.clear()
        assertEquals(emptyList<HistoryEntry>(), store.entries.first())
    }

    @Test
    fun `history holds the last hundred`() = runTest {
        val store = HistoryStore(FakeStore())
        repeat(HistoryStore.LIMIT + 5) { store.add("$it", "$it", it.toLong()) }
        val entries = store.entries.first()
        assertEquals(HistoryStore.LIMIT, entries.size)
        assertEquals("104", entries.first().expression)
        assertEquals(entries.size, entries.map { it.id }.toSet().size)
    }

    @Test
    fun `damaged history reads as empty and is written over`() = runTest {
        for (damaged in listOf("not json", "{}", """[{"id":1}]""")) {
            val saved = mutablePreferencesOf(stringPreferencesKey("history") to damaged)
            val store = HistoryStore(FakeStore(saved))
            assertEquals(emptyList<HistoryEntry>(), store.entries.first())
            store.add("1+1", "2", 1)
            assertEquals(1, store.entries.first().size)
        }
    }
}
