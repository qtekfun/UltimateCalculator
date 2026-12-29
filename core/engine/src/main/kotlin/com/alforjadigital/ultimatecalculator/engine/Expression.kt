// SPDX-FileCopyrightText: 2026 UltimateCalculator contributors
// SPDX-License-Identifier: GPL-3.0-or-later

package com.alforjadigital.ultimatecalculator.engine

/** An expression being typed. [fresh] is true while it is just the result of the last "=". */
data class Expression(
    val tokens: List<Token> = emptyList(),
    val cursor: Int = tokens.size,
    val fresh: Boolean = false
) {
    val isEmpty: Boolean get() = tokens.isEmpty()

    fun moveTo(position: Int): Expression =
        copy(cursor = position.coerceIn(0, tokens.size), fresh = false)

    fun clear(): Expression = Expression()

    fun backspace(): Expression {
        val open = if (fresh) exploded() else copy(fresh = false)
        if (open.cursor == 0) return open
        val at = open.cursor - 1
        // A carried result is erased digit by digit, like anything typed.
        if (open.tokens[at] is Token.Number) return open.explode(at).backspace()
        return open.copy(tokens = open.tokens.filterIndexed { i, _ -> i != at }, cursor = at)
    }

    /** Types a digit, a constant, a function or an opening parenthesis: the start of a value. */
    fun insert(token: Token): Expression = when (token) {
        is Token.Digit, Token.Point -> number(token)
        else -> starting().put(token)
    }

    fun operator(operator: Operator): Expression {
        val before = tokens.getOrNull(cursor - 1)
        val previous = (before as? Token.Binary)?.operator
        val atStart = before == null || before == Token.Open || before is Token.Apply
        val signAllowed = operator == Operator.SUBTRACT &&
            previous in listOf(Operator.MULTIPLY, Operator.DIVIDE, Operator.POWER)
        return when {
            atStart -> if (operator == Operator.SUBTRACT) put(Token.Binary(operator)) else this

            previous == null || signAllowed -> put(Token.Binary(operator))

            // Takes the place of the operator, or operators, just typed.
            else -> copy(
                tokens = tokens.take(cursor - 1) + tokens.drop(cursor),
                cursor = cursor - 1
            ).operator(operator)
        }
    }

    /** ! or %, only after something that has a value. */
    fun postfix(token: Token): Expression = if (endsValue(cursor)) put(token) else this

    /** Raises what is before the cursor to [exponent]: x², 1/x. */
    fun raise(exponent: List<Token>): Expression = if (endsValue(cursor)) {
        exponent.fold(operator(Operator.POWER)) { e, t ->
            e.put(t)
        }
    } else {
        this
    }

    /** The single "( )" key: closes when there is something to close, opens otherwise. */
    fun parenthesis(): Expression {
        val before = tokens.take(cursor)
        val open = before.count { it == Token.Open || it is Token.Apply } -
            before.count { it == Token.Close }
        return if (!fresh && open > 0 && endsValue(cursor)) {
            put(Token.Close)
        } else {
            insert(Token.Open)
        }
    }

    /** Puts a whole pasted or recalled expression at the cursor. */
    fun paste(pasted: List<Token>): Expression {
        // Next to typed digits a carried result would read as part of their number.
        var base = starting()
        if (base.tokens.any { it is Token.Number }) base = base.exploded()
        val joined = base.tokens.take(base.cursor) + pasted + base.tokens.drop(base.cursor)
        if (joined.size > Evaluator.MAX_TOKENS) return this
        return base.copy(tokens = joined, cursor = base.cursor + pasted.size)
    }

    /** Types a kept number: a factor of its own next to other digits, never part of their number. */
    fun recall(value: Value): Expression {
        val base = starting()
        val times = Token.Binary(Operator.MULTIPLY)
        val before = listOf(times).takeIf { base.endsValue(base.cursor) }.orEmpty()
        val next = base.tokens.getOrNull(base.cursor)
        val after = listOf(times).takeIf { next is Token.Digit || next is Token.Number }.orEmpty()
        val added = before + ResultFormat.token(value) + after
        if (base.tokens.size + added.size > Evaluator.MAX_TOKENS) return this
        return base.copy(
            tokens = base.tokens.take(base.cursor) + added + base.tokens.drop(base.cursor),
            cursor = base.cursor + before.size + 1,
            fresh = false
        )
    }

    private fun endsValue(position: Int): Boolean = tokens.getOrNull(position - 1).endsValue()

    /** A new value typed right after "=" starts over. */
    private fun starting(): Expression = if (fresh && cursor == tokens.size) Expression() else this

    private fun put(token: Token): Expression {
        if (tokens.size >= Evaluator.MAX_TOKENS) return this
        return copy(
            tokens = tokens.take(cursor) + token + tokens.drop(cursor),
            cursor = cursor + 1,
            fresh = false
        )
    }

    private fun number(token: Token): Expression {
        var base = starting()
        // Typing next to a carried result edits its digits.
        if (base.tokens.getOrNull(base.cursor) is Token.Number) base = base.explode(base.cursor)
        if (base.tokens.getOrNull(base.cursor - 1) is Token.Number) {
            base = base.explode(base.cursor - 1)
        }
        if (token != Token.Point) return base.put(token)

        var start = base.cursor
        while (base.tokens.getOrNull(start - 1).isNumberPart()) start--
        var end = base.cursor
        while (base.tokens.getOrNull(end).isNumberPart()) end++
        val number = base.tokens.subList(start, end)
        if (Token.Point in number || Token.Exponent in number) return base
        val needsZero = base.tokens.getOrNull(base.cursor - 1) !is Token.Digit
        return (if (needsZero) base.put(Token.Digit('0')) else base).put(Token.Point)
    }

    private fun Token?.isNumberPart() =
        this is Token.Digit || this == Token.Point || this == Token.Exponent

    /** Turns every carried result into the tokens of its digits. */
    private fun exploded(): Expression =
        tokens.indices.reversed().fold(copy(fresh = false)) { e, i ->
            if (e.tokens[i] is Token.Number) e.explode(i) else e
        }

    private fun explode(index: Int): Expression {
        val digits = Tokenizer.tokenize(tokens[index].code).orEmpty()
        val moved = if (cursor > index) cursor + digits.size - 1 else cursor
        return copy(
            tokens = tokens.take(index) + digits + tokens.drop(index + 1),
            cursor = moved,
            fresh = false
        )
    }
}

private fun Token?.endsValue(): Boolean = when (this) {
    is Token.Digit, Token.Point, Token.Pi, Token.Euler, Token.Ans, is Token.Number,
    Token.Close, Token.Percent, Token.Factorial -> true

    else -> false
}

/** The expression as written, with carried results in parentheses where the sign needs them. */
fun List<Token>.pieces(): List<String> = mapIndexed { i, token ->
    val previous = getOrNull(i - 1)
    val next = getOrNull(i + 1)
    val binds = next == Token.Factorial || next == Token.Percent ||
        (next as? Token.Binary)?.operator == Operator.POWER
    // Without them "π" and a result of −3, a product, would read as a subtraction.
    val ambiguous = binds || previous.endsValue()
    if (token is Token.Number && token.value.signum < 0 && ambiguous) {
        "(${token.code})"
    } else {
        token.code
    }
}

fun List<Token>.written(): String = pieces().joinToString("")

/** The expression with `Ans` written out, so that it reads the same after `Ans` changes. */
fun List<Token>.withAnswer(ans: Value): List<Token> = flatMap {
    if (it == Token.Ans) listOf(Token.Open, ResultFormat.token(ans), Token.Close) else listOf(it)
}
