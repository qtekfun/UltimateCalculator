// SPDX-FileCopyrightText: 2026 UltimateCalculator contributors
// SPDX-License-Identifier: GPL-3.0-or-later

package com.alforjadigital.ultimatecalculator.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alforjadigital.ultimatecalculator.R
import com.alforjadigital.ultimatecalculator.calculator.CalculatorState
import com.alforjadigital.ultimatecalculator.engine.CalcError
import com.alforjadigital.ultimatecalculator.engine.Localizer

private val SIZES = listOf(56, 48, 40, 34, 28, 24)
private const val ONE_LINE_FROM = 34
private const val MAX_LINES = 3

fun CalcError.message(): Int = when (this) {
    CalcError.DIVIDE_BY_ZERO -> R.string.error_divide_by_zero
    CalcError.TOO_LARGE -> R.string.error_too_large
    CalcError.OUT_OF_DOMAIN -> R.string.error_domain
    CalcError.INCOMPLETE -> R.string.error_incomplete
    CalcError.SYNTAX -> R.string.error_syntax
}

private fun TextStyle.sized(size: Int) = copy(fontSize = size.sp, lineHeight = (size * 1.2f).sp)

/**
 * The largest style that keeps the calculation on one line while the type stays big, or else in a
 * few lines; past the smallest, it scrolls.
 */
private fun fitting(
    measurer: TextMeasurer,
    text: String,
    base: TextStyle,
    width: Int,
    height: Int
): TextStyle {
    fun fits(size: Int, lines: Int): Boolean {
        val measured =
            measurer.measure(text, base.sized(size), constraints = Constraints(maxWidth = width))
        return measured.size.height <= height && measured.lineCount <= lines
    }
    val size = SIZES.firstOrNull { it >= ONE_LINE_FROM && fits(it, 1) }
        ?: SIZES.firstOrNull { fits(it, MAX_LINES) }
        ?: SIZES.last()
    return base.sized(size)
}

/** The calculation being typed, with its cursor, and under it the result or the error. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun Display(
    state: CalculatorState,
    localizer: Localizer,
    actions: CalculatorActions,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    Column(
        modifier.padding(horizontal = 12.dp),
        verticalArrangement = Arrangement.Bottom,
        horizontalAlignment = Alignment.End
    ) {
        state.previous?.takeUnless { compact }?.let {
            Text(
                localizer.render(it).text,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.End,
                maxLines = 1,
                overflow = TextOverflow.StartEllipsis
            )
        }
        ExpressionField(state, localizer, actions, Modifier.weight(1f).fillMaxWidth())
        val error = state.error?.let { stringResource(it.message()) }
        val result = state.preview?.let { localizer.number(it) }
        val spoken = result?.let { stringResource(R.string.result_is, it) }
        val copy = state.preview?.let { localizer.number(it, grouped = false) }
        val copyLabel = stringResource(R.string.copy_result)
        Text(
            error ?: result.orEmpty(),
            style = if (error != null || compact) {
                MaterialTheme.typography.titleLarge
            } else {
                MaterialTheme.typography.headlineMedium
            },
            color = if (error != null) {
                MaterialTheme.colorScheme.error
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            textAlign = TextAlign.End,
            maxLines = if (error != null) 2 else 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .combinedClickable(
                    enabled = copy != null,
                    onLongClickLabel = copyLabel,
                    onLongClick = { copy?.let(actions.copy) },
                    onClick = {}
                )
                .padding(vertical = 4.dp)
                .semantics {
                    liveRegion = LiveRegionMode.Polite
                    spoken?.let { contentDescription = it }
                }
        )
    }
}

@Composable
private fun ExpressionField(
    state: CalculatorState,
    localizer: Localizer,
    actions: CalculatorActions,
    modifier: Modifier = Modifier
) {
    val expression = state.expression
    val rendered = remember(expression.tokens, localizer) { localizer.render(expression.tokens) }
    val cursor = rendered.positions[expression.cursor]
    val measurer = rememberTextMeasurer()
    val colors = MaterialTheme.colorScheme
    val base = TextStyle(
        color = colors.onSurface,
        fontWeight = FontWeight.Medium,
        textAlign = TextAlign.End,
        fontFeatureSettings = "tnum"
    )
    val emptyLabel = stringResource(R.string.expression_empty)
    val left = stringResource(R.string.cursor_left)
    val right = stringResource(R.string.cursor_right)
    BoxWithConstraints(modifier, contentAlignment = Alignment.BottomEnd) {
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val style = remember(rendered.text, width, height, base) {
            fitting(measurer, rendered.text, base, width, height)
        }
        var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
        val scroll = rememberScrollState()
        val margin = with(LocalDensity.current) { 2.dp.toPx() }
        LaunchedEffect(layout, cursor) {
            layout?.takeIf { cursor <= it.layoutInput.text.length }?.let {
                val line = it.getCursorRect(cursor)
                if (line.top < scroll.value) scroll.scrollTo(line.top.toInt())
                if (line.bottom > scroll.value + height) {
                    scroll.scrollTo(line.bottom.toInt() - height)
                }
            }
        }
        val latest by rememberUpdatedState(rendered)
        Text(
            rendered.text,
            style = style,
            onTextLayout = { layout = it },
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(scroll)
                .padding(end = 2.dp)
                .pointerInput(Unit) {
                    detectTapGestures(
                        onTap = { offset ->
                            layout?.let {
                                actions.moveCursor(
                                    latest.positionAt(it.getOffsetForPosition(offset))
                                )
                            }
                        },
                        onLongPress = { actions.paste() }
                    )
                }
                .drawWithContent {
                    drawContent()
                    val measured = layout ?: return@drawWithContent
                    if (cursor > measured.layoutInput.text.length) return@drawWithContent
                    val line = measured.getCursorRect(cursor)
                    val x = line.left.coerceIn(0f, size.width)
                    drawLine(
                        colors.primary,
                        Offset(x, line.top + margin),
                        Offset(x, line.bottom - margin),
                        strokeWidth = margin
                    )
                }
                .semantics {
                    contentDescription = rendered.text.ifEmpty { emptyLabel }
                    customActions = listOf(
                        CustomAccessibilityAction(left) {
                            actions.moveCursor(expression.cursor - 1)
                            true
                        },
                        CustomAccessibilityAction(right) {
                            actions.moveCursor(expression.cursor + 1)
                            true
                        }
                    )
                }
        )
    }
}
