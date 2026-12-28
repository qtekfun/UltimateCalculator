// SPDX-FileCopyrightText: 2026 UltimateCalculator contributors
// SPDX-License-Identifier: GPL-3.0-or-later

package com.alforjadigital.ultimatecalculator.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/**
 * One past calculation: the expression and its result, written as the engine writes them (with "."
 * as decimal mark), and when it was done.
 */
@Serializable
data class HistoryEntry(val id: Long, val expression: String, val result: String, val time: Long)

/** The latest calculations, newest first, kept on the device only. */
class HistoryStore(private val store: DataStore<Preferences>) {
    val entries: Flow<List<HistoryEntry>> = store.safeData().map { decode(it[KEY]) }

    suspend fun add(expression: String, result: String, time: Long) {
        change { entries ->
            val id = (entries.maxOfOrNull { it.id } ?: 0) + 1
            (listOf(HistoryEntry(id, expression, result, time)) + entries).take(LIMIT)
        }
    }

    suspend fun delete(id: Long) {
        change { entries -> entries.filterNot { it.id == id } }
    }

    suspend fun clear() {
        change { emptyList() }
    }

    private suspend fun change(new: (List<HistoryEntry>) -> List<HistoryEntry>) {
        store.edit { it[KEY] = Json.encodeToString(new(decode(it[KEY]))) }
    }

    private fun decode(saved: String?): List<HistoryEntry> = try {
        saved?.let { Json.decodeFromString<List<HistoryEntry>>(it) }.orEmpty()
    } catch (ignored: SerializationException) {
        emptyList()
    } catch (ignored: IllegalArgumentException) {
        emptyList()
    }

    companion object {
        const val LIMIT = 100
        private val KEY = stringPreferencesKey("history")
    }
}
