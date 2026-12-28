// SPDX-FileCopyrightText: 2026 UltimateCalculator contributors
// SPDX-License-Identifier: GPL-3.0-or-later

package com.alforjadigital.ultimatecalculator.engine

/**
 * An expression as shown on screen: [text], and where each cursor position falls in it.
 * `positions[i]` is the character offset before token `i`; the last one is the end.
 */
data class Rendered(val text: String, val positions: List<Int>) {
    /** The cursor position closest to the character offset [offset]. */
    fun positionAt(offset: Int): Int =
        positions.indices.minBy { kotlin.math.abs(positions[it] - offset) }
}

/** The decimal and grouping separators of the language, and what they change. */
data class Localizer(val decimal: Char, val grouping: Char) {
    fun render(tokens: List<Token>): Rendered {
        val pieces = tokens.pieces()
        val text = StringBuilder()
        val positions = mutableListOf<Int>()
        var wholeDigits = 0
        tokens.forEachIndexed { i, token ->
            positions += text.length
            when (token) {
                is Token.Digit -> {
                    if (wholeDigits == 0) wholeDigits = run(tokens, i)
                    text.append(token.digit)
                    // Negative while inside the decimals or the exponent: never grouped.
                    if (wholeDigits > 0) {
                        wholeDigits--
                        if (wholeDigits > 0 && wholeDigits % 3 == 0) text.append(grouping)
                    }
                }

                Token.Point -> text.append(decimal)

                is Token.Number -> text.append(
                    if (pieces[i].startsWith("(")) {
                        "(${number(token.code)})"
                    } else {
                        number(token.code)
                    }
                )

                else -> text.append(pieces[i])
            }
            if (token !is Token.Digit) wholeDigits = 0
        }
        positions += text.length
        return Rendered(text.toString(), positions)
    }

    /** How many digits of the whole part start at [from]; negative inside decimals. */
    private fun run(tokens: List<Token>, from: Int): Int {
        var before = from - 1
        while (tokens.getOrNull(before) is Token.Digit) before--
        val previous = tokens.getOrNull(before)
        val sign = previous is Token.Binary && tokens.getOrNull(before - 1) == Token.Exponent
        if (previous == Token.Point || previous == Token.Exponent || sign) return -1
        var end = from
        while (tokens.getOrNull(end) is Token.Digit) end++
        return end - from
    }

    /** A formatted result ("-1234.5", "1.5E20") with this language's separators. */
    fun number(canonical: String, grouped: Boolean = true): String {
        val exponentAt = canonical.indexOf('E').let { if (it < 0) canonical.length else it }
        val mantissa = canonical.take(exponentAt)
        val sign = mantissa.takeWhile { it == '-' || it == '−' }
        val digits = mantissa.drop(sign.length)
        val whole = digits.substringBefore('.')
        val fraction = if ('.' in digits) decimal + digits.substringAfter('.') else ""
        val joined = if (grouped) {
            whole.reversed().chunked(3).joinToString(grouping.toString()).reversed()
        } else {
            whole
        }
        val exponent = canonical.drop(exponentAt).replace('-', '−')
        return (if (sign.isEmpty()) "" else "−") + joined + fraction + exponent
    }

    /**
     * Reads pasted text as an expression, or null if it is not one. Spaces and currency signs are
     * dropped; "*", "/" and "x" are taken as the operators; separators are read as this language
     * writes them unless the text makes clear they mean the opposite.
     */
    fun parse(pasted: String): List<Token>? {
        if (pasted.length > Evaluator.MAX_TOKENS * 2) return null
        val cleaned = pasted.trim().trimEnd('=')
            .filterNot { it.isWhitespace() || it.category == CharCategory.CURRENCY_SYMBOL }
            .filterNot { it == '\'' || it == '’' }
            .replace('*', '×').replace('/', '÷').replace('x', '×').replace('–', '−')
        val canonical = NUMBER.replace(cleaned) { canonicalNumber(it.value) }
        return Tokenizer.tokenize(canonical)?.takeIf { it.isNotEmpty() }
    }

    private fun canonicalNumber(number: String): String {
        val dots = number.count { it == '.' }
        val commas = number.count { it == ',' }
        val decimalMark: Char? = when {
            dots > 0 && commas > 0 -> number[number.lastIndexOfAny(charArrayOf('.', ','))]

            dots + commas == 0 -> null

            else -> {
                val mark = if (dots > 0) '.' else ','
                val groups = number.split(mark)
                val thousands = groups.drop(1).all { it.length == 3 } &&
                    groups.first().length in 1..3 && groups.first() != "0"
                mark.takeUnless { thousands && (groups.size > 2 || mark != decimal) }
            }
        }
        return number.mapNotNull {
            when (it) {
                decimalMark -> '.'
                '.', ',' -> null
                else -> it
            }
        }.joinToString("")
    }

    private companion object {
        val NUMBER = Regex("""[0-9.,]+""")
    }
}
