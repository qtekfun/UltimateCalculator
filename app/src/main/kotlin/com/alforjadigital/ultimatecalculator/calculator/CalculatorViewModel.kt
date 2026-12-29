// SPDX-FileCopyrightText: 2026 UltimateCalculator contributors
// SPDX-License-Identifier: GPL-3.0-or-later

package com.alforjadigital.ultimatecalculator.calculator

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alforjadigital.ultimatecalculator.data.HistoryEntry
import com.alforjadigital.ultimatecalculator.data.HistoryStore
import com.alforjadigital.ultimatecalculator.data.Settings
import com.alforjadigital.ultimatecalculator.data.SettingsStore
import com.alforjadigital.ultimatecalculator.di.Evaluation
import com.alforjadigital.ultimatecalculator.engine.AngleUnit
import com.alforjadigital.ultimatecalculator.engine.CalcError
import com.alforjadigital.ultimatecalculator.engine.Evaluator
import com.alforjadigital.ultimatecalculator.engine.Expression
import com.alforjadigital.ultimatecalculator.engine.Operator
import com.alforjadigital.ultimatecalculator.engine.Outcome
import com.alforjadigital.ultimatecalculator.engine.ResultFormat
import com.alforjadigital.ultimatecalculator.engine.Token
import com.alforjadigital.ultimatecalculator.engine.Tokenizer
import com.alforjadigital.ultimatecalculator.engine.Value
import com.alforjadigital.ultimatecalculator.engine.withAnswer
import com.alforjadigital.ultimatecalculator.engine.written
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class CalculatorState(
    val expression: Expression = Expression(),
    /** The result of what is typed so far, as the engine writes it. */
    val preview: String? = null,
    val error: CalcError? = null,
    /** The calculation whose result is now the expression, after "=". */
    val previous: List<Token>? = null,
    /** Whether "2nd" is on. */
    val second: Boolean = false,
    /** The number kept with the memory keys, or null. */
    val memory: Value? = null
)

