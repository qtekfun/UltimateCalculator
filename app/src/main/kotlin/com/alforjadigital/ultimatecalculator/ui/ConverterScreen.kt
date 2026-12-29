// SPDX-FileCopyrightText: 2026 UltimateCalculator contributors
// SPDX-License-Identifier: GPL-3.0-or-later

package com.alforjadigital.ultimatecalculator.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alforjadigital.ultimatecalculator.R
import com.alforjadigital.ultimatecalculator.calculator.Key
import com.alforjadigital.ultimatecalculator.converter.Conversion
import com.alforjadigital.ultimatecalculator.engine.Localizer
import com.alforjadigital.ultimatecalculator.engine.MeasureUnit
import com.alforjadigital.ultimatecalculator.engine.Quantity

private val WIDEST = 560.dp

/** Finds the row of quantities in the tests. */
const val QUANTITIES_TAG = "quantities"

/** Converts a number between units; the check key takes it to the calculation. */
@Composable
fun ConverterScreen(
    state: Conversion,
    localizer: Localizer,
    onChange: ((Conversion) -> Conversion) -> Unit,
    onKey: (Key) -> Unit,
    onCopy: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    BoxWithConstraints(
        modifier.fillMaxSize().safeDrawingPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        val gap = 8.dp
        val height = maxHeight
        if (maxWidth > maxHeight) {
            Row(
                Modifier.fillMaxSize().padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Column(Modifier.weight(1f).fillMaxHeight()) {
                    Header(state, onChange, onBack)
                    Fields(state, localizer, onChange, onCopy, Modifier.weight(1f))
                }
                Box(Modifier.weight(1f).fillMaxHeight(), Alignment.BottomCenter) {
                    KeyGrid(
                        converterRows(localizer.decimal),
                        minOf((height - gap * 5) / 4, 88.dp),
                        gap,
                        onKey,
                        Modifier.padding(bottom = gap)
                    )
                }
            }
        } else {
            val key = minOf((minOf(maxWidth, WIDEST) - 24.dp - gap * 3) / 4, height * 0.1f)
            Column(Modifier.widthIn(max = WIDEST).fillMaxSize().padding(horizontal = 12.dp)) {
                Header(state, onChange, onBack)
                Fields(state, localizer, onChange, onCopy, Modifier.weight(1f))
                KeyGrid(
                    converterRows(localizer.decimal),
                    key,
                    gap,
                    onKey,
                    Modifier.padding(vertical = gap)
                )
            }
        }
    }
}

@Composable
private fun Header(
    state: Conversion,
    onChange: ((Conversion) -> Conversion) -> Unit,
    onBack: () -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack) {
            Icon(
                Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(R.string.back)
            )
        }
        Text(
            stringResource(R.string.converter),
            style = MaterialTheme.typography.titleLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 8.dp)
        )
    }
    // Opens with the chosen one in view, and part of the one before it to show there are more.
    val chosen = rememberLazyListState((state.quantity.ordinal - 1).coerceAtLeast(0))
    LazyRow(
        Modifier.fillMaxWidth().testTag(QUANTITIES_TAG),
        state = chosen,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(Quantity.entries) { quantity ->
            FilterChip(
                selected = quantity == state.quantity,
                onClick = { onChange { it.quantity(quantity) } },
                label = { Text(stringResource(quantity.label())) }
            )
        }
    }
}

@Composable
private fun Fields(
    state: Conversion,
    localizer: Localizer,
    onChange: ((Conversion) -> Conversion) -> Unit,
    onCopy: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Field(
            R.string.convert_from,
            state.from,
            state.input,
            localizer,
            onCopy,
            result = false
        ) { unit ->
            onChange { it.from(unit) }
        }
        Field(
            R.string.convert_to,
            state.to,
            state.shown,
            localizer,
            onCopy,
            result = true
        ) { unit ->
            onChange { it.to(unit) }
        }
    }
}

/** One side of the conversion: its unit, to be changed, and its number, held down to copy it. */
@Composable
private fun Field(
    title: Int,
    unit: MeasureUnit,
    number: String,
    localizer: Localizer,
    onCopy: (String) -> Unit,
    result: Boolean,
    onUnit: (MeasureUnit) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val content = if (result) scheme.onPrimaryContainer else scheme.onSurface
    val shown = localizer.number(number)
    val spoken = stringResource(R.string.converted_is, shown, stringResource(unit.label()))
    Surface(
        color = if (result) scheme.primaryContainer else scheme.surfaceContainer,
        contentColor = content,
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(title), style = MaterialTheme.typography.labelLarge)
                Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
                    UnitPicker(unit, onUnit)
                }
            }
            BasicText(
                shown,
                style = MaterialTheme.typography.headlineLarge.copy(
                    color = content,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.End,
                    fontFeatureSettings = "tnum"
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                autoSize = TextAutoSize.StepBased(minFontSize = 12.sp, maxFontSize = 36.sp),
                modifier = Modifier
                    .fillMaxWidth()
                    .combinedClickable(
                        onLongClickLabel = stringResource(R.string.copy_result),
                        onLongClick = { onCopy(localizer.number(number, grouped = false)) },
                        onClick = {}
                    )
                    .padding(bottom = 8.dp)
                    .semantics {
                        contentDescription = spoken
                        if (result) liveRegion = LiveRegionMode.Polite
                    }
            )
        }
    }
}

@Composable
private fun UnitPicker(unit: MeasureUnit, onUnit: (MeasureUnit) -> Unit) {
    var open by remember { mutableStateOf(false) }
    TextButton(onClick = { open = true }) {
        Text(
            unit.written(),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false)
        )
        Icon(
            Icons.Default.ArrowDropDown,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurface
        )
    }
    DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
        unit.quantity.units.forEach { option ->
            DropdownMenuItem(
                text = { Text(option.written()) },
                onClick = {
                    open = false
                    onUnit(option)
                }
            )
        }
    }
}

@Composable
private fun MeasureUnit.written(): String = "$symbol · ${stringResource(label())}"
