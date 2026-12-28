// SPDX-FileCopyrightText: 2026 UltimateCalculator contributors
// SPDX-License-Identifier: GPL-3.0-or-later

package com.alforjadigital.ultimatecalculator.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.alforjadigital.ultimatecalculator.R
import com.alforjadigital.ultimatecalculator.calculator.CalculatorState
import com.alforjadigital.ultimatecalculator.calculator.Key
import com.alforjadigital.ultimatecalculator.data.HistoryEntry
import com.alforjadigital.ultimatecalculator.data.Settings
import com.alforjadigital.ultimatecalculator.engine.Localizer
import com.alforjadigital.ultimatecalculator.engine.ResultFormat
import com.alforjadigital.ultimatecalculator.engine.Value

private val PANEL_FROM = 840.dp
private val PANEL_HEIGHT = 480.dp
private val PANEL_WIDTH = 320.dp
private val SHORT = 520.dp
private val WIDEST_KEYPAD = 560.dp
private val SIDE_BY_SIDE = 600.dp

/**
 * The calculator. On its side the scientific keys sit next to the numbers; on a wide screen the
 * history is always in view.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalculatorScreen(
    state: CalculatorState,
    settings: Settings,
    history: List<HistoryEntry>,
    localizer: Localizer,
    actions: CalculatorActions,
    modifier: Modifier = Modifier
) {
    var showHistory by rememberSaveable { mutableStateOf(false) }
    BoxWithConstraints(modifier.fillMaxSize().safeDrawingPadding()) {
        val shortScreen = maxHeight < SHORT
        val panel = maxWidth >= PANEL_FROM && maxHeight >= PANEL_HEIGHT
        val calculatorWidth = if (panel) maxWidth - PANEL_WIDTH else maxWidth
        val sideBySide = calculatorWidth > maxHeight &&
            (maxHeight < SHORT || calculatorWidth >= SIDE_BY_SIDE)
        Row(Modifier.fillMaxSize()) {
            Box(
                Modifier.weight(1f).fillMaxHeight(),
                contentAlignment = Alignment.BottomCenter
            ) {
                val openHistory = { showHistory = true }.takeUnless { panel }
                if (sideBySide) {
                    Landscape(state, settings, localizer, actions, openHistory)
                } else {
                    Portrait(state, settings, localizer, actions, openHistory)
                }
            }
            if (panel) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = MaterialTheme.shapes.extraLarge,
                    modifier = Modifier.width(PANEL_WIDTH).fillMaxHeight().padding(8.dp)
                ) {
                    HistoryList(history, localizer, actions, onRecall = actions.recall)
                }
            }
        }
        if (showHistory && !panel) {
            // On a short screen half a sheet would show next to nothing.
            val values = if (shortScreen) {
                setOf(SheetValue.Hidden, SheetValue.Expanded)
            } else {
                setOf(SheetValue.Hidden, SheetValue.PartiallyExpanded, SheetValue.Expanded)
            }
            ModalBottomSheet(
                onDismissRequest = { showHistory = false },
                sheetState = rememberBottomSheetState(SheetValue.Hidden, values)
            ) {
                HistoryList(history, localizer, actions, onRecall = {
                    actions.recall(it)
                    showHistory = false
                })
            }
        }
    }
}

@Composable
private fun TopBar(
    state: CalculatorState,
    localizer: Localizer,
    actions: CalculatorActions,
    openHistory: (() -> Unit)?,
    modifier: Modifier = Modifier,
    showMemory: Boolean = true
) {
    var menu by remember { mutableStateOf(false) }
    Row(
        modifier.fillMaxWidth().height(48.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (openHistory != null) {
            IconButton(onClick = openHistory) {
                Icon(
                    painterResource(R.drawable.ic_history),
                    contentDescription = stringResource(R.string.history)
                )
            }
        } else {
            Box(Modifier)
        }
        state.memory?.takeIf { showMemory }?.let { MemoryMark(it, localizer, Modifier.weight(1f)) }
        Box {
            IconButton(onClick = { menu = true }) {
                Icon(Icons.Default.MoreVert, contentDescription = stringResource(R.string.more))
            }
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                val result = state.preview
                    ?: state.previous?.let { localizer.render(state.expression.tokens).text }
                Item(R.string.copy_result, enabled = result != null) {
                    menu = false
                    val canonical = state.preview
                    actions.copy(
                        if (canonical != null) {
                            localizer.number(canonical, grouped = false)
                        } else {
                            result.orEmpty().filterNot { it == localizer.grouping }
                        }
                    )
                }
                Item(R.string.paste) {
                    menu = false
                    actions.paste()
                }
                Item(R.string.converter) {
                    menu = false
                    actions.openConverter()
                }
                Item(R.string.settings) {
                    menu = false
                    actions.openSettings()
                }
            }
        }
    }
}

/** The number in the memory, between the buttons of the bar. */
@Composable
private fun MemoryMark(value: Value, localizer: Localizer, modifier: Modifier = Modifier) {
    val number = localizer.number(ResultFormat.format(value))
    val spoken = stringResource(R.string.memory_is, number)
    Text(
        "M  $number",
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier.semantics { contentDescription = spoken }
    )
}

