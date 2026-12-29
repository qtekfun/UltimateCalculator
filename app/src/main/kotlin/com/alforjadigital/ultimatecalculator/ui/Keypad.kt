// SPDX-FileCopyrightText: 2026 UltimateCalculator contributors
// SPDX-License-Identifier: GPL-3.0-or-later

package com.alforjadigital.ultimatecalculator.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.alforjadigital.ultimatecalculator.R
import com.alforjadigital.ultimatecalculator.calculator.Key
import com.alforjadigital.ultimatecalculator.engine.AngleUnit
import com.alforjadigital.ultimatecalculator.engine.Function
import com.alforjadigital.ultimatecalculator.engine.Operator

/** How a key is coloured. */
enum class KeyKind { NUMBER, EDIT, OPERATOR, EQUALS, SCIENTIFIC, TOGGLED }

/** One key as drawn: what it does, what it shows and what a screen reader says. */
data class KeyFace(
    val key: Key,
    val label: String,
    val kind: KeyKind,
    @param:StringRes val spoken: Int? = null,
    /** Drawn instead of the label. */
    @param:DrawableRes val icon: Int? = null
)

private fun digit(digit: Char) = KeyFace(Key.Digit(digit), digit.toString(), KeyKind.NUMBER)

private fun operation(operator: Operator, spoken: Int) =
    KeyFace(Key.Operation(operator), operator.symbol, KeyKind.OPERATOR, spoken)

private val clear = KeyFace(Key.Clear, "C", KeyKind.EDIT, R.string.say_clear)
private val parenthesis =
    KeyFace(Key.Parenthesis, "( )", KeyKind.EDIT, R.string.say_parenthesis)
private val percent = KeyFace(Key.Percent, "%", KeyKind.EDIT, R.string.say_percent)
private val divide = operation(Operator.DIVIDE, R.string.say_divide)
private val multiply = operation(Operator.MULTIPLY, R.string.say_multiply)
private val subtract = operation(Operator.SUBTRACT, R.string.say_subtract)
private val add = operation(Operator.ADD, R.string.say_add)
private val backspace = KeyFace(
    Key.Backspace,
    "",
    KeyKind.NUMBER,
    R.string.say_backspace,
    R.drawable.ic_backspace
)
private val negate = KeyFace(Key.Negate, "±", KeyKind.EDIT, R.string.say_negate)
private val swap =
    KeyFace(Key.Swap, "", KeyKind.OPERATOR, R.string.say_swap, R.drawable.ic_swap)
private val use = KeyFace(Key.Use, "", KeyKind.EQUALS, R.string.say_use, R.drawable.ic_check)
private val equals = KeyFace(Key.Equals, "=", KeyKind.EQUALS, R.string.say_equals)

private fun point(decimal: Char) =
    KeyFace(Key.Point, decimal.toString(), KeyKind.NUMBER, R.string.say_point)

/** The keypad held upright. */
fun basicRows(decimal: Char): List<List<KeyFace>> = listOf(
    listOf(clear, parenthesis, percent, divide),
    listOf(digit('7'), digit('8'), digit('9'), multiply),
    listOf(digit('4'), digit('5'), digit('6'), subtract),
    listOf(digit('1'), digit('2'), digit('3'), add),
    listOf(digit('0'), point(decimal), backspace, equals)
)

/** The keypad on its side: one row less. */
fun wideRows(decimal: Char): List<List<KeyFace>> = listOf(
    listOf(digit('7'), digit('8'), digit('9'), divide, clear),
    listOf(digit('4'), digit('5'), digit('6'), multiply, parenthesis),
    listOf(digit('1'), digit('2'), digit('3'), subtract, percent),
    listOf(digit('0'), point(decimal), backspace, add, equals)
)

/** The keypad of the converter. */
fun converterRows(decimal: Char): List<List<KeyFace>> = listOf(
    listOf(digit('7'), digit('8'), digit('9'), backspace),
    listOf(digit('4'), digit('5'), digit('6'), clear),
    listOf(digit('1'), digit('2'), digit('3'), negate),
    listOf(digit('0'), point(decimal), swap, use)
)

private fun science(key: Key, label: String, spoken: Int) =
    KeyFace(key, label, KeyKind.SCIENTIFIC, spoken)

private fun function(function: Function, label: String, spoken: Int) =
    science(Key.Apply(function), label, spoken)

private fun memory(action: Key.MemoryAction, label: String, spoken: Int) =
    science(Key.Memory(action), label, spoken)

/** MR stands out while there is a number to recall. */
private fun memoryRow(kept: Boolean) = listOf(
    memory(Key.MemoryAction.CLEAR, "MC", R.string.say_memory_clear),
    memory(Key.MemoryAction.RECALL, "MR", R.string.say_memory_recall)
        .copy(kind = if (kept) KeyKind.TOGGLED else KeyKind.SCIENTIFIC),
    memory(Key.MemoryAction.ADD, "M+", R.string.say_memory_add),
    memory(Key.MemoryAction.SUBTRACT, "M−", R.string.say_memory_subtract),
    memory(Key.MemoryAction.STORE, "MS", R.string.say_memory_store)
)

