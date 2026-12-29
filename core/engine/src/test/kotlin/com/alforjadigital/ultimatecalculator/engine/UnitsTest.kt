// SPDX-FileCopyrightText: 2026 UltimateCalculator contributors
// SPDX-License-Identifier: GPL-3.0-or-later

package com.alforjadigital.ultimatecalculator.engine

import java.math.BigDecimal
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class UnitsTest {
    private data class Case(
        val value: String,
        val from: MeasureUnit,
        val to: MeasureUnit,
        val expected: String
    )

    private fun convert(value: String, from: MeasureUnit, to: MeasureUnit): String =
        ResultFormat.format(from.convert(Value.Exact(Rational.of(BigDecimal(value))), to))

    @Test
    fun `known conversions`() {
        val cases = listOf(
            Case("1", MeasureUnit.INCH, MeasureUnit.CENTIMETER, "2.54"),
            Case("26.2", MeasureUnit.MILE, MeasureUnit.KILOMETER, "42.1648128"),
            Case("1", MeasureUnit.NAUTICAL_MILE, MeasureUnit.METER, "1852"),
            Case("1", MeasureUnit.ACRE, MeasureUnit.SQUARE_FOOT, "43560"),
            Case("1", MeasureUnit.SQUARE_MILE, MeasureUnit.ACRE, "640"),
            Case("1", MeasureUnit.HECTARE, MeasureUnit.SQUARE_METER, "10000"),
            Case("1", MeasureUnit.GALLON_US, MeasureUnit.FLUID_OUNCE_US, "128"),
            Case("1", MeasureUnit.GALLON_US, MeasureUnit.PINT_US, "8"),
            Case("1", MeasureUnit.CUP_US, MeasureUnit.TABLESPOON_US, "16"),
            Case("1", MeasureUnit.TABLESPOON_US, MeasureUnit.TEASPOON_US, "3"),
            Case("1", MeasureUnit.GALLON_UK, MeasureUnit.LITER, "4.54609"),
            Case("1", MeasureUnit.POUND, MeasureUnit.OUNCE, "16"),
            Case("1", MeasureUnit.STONE, MeasureUnit.POUND, "14"),
            Case("1", MeasureUnit.KILOGRAM, MeasureUnit.POUND, "2.20462262184878"),
            Case("100", MeasureUnit.CELSIUS, MeasureUnit.FAHRENHEIT, "212"),
            Case("-40", MeasureUnit.FAHRENHEIT, MeasureUnit.CELSIUS, "-40"),
            Case("98.6", MeasureUnit.FAHRENHEIT, MeasureUnit.CELSIUS, "37"),
            Case("0", MeasureUnit.KELVIN, MeasureUnit.FAHRENHEIT, "-459.67"),
            Case(
                "120",
                MeasureUnit.KILOMETER_PER_HOUR,
                MeasureUnit.MILE_PER_HOUR,
                "74.5645430684801"
            ),
            Case("1", MeasureUnit.KNOT, MeasureUnit.KILOMETER_PER_HOUR, "1.852"),
            Case("1", MeasureUnit.YEAR, MeasureUnit.DAY, "365"),
            Case("1", MeasureUnit.GIBIBYTE, MeasureUnit.MEBIBYTE, "1024"),
            Case("1", MeasureUnit.MEGABYTE, MeasureUnit.BIT, "8000000"),
            Case("1", MeasureUnit.KILOWATT_HOUR, MeasureUnit.KILOJOULE, "3600"),
            Case("1", MeasureUnit.ATMOSPHERE, MeasureUnit.HECTOPASCAL, "1013.25"),
            Case("1", MeasureUnit.BAR, MeasureUnit.PSI, "14.5037737730209")
        )
        cases.forEach {
            assertEquals(it.expected, convert(it.value, it.from, it.to), it.toString())
        }
    }

    @Test
    fun `there and back gives exactly the same number`() {
        val value = Value.Exact(Rational.of(BigDecimal("12.345")))
        Quantity.entries.forEach { quantity ->
            for (from in quantity.units) {
                for (to in quantity.units) {
                    assertEquals(value, to.convert(from.convert(value, to), from), "$from $to")
                }
            }
        }
    }

    @Test
    fun `a rounded value converts too`() {
        val root = Value.Approx(BigDecimal("1.4142135623730950488"))
        val feet = MeasureUnit.METER.convert(root, MeasureUnit.FOOT)
        assertEquals("4.63980827550228", ResultFormat.format(feet))
        val warm = MeasureUnit.CELSIUS.convert(root, MeasureUnit.KELVIN)
        assertEquals("274.564213562373", ResultFormat.format(warm))
    }

    @Test
    fun `every quantity has a usual pair of its own units and no repeated symbol`() {
        Quantity.entries.forEach { quantity ->
            val (from, to) = quantity.usual
            assertTrue(from != to && from in quantity.units && to in quantity.units)
        }
        assertEquals(MeasureUnit.entries.size, MeasureUnit.entries.distinctBy { it.symbol }.size)
    }

    @Test
    fun `different quantities do not mix`() {
        assertThrows(IllegalArgumentException::class.java) {
            MeasureUnit.METER.convert(Value.ZERO, MeasureUnit.LITER)
        }
    }
}
