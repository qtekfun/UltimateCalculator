// SPDX-FileCopyrightText: 2026 UltimateCalculator contributors
// SPDX-License-Identifier: GPL-3.0-or-later

package com.alforjadigital.ultimatecalculator.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.alforjadigital.ultimatecalculator.R
import com.alforjadigital.ultimatecalculator.data.HistoryEntry
import com.alforjadigital.ultimatecalculator.engine.Localizer
import com.alforjadigital.ultimatecalculator.engine.Tokenizer
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

private fun HistoryEntry.day(): LocalDate =
    Instant.ofEpochMilli(time).atZone(ZoneId.systemDefault()).toLocalDate()

/** Past calculations grouped by day, newest first. */
@Composable
fun HistoryList(
    entries: List<HistoryEntry>,
    localizer: Localizer,
    actions: CalculatorActions,
    onRecall: (HistoryEntry) -> Unit,
    modifier: Modifier = Modifier,
    today: LocalDate = LocalDate.now()
) {
    var confirmClear by remember { mutableStateOf(false) }
    Column(modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                stringResource(R.string.history),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.weight(1f)
            )
            if (entries.isNotEmpty()) {
                TextButton(onClick = { confirmClear = true }) {
                    Text(stringResource(R.string.history_clear))
                }
            }
        }
        if (entries.isEmpty()) {
            Text(
                stringResource(R.string.history_empty),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp)
            )
        } else {
            val locale = LocalConfiguration.current.locales[0]
            val dates = remember(locale) {
                DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale)
            }
            val days = remember(entries) { entries.groupBy { it.day() }.toList() }
            LazyColumn(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                days.forEach { (day, ofDay) ->
                    item(key = day.toString()) {
                        Text(
                            when (day) {
                                today -> stringResource(R.string.today)
                                today.minusDays(1) -> stringResource(R.string.yesterday)
                                else -> dates.format(day)
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 12.dp, bottom = 6.dp)
                        )
                    }
                    itemsIndexed(ofDay, key = { _, entry -> entry.id }) { index, entry ->
                        Entry(entry, index, ofDay.size, localizer, actions, onRecall)
                    }
                }
                item {
                    Text(
                        stringResource(R.string.history_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(top = 12.dp)
                    )
                }
            }
        }
    }
    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            text = { Text(stringResource(R.string.history_clear_question)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmClear = false
                    actions.clearHistory()
                }) { Text(stringResource(R.string.delete)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Entry(
    entry: HistoryEntry,
    index: Int,
    count: Int,
    localizer: Localizer,
    actions: CalculatorActions,
    onRecall: (HistoryEntry) -> Unit
) {
    var menu by remember { mutableStateOf(false) }
    val expression = remember(entry, localizer) {
        Tokenizer.tokenize(entry.expression)?.let { localizer.render(it).text }.orEmpty()
    }
    // A group of rows with large corners outside and small ones between them.
    val outer = 20.dp
    val inner = 4.dp
    val top = if (index == 0) outer else inner
    val bottom = if (index == count - 1) outer else inner
    Box {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            shape = RoundedCornerShape(top, top, bottom, bottom),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                Modifier
                    .combinedClickable(
                        onClick = { onRecall(entry) },
                        onLongClick = { menu = true }
                    )
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    expression,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.End
                )
                Text(
                    localizer.number(entry.result),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.End
                )
            }
        }
        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.copy_result)) },
                onClick = {
                    menu = false
                    actions.copy(localizer.number(entry.result, grouped = false))
                }
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.copy_expression)) },
                onClick = {
                    menu = false
                    actions.copy(expression.filterNot { it == localizer.grouping })
                }
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.delete)) },
                onClick = {
                    menu = false
                    actions.delete(entry)
                }
            )
        }
    }
}