@Composable
private fun Item(label: Int, enabled: Boolean = true, onClick: () -> Unit) {
    DropdownMenuItem(
        text = { Text(stringResource(label)) },
        onClick = onClick,
        enabled = enabled
    )
}

@Composable
private fun Portrait(
    state: CalculatorState,
    settings: Settings,
    localizer: Localizer,
    actions: CalculatorActions,
    openHistory: (() -> Unit)?
) {
    BoxWithConstraints(
        Modifier.widthIn(max = WIDEST_KEYPAD).fillMaxSize().padding(horizontal = 12.dp)
    ) {
        val open = settings.scientificOpen
        val gap = if (open) 6.dp else 8.dp
        val width = maxWidth
        val height = maxHeight
        // Round keys when there is room, flatter ones when the display needs it.
        val basic = minOf((width - gap * 3) / 4, height * if (open) 0.078f else 0.112f)
        val scientific: Dp = minOf(height * 0.046f, 48.dp).coerceAtLeast(32.dp)
        Column(Modifier.fillMaxSize()) {
            TopBar(state, localizer, actions, openHistory)
            Display(state, localizer, actions, Modifier.weight(1f).fillMaxWidth())
            ScientificHandle(open, actions, Modifier.align(Alignment.CenterHorizontally))
            AnimatedVisibility(open, enter = expandVertically(), exit = shrinkVertically()) {
                KeyGrid(
                    scientificRows(state.second, settings.angle, state.memory != null),
                    scientific,
                    gap,
                    actions.press,
                    Modifier.padding(bottom = gap)
                )
            }
            KeyGrid(
                basicRows(localizer.decimal),
                basic,
                gap,
                actions.press,
                Modifier.padding(bottom = 8.dp)
            )
        }
    }
}

@Composable
private fun ScientificHandle(
    open: Boolean,
    actions: CalculatorActions,
    modifier: Modifier = Modifier
) {
    val spoken = stringResource(
        if (open) R.string.scientific_hide else R.string.scientific_show
    )
    FilledTonalButton(
        onClick = { actions.press(Key.Scientific) },
        modifier = modifier
            .padding(bottom = 2.dp)
            .semantics { contentDescription = spoken }
    ) {
        Text(stringResource(R.string.scientific) + if (open) "  ▾" else "  ▴")
    }
}

@Composable
private fun Landscape(
    state: CalculatorState,
    settings: Settings,
    localizer: Localizer,
    actions: CalculatorActions,
    openHistory: (() -> Unit)?
) {
    BoxWithConstraints(Modifier.fillMaxSize().padding(horizontal = 12.dp)) {
        val gap = 6.dp
        val key = minOf(maxHeight * 0.135f, 72.dp)
        val short = maxHeight < SHORT
        Column(Modifier.fillMaxSize()) {
            Box(Modifier.weight(1f).fillMaxWidth()) {
                TopBar(state, localizer, actions, openHistory, showMemory = !short)
                Display(
                    state,
                    localizer,
                    actions,
                    // When short, the calculation goes between the two buttons of the bar.
                    Modifier.fillMaxSize().padding(
                        start = if (short) 40.dp else 0.dp,
                        end = if (short) 40.dp else 0.dp,
                        top = if (short) 8.dp else 48.dp
                    ),
                    compact = short
                )
            }
            Row(
                Modifier.padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                KeyGrid(
                    scientificRows(state.second, settings.angle, state.memory != null),
                    key,
                    gap,
                    actions.press,
                    Modifier.weight(1f)
                )
                KeyGrid(
                    wideRows(localizer.decimal),
                    key,
                    gap,
                    actions.press,
                    Modifier.weight(1f)
                )
            }
        }
    }
}
