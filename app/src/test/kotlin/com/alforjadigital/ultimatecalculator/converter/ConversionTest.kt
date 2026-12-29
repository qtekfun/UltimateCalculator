// SPDX-FileCopyrightText: 2026 UltimateCalculator contributors
// SPDX-License-Identifier: GPL-3.0-or-later

package com.alforjadigital.ultimatecalculator.converter

import androidx.lifecycle.SavedStateHandle
import com.alforjadigital.ultimatecalculator.calculator.Key
import com.alforjadigital.ultimatecalculator.data.FakeStore
import com.alforjadigital.ultimatecalculator.data.Settings
import com.alforjadigital.ultimatecalculator.data.SettingsStore
import com.alforjadigital.ultimatecalculator.engine.MeasureUnit
import com.alforjadigital.ultimatecalculator.engine.Quantity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ConversionTest {
    @BeforeEach
    fun main() = Dispatchers.setMain(Dispatchers.Unconfined)

    @AfterEach
    fun reset() = Dispatchers.resetMain()

    private fun Conversion.type(text: String) = text.fold(this) { state, char ->
        state.press(
            when (char) {
                '.' -> Key.Point
                '<' -> Key.Backspace
                '~' -> Key.Negate
                'C' -> Key.Clear
                else -> Key.Digit(char)
            }
        )
    }

    @Test
    fun `typing starts over and builds a number`() {
        val start = Conversion()
        assertEquals("30.5", start.type("30.5").input)
        assertEquals("0.5", start.type(".5").input)
        assertEquals("0.5", start.type(".5.").input)
        assertEquals("7", start.type("007").input)
        assertEquals("-12", start.type("12~").input)
        assertEquals("12", start.type("12~~").input)
        assertEquals("0", start.type("12C").input)
        assertEquals("5", start.type("12C5").input)
        assertEquals("123456789012345", start.type("1234567890123456789").input)
    }

    @Test
    fun `deleting never leaves something that is not a number`() {
        assertEquals("1", Conversion().type("12<").input)
        assertEquals("0", Conversion().type("1~<").input)
        assertEquals("0", Conversion(input = "1.5E20").type("<").input)
        assertEquals("3768.", Conversion(input = "3768.5").type("<").input)
        assertEquals("3768", Conversion(input = "3768.5").type("<<").input)
    }

    @Test
    fun `an unfinished number and a result of the calculator convert`() {
        assertEquals("2.54", Conversion().press(Key.Swap).shown)
        assertEquals("12.7", Conversion().press(Key.Swap).type("5.").shown)
        val far = Conversion("1.5E20", MeasureUnit.KILOMETER, MeasureUnit.METER)
        assertEquals("1.5E23", far.shown)
    }

    @Test
    fun `other keys do nothing`() {
        assertEquals(Conversion(), Conversion().press(Key.Percent))
    }

    @Test
    fun `units are swapped rather than repeated`() {
        val start = Conversion()
        assertEquals(MeasureUnit.INCH to MeasureUnit.CENTIMETER, start.from(start.to).pair())
        assertEquals(MeasureUnit.INCH to MeasureUnit.CENTIMETER, start.to(start.from).pair())
        assertEquals(MeasureUnit.METER to MeasureUnit.INCH, start.from(MeasureUnit.METER).pair())
        assertEquals(MeasureUnit.CENTIMETER to MeasureUnit.FOOT, start.to(MeasureUnit.FOOT).pair())
        assertEquals(Quantity.MASS.usual, start.quantity(Quantity.MASS).pair())
        val metres = start.from(MeasureUnit.METER)
        assertEquals(metres, metres.quantity(Quantity.LENGTH))
    }

    private fun Conversion.pair() = from to to

    @Test
    fun `the units and the number survive the app being closed`() = runTest {
        val saved = SavedStateHandle()
        val store = SettingsStore(FakeStore())
        val model = ConverterViewModel(saved, store)
        assertEquals(Conversion(), model.state.value)
        model.open("12.5", Settings())
        assertEquals(true, model.state.value.fromResult)
        model.change { it.quantity(Quantity.TEMPERATURE) }
        model.change { it.press(Key.Digit('3')) }
        assertEquals(model.state.value, ConverterViewModel(saved, store).state.value)

        val settings = store.settings.first()
        assertEquals(Quantity.TEMPERATURE.usual, settings.convertFrom to settings.convertTo)
        model.open(null, settings)
        assertEquals("1", model.state.value.input)
        assertEquals(MeasureUnit.CELSIUS, model.state.value.from)
    }
}
