// SPDX-FileCopyrightText: 2026 UltimateCalculator contributors
// SPDX-License-Identifier: GPL-3.0-or-later

package com.alforjadigital.ultimatecalculator.calculator

import com.alforjadigital.ultimatecalculator.engine.Expression
import com.alforjadigital.ultimatecalculator.engine.Function
import com.alforjadigital.ultimatecalculator.engine.Operator
import com.alforjadigital.ultimatecalculator.engine.Token

/** Every key of the keypads. */
sealed interface Key {
    data class Digit(val digit: Char) : Key

    data class Operation(val operator: Operator) : Key

    /** sin, cos, tan, ln, log and √; "2nd" swaps the first five for their inverses. */
    data class Apply(val function: Function) : Key

    /** e^x and 10^x, the inverses of ln and log. */
    data class PowerOf(val base: Base) : Key

    enum class Base { E, TEN }

    data object Point : Key

    data object Percent : Key

    data object Parenthesis : Key

    data object Clear : Key

    data object Backspace : Key

    data object Equals : Key

    data object Second : Key

    data object Angle : Key

    data object Scientific : Key

    data object Power : Key

    data object Square : Key

    data object Reciprocal : Key

    data object Pi : Key

    data object Euler : Key

    data object Factorial : Key

    data object Ans : Key

    /** The keys of the memory. */
    data class Memory(val action: MemoryAction) : Key

    enum class MemoryAction { CLEAR, RECALL, ADD, SUBTRACT, STORE }

    /** The next three are of the unit converter. */
    data object Negate : Key

    data object Swap : Key

    /** Takes the converted number to the calculation. */
    data object Use : Key
}

/** What a key that types something does to the expression; other keys leave it as it is. */
fun Expression.press(key: Key): Expression = when (key) {
    is Key.Digit -> insert(Token.Digit(key.digit))
    Key.Point -> insert(Token.Point)
    is Key.Operation -> operator(key.operator)
    is Key.Apply -> insert(Token.Apply(key.function))
    is Key.PowerOf -> powerOf(key.base)
    Key.Percent -> postfix(Token.Percent)
    Key.Factorial -> postfix(Token.Factorial)
    Key.Parenthesis -> parenthesis()
    Key.Clear -> clear()
    Key.Backspace -> backspace()
    Key.Power -> operator(Operator.POWER)
    Key.Square -> raise(listOf(Token.Digit('2')))
    Key.Reciprocal -> raise(listOf(Token.Binary(Operator.SUBTRACT), Token.Digit('1')))
    Key.Pi -> insert(Token.Pi)
    Key.Euler -> insert(Token.Euler)
    Key.Ans -> insert(Token.Ans)
    is Key.Memory -> this
    Key.Equals, Key.Second, Key.Angle, Key.Scientific, Key.Negate, Key.Swap, Key.Use -> this
}

private fun Expression.powerOf(base: Key.Base): Expression {
    val number = when (base) {
        Key.Base.E -> listOf(Token.Euler)
        Key.Base.TEN -> listOf(Token.Digit('1'), Token.Digit('0'))
    }
    // "5" followed by 10^x is 5×10^x, not 510^x.
    val after = !fresh && tokens.getOrNull(cursor - 1) is Token.Digit
    val times = if (after) listOf(Token.Binary(Operator.MULTIPLY)) else emptyList()
    return paste(times + number + Token.Binary(Operator.POWER) + Token.Open)
}
