// SPDX-FileCopyrightText: 2026 UltimateCalculator contributors
// SPDX-License-Identifier: GPL-3.0-or-later

package com.alforjadigital.ultimatecalculator.engine

/** Binary operators, with the sign shown on their key. */
enum class Operator(val symbol: String) {
    ADD("+"),
    SUBTRACT("−"),
    MULTIPLY("×"),
    DIVIDE("÷"),
    POWER("^")
}

/** Functions; each one opens a parenthesis. */
enum class Function(val text: String) {
    SIN("sin("),
    COS("cos("),
    TAN("tan("),
    ASIN("asin("),
    ACOS("acos("),
    ATAN("atan("),
    LN("ln("),
    LOG("log("),
    SQRT("√(")
}

/**
 * One key press worth of an expression. [code] is how it is written down, in history and saved
 * state; [Tokenizer] reads it back.
 */
sealed interface Token {
    val code: String

    data class Digit(val digit: Char) : Token {
        override val code: String get() = digit.toString()
    }

    data object Point : Token {
        override val code = "."
    }

    /** The "times ten to the" of a number in scientific notation. */
    data object Exponent : Token {
        override val code = "E"
    }

    data class Binary(val operator: Operator) : Token {
        override val code: String get() = operator.symbol
    }

    data object Percent : Token {
        override val code = "%"
    }

    data object Factorial : Token {
        override val code = "!"
    }

    data object Open : Token {
        override val code = "("
    }

    data object Close : Token {
        override val code = ")"
    }

    data class Apply(val function: Function) : Token {
        override val code: String get() = function.text
    }

    data object Pi : Token {
        override val code = "π"
    }

    data object Euler : Token {
        override val code = "e"
    }

    data object Ans : Token {
        override val code = "Ans"
    }

    /**
     * A result carried into the next calculation: it reads as its rounded digits, [code], and
     * counts with all of [value].
     */
    data class Number(val value: Value, override val code: String) : Token
}

/** Reads a written expression back into tokens. */
object Tokenizer {
    private val words: List<Token> =
        Function.entries.map { Token.Apply(it) }.sortedByDescending { it.code.length } +
            Token.Ans +
            Operator.entries.map { Token.Binary(it) } +
            listOf(
                Token.Point,
                Token.Exponent,
                Token.Percent,
                Token.Factorial,
                Token.Open,
                Token.Close,
                Token.Pi,
                Token.Euler
            )

    /** Null when [text] holds anything that is not part of an expression. */
    fun tokenize(text: String): List<Token>? {
        val tokens = mutableListOf<Token>()
        var at = 0
        while (at < text.length) {
            val char = text[at]
            val token = when (char) {
                in '0'..'9' -> Token.Digit(char)
                '-' -> Token.Binary(Operator.SUBTRACT)
                else -> words.firstOrNull { text.startsWith(it.code, at) } ?: return null
            }
            tokens += token
            at += if (char == '-') 1 else token.code.length
        }
        return tokens
    }
}
