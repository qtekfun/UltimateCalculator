// SPDX-FileCopyrightText: 2026 UltimateCalculator contributors
// SPDX-License-Identifier: GPL-3.0-or-later

package com.alforjadigital.ultimatecalculator.calculator

import androidx.lifecycle.SavedStateHandle
import com.alforjadigital.ultimatecalculator.data.FakeStore
import com.alforjadigital.ultimatecalculator.data.HistoryStore
import com.alforjadigital.ultimatecalculator.data.SettingsStore
import com.alforjadigital.ultimatecalculator.engine.AngleUnit
import com.alforjadigital.ultimatecalculator.engine.CalcError
import com.alforjadigital.ultimatecalculator.engine.Function
import com.alforjadigital.ultimatecalculator.engine.Operator
import com.alforjadigital.ultimatecalculator.engine.Tokenizer
import com.alforjadigital.ultimatecalculator.engine.Value
import com.alforjadigital.ultimatecalculator.engine.written
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CalculatorViewModelTest {
    private val dispatcher = UnconfinedTestDispatcher()
    private val settings = SettingsStore(FakeStore())
    private val history = HistoryStore(FakeStore())
    private val saved = SavedStateHandle()

    @BeforeEach
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterEach
    fun tearDown() = Dispatchers.resetMain()

    private fun model(handle: SavedStateHandle = saved) =
        CalculatorViewModel(handle, settings, history, dispatcher)

    private fun CalculatorViewModel.type(text: String) = text.forEach { char ->
        press(
            when (char) {
                in '0'..'9' -> Key.Digit(char)
                '.' -> Key.Point
                '+' -> Key.Operation(Operator.ADD)
                '−' -> Key.Operation(Operator.SUBTRACT)
                '×' -> Key.Operation(Operator.MULTIPLY)
                '÷' -> Key.Operation(Operator.DIVIDE)
                '=' -> Key.Equals
                '(' -> Key.Parenthesis
                '%' -> Key.Percent
                else -> error(char)
            }
        )
    }

    private val CalculatorViewModel.text get() = state.value.expression.tokens.written()

    @Test
    fun `a conversion starts from the result and takes its place`() = runTest(dispatcher) {
        val model = model()
        assertNull(model.currentResult())
        model.type("12.5")
        assertEquals("12.5", model.currentResult())
        model.type("×2")
        assertEquals("25", model.currentResult())
        model.take(Value.of(77), replace = true)
        assertEquals("77", model.text)
        model.type("+3=")
        assertEquals("80", model.currentResult())
    }

    @Test
    fun `without a result the converted number is typed at the cursor`() = runTest(dispatcher) {
        val model = model()
        model.type("5×")
        assertNull(model.currentResult())
        model.take(Value.of(3), replace = false)
        assertEquals("5×3", model.text)
        assertEquals("15", model.state.value.preview)
    }

    @Test
    fun `the result shows while typing, not for a lone number`() = runTest(dispatcher) {
        val model = model()
        model.type("12")
        assertNull(model.state.value.preview)
        model.type("+")
        assertNull(model.state.value.preview)
        model.type("3")
        assertEquals("15", model.state.value.preview)
        model.press(Key.Clear)
        assertNull(model.state.value.preview)
    }

    @Test
    fun `equals keeps the result and writes history`() = runTest(dispatcher) {
        val model = model()
        model.type("1÷3=")
        assertEquals("0.333333333333333", model.text)
        assertEquals("1÷3", model.state.value.previous?.written())
        assertEquals(listOf("1÷3"), model.history.value.map { it.expression })
        // The exact third goes on, not its rounded digits.
        model.type("×3=")
        assertEquals("1", model.text)
        assertEquals("0.333333333333333×3", model.history.value.first().expression)
        // A second "=", or "=" on a lone number, adds nothing.
        model.type("=")
        model.press(Key.Clear)
        model.type("5=")
        assertEquals(2, model.history.value.size)
    }

    private fun CalculatorViewModel.memory(action: Key.MemoryAction) = press(Key.Memory(action))

    @Test
    fun `the memory adds up results exactly and outlives the app`() = runTest(dispatcher) {
        val model = model()
        model.type("1÷3")
        model.memory(Key.MemoryAction.ADD)
        // As after "=": the next number starts another calculation.
        model.type("2÷3")
        assertEquals("2÷3", model.text)
        model.memory(Key.MemoryAction.ADD)
        assertEquals(Value.of(1), model.state.value.memory)
        model.type("5")
        model.memory(Key.MemoryAction.SUBTRACT)
        assertEquals(Value.of(-4), model.state.value.memory)
        // Again on a result already shown.
        model.memory(Key.MemoryAction.SUBTRACT)
        assertEquals(Value.of(-9), model.state.value.memory)
        assertEquals(Value.of(-9), model(SavedStateHandle()).state.value.memory)
        model.memory(Key.MemoryAction.CLEAR)
        assertNull(model.state.value.memory)
        assertNull(model(SavedStateHandle()).state.value.memory)
    }

    @Test
    fun `the memory is recalled as a number of its own`() = runTest(dispatcher) {
        val model = model()
        model.memory(Key.MemoryAction.RECALL)
        assertEquals("", model.text)
        model.type("12")
        model.memory(Key.MemoryAction.STORE)
        model.press(Key.Clear)
        model.type("5")
        model.memory(Key.MemoryAction.RECALL)
        assertEquals("5×12", model.text)
        model.press(Key.Clear)
        model.type("7")
        model.moveCursor(0)
        model.memory(Key.MemoryAction.RECALL)
        assertEquals("12×7", model.text)
        assertEquals("84", model.state.value.preview)
    }

    @Test
    fun `a calculation without a result leaves the memory as it was`() = runTest(dispatcher) {
        val model = model()
        model.memory(Key.MemoryAction.ADD)
        assertNull(model.state.value.memory)
        model.type("3")
        model.memory(Key.MemoryAction.STORE)
        model.press(Key.Clear)
        model.type("1÷0")
        model.memory(Key.MemoryAction.ADD)
        assertEquals(CalcError.DIVIDE_BY_ZERO, model.state.value.error)
        assertEquals(Value.of(3), model.state.value.memory)
    }

    @Test
    fun `errors show only on equals`() = runTest(dispatcher) {
        val model = model()
        model.type("1÷0")
        assertNull(model.state.value.error)
        assertNull(model.state.value.preview)
        model.type("=")
        assertEquals(CalcError.DIVIDE_BY_ZERO, model.state.value.error)
        assertEquals("1÷0", model.text)
        model.press(Key.Backspace)
        assertNull(model.state.value.error)
        assertTrue(model.history.value.isEmpty())
    }

    @Test
    fun `equals on nothing does nothing`() = runTest(dispatcher) {
        val model = model()
        model.type("=")
        assertNull(model.state.value.error)
        model.press(Key.Backspace)
        assertEquals("", model.text)
    }

    @Test
    fun `Ans is the last answer and history spells it out`() = runTest(dispatcher) {
        val model = model()
        model.type("2+5=")
        model.press(Key.Clear)
        model.press(Key.Ans)
        model.type("×2")
        assertEquals("14", model.state.value.preview)
        model.type("=")
        assertEquals("(7)×2", model.history.value.first().expression)
        // And it is there again in the next run.
        val next = model(SavedStateHandle())
        next.press(Key.Ans)
        assertEquals("14", next.state.value.preview)
    }

    @Test
    fun `the calculation survives the process being closed`() = runTest(dispatcher) {
        model().type("6×7")
        val restored = model()
        assertEquals("6×7", restored.text)
        assertEquals("42", restored.state.value.preview)
    }

    @Test
    fun `the angle key changes the result at once`() = runTest(dispatcher) {
        val model = model()
        model.press(Key.Apply(Function.SIN))
        model.type("30")
        assertEquals("0.5", model.state.value.preview)
        model.press(Key.Angle)
        assertEquals(AngleUnit.RADIANS, model.settings.value?.angle)
        assertEquals("-0.988031624092862", model.state.value.preview)
        model.press(Key.Angle)
        assertEquals("0.5", model.state.value.preview)
    }

    @Test
    fun `second and the scientific keys are remembered apart`() = runTest(dispatcher) {
        val model = model()
        model.press(Key.Second)
        assertTrue(model.state.value.second)
        model.press(Key.Scientific)
        assertEquals(true, model.settings.value?.scientificOpen)
    }

    @Test
    fun `every scientific key types what it says`() = runTest(dispatcher) {
        val model = model()
        fun typed(vararg keys: Key): String {
            model.press(Key.Clear)
            keys.forEach(model::press)
            return model.text
        }
        val five = Key.Digit('5')
        assertEquals("5^2", typed(five, Key.Square))
        assertEquals("5^−1", typed(five, Key.Reciprocal))
        assertEquals("5^", typed(five, Key.Power))
        assertEquals("5!", typed(five, Key.Factorial))
        assertEquals("5%", typed(five, Key.Percent))
        assertEquals("πe", typed(Key.Pi, Key.Euler))
        assertEquals("e^(", typed(Key.PowerOf(Key.Base.E)))
        assertEquals("10^(", typed(Key.PowerOf(Key.Base.TEN)))
        assertEquals("5×10^(", typed(five, Key.PowerOf(Key.Base.TEN)))
        assertEquals("(5)", typed(Key.Parenthesis, five, Key.Parenthesis))
        assertEquals("0.", typed(Key.Point))
    }

    @Test
    fun `history can be recalled, deleted and cleared`() = runTest(dispatcher) {
        val model = model()
        model.type("2+2=")
        model.press(Key.Clear)
        model.type("3+3=")
        model.recall(model.history.value.last())
        assertEquals("2+2", model.text)
        assertEquals("4", model.state.value.preview)
        model.recall(model.history.value.last().copy(expression = "nonsense"))
        assertEquals("2+2", model.text)
        model.delete(model.history.value.last())
        assertEquals(listOf("3+3"), model.history.value.map { it.expression })
        model.clearHistory()
        assertTrue(model.history.value.isEmpty())
    }

    @Test
    fun `pasting and moving the cursor`() = runTest(dispatcher) {
        val model = model()
        model.paste(Tokenizer.tokenize("12+3")!!)
        model.moveCursor(1)
        model.type("0")
        assertEquals("102+3", model.text)
        assertEquals("105", model.state.value.preview)
    }
}