@Composable
fun scientificRows(second: Boolean, angle: AngleUnit, memory: Boolean): List<List<KeyFace>> {
    val degrees = angle == AngleUnit.DEGREES
    val angleKey = science(
        Key.Angle,
        stringResource(if (degrees) R.string.key_deg else R.string.key_rad),
        if (degrees) R.string.say_degrees else R.string.say_radians
    )
    val secondKey = KeyFace(
        Key.Second,
        stringResource(R.string.key_second),
        if (second) KeyKind.TOGGLED else KeyKind.SCIENTIFIC,
        R.string.say_second
    )
    val trigonometry = if (second) {
        listOf(
            function(Function.ASIN, "sin⁻¹", R.string.say_asin),
            function(Function.ACOS, "cos⁻¹", R.string.say_acos),
            function(Function.ATAN, "tan⁻¹", R.string.say_atan)
        )
    } else {
        listOf(
            function(Function.SIN, "sin", R.string.say_sin),
            function(Function.COS, "cos", R.string.say_cos),
            function(Function.TAN, "tan", R.string.say_tan)
        )
    }
    val logarithms = if (second) {
        listOf(
            science(Key.PowerOf(Key.Base.E), "eˣ", R.string.say_exp),
            science(Key.PowerOf(Key.Base.TEN), "10ˣ", R.string.say_ten_power)
        )
    } else {
        listOf(
            function(Function.LN, "ln", R.string.say_ln),
            function(Function.LOG, "log", R.string.say_log)
        )
    }
    return listOf(
        memoryRow(memory),
        listOf(secondKey, angleKey) + trigonometry,
        listOf(science(Key.Power, "xʸ", R.string.say_power)) + logarithms + listOf(
            function(Function.SQRT, "√", R.string.say_sqrt),
            science(Key.Square, "x²", R.string.say_square)
        ),
        listOf(
            science(Key.Pi, "π", R.string.say_pi),
            science(Key.Euler, "e", R.string.say_euler),
            science(Key.Factorial, "n!", R.string.say_factorial),
            science(Key.Reciprocal, "1/x", R.string.say_reciprocal),
            science(Key.Ans, "Ans", R.string.say_ans)
        )
    )
}

/** Keys of [keyHeight] in a grid; their labels grow with the key and, a little, with the font. */
@Composable
fun KeyGrid(
    rows: List<List<KeyFace>>,
    keyHeight: Dp,
    gap: Dp,
    onKey: (Key) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(gap)) {
        rows.forEach { row ->
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(gap)
            ) {
                row.forEach { face ->
                    KeyButton(face, keyHeight, onKey, Modifier.weight(1f))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun KeyButton(
    face: KeyFace,
    height: Dp,
    onKey: (Key) -> Unit,
    modifier: Modifier = Modifier
) {
    val (container, content) = colors(face.kind)
    val spoken = face.spoken?.let { stringResource(it) }
    Button(
        onClick = { onKey(face.key) },
        // Round at rest, squarer while pressed: the Expressive shape morph.
        shapes = ButtonDefaults.shapes(
            shape = CircleShape,
            pressedShape = RoundedCornerShape(height / 5)
        ),
        colors = ButtonDefaults.buttonColors(containerColor = container, contentColor = content),
        contentPadding = PaddingValues(0.dp),
        modifier = modifier
            .height(height)
            .semantics { spoken?.let { contentDescription = it } }
    ) {
        if (face.icon != null) {
            Icon(painterResource(face.icon), contentDescription = null)
        } else {
            val density = LocalDensity.current
            val share = when (face.kind) {
                KeyKind.NUMBER -> 0.38f
                KeyKind.EDIT -> 0.32f
                KeyKind.OPERATOR, KeyKind.EQUALS -> 0.44f
                KeyKind.SCIENTIFIC, KeyKind.TOGGLED -> 0.36f
            }
            // In dp, then partly scaled with the font size, so a key never cuts its label.
            val largest = if (face.kind == KeyKind.SCIENTIFIC) 22.dp else 40.dp
            val size = with(density) {
                ((height * share).coerceAtMost(largest) * fontScale.coerceIn(1f, 1.3f)).toPx()
                    .toSp()
            }
            Text(
                face.label,
                fontSize = size,
                lineHeight = size,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun colors(kind: KeyKind): Pair<Color, Color> {
    val scheme = MaterialTheme.colorScheme
    return when (kind) {
        KeyKind.NUMBER -> scheme.surfaceContainerHigh to scheme.onSurface
        KeyKind.EDIT -> scheme.tertiaryContainer to scheme.onTertiaryContainer
        KeyKind.OPERATOR -> scheme.primaryContainer to scheme.onPrimaryContainer
        KeyKind.EQUALS -> scheme.primary to scheme.onPrimary
        KeyKind.SCIENTIFIC -> scheme.surfaceContainerHighest to scheme.onSurface
        KeyKind.TOGGLED -> scheme.secondary to scheme.onSecondary
    }
}