@HiltViewModel
class CalculatorViewModel @Inject constructor(
    private val saved: SavedStateHandle,
    private val settingsStore: SettingsStore,
    private val historyStore: HistoryStore,
    @param:Evaluation private val dispatcher: CoroutineDispatcher
) : ViewModel() {
    private val mutable = MutableStateFlow(CalculatorState(restored()))
    val state: StateFlow<CalculatorState> = mutable.asStateFlow()

    /** Null until read from disk, so that the first frame has the right theme. */
    val settings: StateFlow<Settings?> =
        settingsStore.settings.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val history: StateFlow<List<HistoryEntry>> =
        historyStore.entries.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private var ans: Value = Value.ZERO
    private var evaluation: Job? = null

    init {
        viewModelScope.launch {
            ans = settingsStore.answer()
            val kept = settingsStore.memory()
            mutable.update { it.copy(memory = it.memory ?: kept) }
            preview()
        }
        // A change of angle unit, here or in Settings, changes the result shown.
        viewModelScope.launch {
            var unit: AngleUnit? = null
            settingsStore.settings.collect {
                if (unit != null && unit != it.angle) preview(it.angle)
                unit = it.angle
            }
        }
    }

    fun press(key: Key) {
        when (key) {
            Key.Equals -> workOut()

            Key.Second -> mutable.update { it.copy(second = !it.second) }

            Key.Angle -> updateSettings {
                val other = if (it.angle == AngleUnit.DEGREES) {
                    AngleUnit.RADIANS
                } else {
                    AngleUnit.DEGREES
                }
                it.copy(angle = other)
            }

            Key.Scientific -> updateSettings { it.copy(scientificOpen = !it.scientificOpen) }

            is Key.Memory -> memory(key.action)

            else -> edit { it.press(key) }
        }
    }

    fun moveCursor(position: Int) {
        mutable.update { it.copy(expression = it.expression.moveTo(position)) }
    }

    fun paste(tokens: List<Token>) {
        edit { it.paste(tokens) }
    }

    /** The number to start converting: the result shown, or the only number typed. */
    fun currentResult(): String? {
        val now = mutable.value
        val tokens = now.expression.tokens
        if (now.preview != null || tokens.hasSomethingToWorkOut()) return now.preview
        val outcome = Evaluator.evaluate(tokens, AngleUnit.DEGREES, ans)
        return (outcome as? Outcome.Success)?.let { ResultFormat.format(it.value) }
    }

    /** A converted number: instead of the calculation it came from, or typed at the cursor. */
    fun take(value: Value, replace: Boolean) {
        val number = listOf(ResultFormat.token(value))
        edit { if (replace) Expression(number, fresh = true) else it.paste(number) }
    }

    /** Brings a past calculation back to be edited. */
    fun recall(entry: HistoryEntry) {
        val tokens = Tokenizer.tokenize(entry.expression) ?: return
        edit { Expression(tokens) }
    }

    fun delete(entry: HistoryEntry) {
        viewModelScope.launch { historyStore.delete(entry.id) }
    }

    fun clearHistory() {
        viewModelScope.launch { historyStore.clear() }
    }

    fun updateSettings(change: (Settings) -> Settings) {
        viewModelScope.launch { settingsStore.update(change) }
    }

    private fun edit(change: (Expression) -> Expression) {
        val before = mutable.value.expression
        val after = change(before)
        if (after == before) return
        evaluation?.cancel()
        mutable.update {
            // The old preview stays until the new one is ready, to avoid flicker.
            val preview = it.preview.takeIf { after.tokens.isNotEmpty() }
            it.copy(expression = after, preview = preview, error = null, previous = null)
        }
        saved[EXPRESSION] = after.tokens.withAnswer(ans).written()
        preview()
    }

    private fun preview(angle: AngleUnit? = null) {
        evaluation?.cancel()
        val expression = mutable.value.expression
        if (mutable.value.previous != null) return
        if (!expression.tokens.hasSomethingToWorkOut()) {
            mutable.update { it.copy(preview = null) }
            return
        }
        evaluation = viewModelScope.launch {
            val outcome = evaluate(expression.tokens, angle ?: currentAngle())
            val preview = (outcome as? Outcome.Success)?.let { ResultFormat.format(it.value) }
            mutable.update { it.copy(preview = preview) }
        }
    }

    private fun memory(action: Key.MemoryAction) {
        val kept = mutable.value.memory
        when (action) {
            Key.MemoryAction.CLEAR -> keep(null)
            Key.MemoryAction.RECALL -> if (kept != null) edit { it.recall(kept) }
            Key.MemoryAction.STORE -> withResult(::keep)
            Key.MemoryAction.ADD -> withResult { addToMemory(Operator.ADD, it) }
            Key.MemoryAction.SUBTRACT -> withResult { addToMemory(Operator.SUBTRACT, it) }
        }
    }

    /** Works out what is typed, as "=" does, so that the next number starts another calculation. */
    private fun withResult(use: (Value) -> Unit) {
        if (mutable.value.previous != null) use(ans) else workOut(use)
    }

    private fun addToMemory(operator: Operator, value: Value) {
        val sum = listOf(
            ResultFormat.token(mutable.value.memory ?: Value.ZERO),
            Token.Binary(operator),
            ResultFormat.token(value)
        )
        when (val outcome = Evaluator.evaluate(sum, AngleUnit.DEGREES, Value.ZERO)) {
            is Outcome.Success -> keep(outcome.value)
            is Outcome.Failure -> mutable.update { it.copy(error = outcome.error) }
        }
    }

    private fun keep(value: Value?) {
        mutable.update { it.copy(memory = value) }
        viewModelScope.launch { settingsStore.saveMemory(value) }
    }

    private fun workOut(then: (Value) -> Unit = {}) {
        val expression = mutable.value.expression
        if (expression.isEmpty || mutable.value.previous != null) return
        evaluation?.cancel()
        evaluation = viewModelScope.launch {
            when (val outcome = evaluate(expression.tokens, currentAngle())) {
                is Outcome.Failure -> mutable.update {
                    it.copy(error = outcome.error, preview = null)
                }

                is Outcome.Success -> {
                    finish(expression, outcome.value)
                    then(outcome.value)
                }
            }
        }
    }

    private fun finish(expression: Expression, value: Value) {
        val done = expression.tokens.withAnswer(ans)
        val result = ResultFormat.token(value)
        // A number on its own is not a calculation worth remembering.
        val worthKeeping = expression.tokens.hasSomethingToWorkOut()
        ans = value
        mutable.update {
            it.copy(
                expression = Expression(listOf(result), fresh = true),
                preview = null,
                error = null,
                previous = done
            )
        }
        saved[EXPRESSION] = listOf<Token>(result).written()
        viewModelScope.launch {
            settingsStore.saveAnswer(value)
            if (worthKeeping) {
                val written = ResultFormat.format(value)
                historyStore.add(done.written(), written, System.currentTimeMillis())
            }
        }
    }

    private suspend fun currentAngle(): AngleUnit =
        (settings.value ?: settingsStore.settings.first()).angle

    private suspend fun evaluate(tokens: List<Token>, angle: AngleUnit): Outcome {
        val answer = ans
        return withContext(dispatcher) { Evaluator.evaluate(tokens, angle, answer) }
    }

    private fun restored(): Expression =
        saved.get<String>(EXPRESSION)?.let(Tokenizer::tokenize)?.let { Expression(it) }
            ?: Expression()

    private fun List<Token>.hasSomethingToWorkOut(): Boolean =
        dropWhile { it == Token.Binary(Operator.SUBTRACT) }.any {
            it !is Token.Digit && it != Token.Point && it != Token.Exponent && it !is Token.Number
        }

    private companion object {
        const val EXPRESSION = "expression"
    }
}
