// SPDX-FileCopyrightText: 2026 UltimateCalculator contributors
// SPDX-License-Identifier: GPL-3.0-or-later

package com.alforjadigital.ultimatecalculator.engine

import java.math.BigDecimal

/** What a unit measures. Only units of the same quantity convert into each other. */
enum class Quantity {
    LENGTH,
    AREA,
    VOLUME,
    MASS,
    TEMPERATURE,
    SPEED,
    TIME,
    DATA,
    ENERGY,
    PRESSURE;

    val units: List<MeasureUnit> get() = MeasureUnit.entries.filter { it.quantity == this }

    /** The pair offered the first time this quantity is chosen. */
    val usual: Pair<MeasureUnit, MeasureUnit>
        get() = when (this) {
            LENGTH -> MeasureUnit.CENTIMETER to MeasureUnit.INCH
            AREA -> MeasureUnit.SQUARE_METER to MeasureUnit.SQUARE_FOOT
            VOLUME -> MeasureUnit.LITER to MeasureUnit.GALLON_US
            MASS -> MeasureUnit.KILOGRAM to MeasureUnit.POUND
            TEMPERATURE -> MeasureUnit.CELSIUS to MeasureUnit.FAHRENHEIT
            SPEED -> MeasureUnit.KILOMETER_PER_HOUR to MeasureUnit.MILE_PER_HOUR
            TIME -> MeasureUnit.HOUR to MeasureUnit.MINUTE
            DATA -> MeasureUnit.GIGABYTE to MeasureUnit.GIBIBYTE
            ENERGY -> MeasureUnit.KILOCALORIE to MeasureUnit.KILOJOULE
            PRESSURE -> MeasureUnit.BAR to MeasureUnit.PSI
        }
}

/**
 * A unit, defined exactly: [factor] and [offset], written as a decimal or as a fraction, take it to
 * the base unit of its quantity (`base = value × factor + offset`).
 */
enum class MeasureUnit(
    val quantity: Quantity,
    val symbol: String,
    factor: String,
    offset: String = "0"
) {
    MILLIMETER(Quantity.LENGTH, "mm", "0.001"),
    CENTIMETER(Quantity.LENGTH, "cm", "0.01"),
    METER(Quantity.LENGTH, "m", "1"),
    KILOMETER(Quantity.LENGTH, "km", "1000"),
    INCH(Quantity.LENGTH, "in", "0.0254"),
    FOOT(Quantity.LENGTH, "ft", "0.3048"),
    YARD(Quantity.LENGTH, "yd", "0.9144"),
    MILE(Quantity.LENGTH, "mi", "1609.344"),
    NAUTICAL_MILE(Quantity.LENGTH, "nmi", "1852"),

    SQUARE_CENTIMETER(Quantity.AREA, "cm²", "0.0001"),
    SQUARE_METER(Quantity.AREA, "m²", "1"),
    HECTARE(Quantity.AREA, "ha", "10000"),
    SQUARE_KILOMETER(Quantity.AREA, "km²", "1000000"),
    SQUARE_INCH(Quantity.AREA, "in²", "0.00064516"),
    SQUARE_FOOT(Quantity.AREA, "ft²", "0.09290304"),
    ACRE(Quantity.AREA, "ac", "4046.8564224"),
    SQUARE_MILE(Quantity.AREA, "mi²", "2589988.110336"),

    MILLILITER(Quantity.VOLUME, "ml", "0.001"),
    CENTILITER(Quantity.VOLUME, "cl", "0.01"),
    LITER(Quantity.VOLUME, "l", "1"),
    CUBIC_METER(Quantity.VOLUME, "m³", "1000"),
    TEASPOON_US(Quantity.VOLUME, "tsp", "0.00492892159375"),
    TABLESPOON_US(Quantity.VOLUME, "tbsp", "0.01478676478125"),
    FLUID_OUNCE_US(Quantity.VOLUME, "fl oz", "0.0295735295625"),
    CUP_US(Quantity.VOLUME, "cup", "0.2365882365"),
    PINT_US(Quantity.VOLUME, "pt", "0.473176473"),
    GALLON_US(Quantity.VOLUME, "gal US", "3.785411784"),
    GALLON_UK(Quantity.VOLUME, "gal UK", "4.54609"),

    MILLIGRAM(Quantity.MASS, "mg", "0.000001"),
    GRAM(Quantity.MASS, "g", "0.001"),
    KILOGRAM(Quantity.MASS, "kg", "1"),
    TONNE(Quantity.MASS, "t", "1000"),
    OUNCE(Quantity.MASS, "oz", "0.028349523125"),
    POUND(Quantity.MASS, "lb", "0.45359237"),
    STONE(Quantity.MASS, "st", "6.35029318"),

    CELSIUS(Quantity.TEMPERATURE, "°C", "1", "273.15"),
    FAHRENHEIT(Quantity.TEMPERATURE, "°F", "5/9", "45967/180"),
    KELVIN(Quantity.TEMPERATURE, "K", "1"),

    KILOMETER_PER_HOUR(Quantity.SPEED, "km/h", "5/18"),
    METER_PER_SECOND(Quantity.SPEED, "m/s", "1"),
    MILE_PER_HOUR(Quantity.SPEED, "mph", "0.44704"),
    KNOT(Quantity.SPEED, "kn", "1852/3600"),

    MILLISECOND(Quantity.TIME, "ms", "0.001"),
    SECOND(Quantity.TIME, "s", "1"),
    MINUTE(Quantity.TIME, "min", "60"),
    HOUR(Quantity.TIME, "h", "3600"),
    DAY(Quantity.TIME, "d", "86400"),
    WEEK(Quantity.TIME, "wk", "604800"),
    YEAR(Quantity.TIME, "yr", "31536000"),

    BIT(Quantity.DATA, "bit", "1/8"),
    BYTE(Quantity.DATA, "B", "1"),
    KILOBYTE(Quantity.DATA, "kB", "1000"),
    MEGABYTE(Quantity.DATA, "MB", "1000000"),
    GIGABYTE(Quantity.DATA, "GB", "1000000000"),
    TERABYTE(Quantity.DATA, "TB", "1000000000000"),
    KIBIBYTE(Quantity.DATA, "KiB", "1024"),
    MEBIBYTE(Quantity.DATA, "MiB", "1048576"),
    GIBIBYTE(Quantity.DATA, "GiB", "1073741824"),
    TEBIBYTE(Quantity.DATA, "TiB", "1099511627776"),

    JOULE(Quantity.ENERGY, "J", "1"),
    KILOJOULE(Quantity.ENERGY, "kJ", "1000"),
    CALORIE(Quantity.ENERGY, "cal", "4.184"),
    KILOCALORIE(Quantity.ENERGY, "kcal", "4184"),
    WATT_HOUR(Quantity.ENERGY, "Wh", "3600"),
    KILOWATT_HOUR(Quantity.ENERGY, "kWh", "3600000"),

    PASCAL(Quantity.PRESSURE, "Pa", "1"),
    HECTOPASCAL(Quantity.PRESSURE, "hPa", "100"),
    KILOPASCAL(Quantity.PRESSURE, "kPa", "1000"),
    BAR(Quantity.PRESSURE, "bar", "100000"),
    ATMOSPHERE(Quantity.PRESSURE, "atm", "101325"),

    /** A pound-force (0.45359237 kg × 9.80665 m/s²) on a square inch. */
    PSI(Quantity.PRESSURE, "psi", "4.4482216152605/0.00064516"),
    MILLIMETER_OF_MERCURY(Quantity.PRESSURE, "mmHg", "133.322387415");

    private val factor = exact(factor)
    private val offset = exact(offset)

    /** [value], given in this unit, in the unit [to]. An exact value stays exact. */
    fun convert(value: Value, to: MeasureUnit): Value {
        require(quantity == to.quantity) { "$this is not of the same quantity as $to" }
        if (this == to) return value
        val scale = factor / to.factor
        val shift = (offset - to.offset) / to.factor
        return when (value) {
            is Value.Exact -> Value.Exact(value.rational * scale + shift)

            is Value.Approx -> Value.Approx(
                value.decimal.multiply(Value.Exact(scale).toDecimal(), WORKING)
                    .add(Value.Exact(shift).toDecimal(), WORKING)
            )
        }
    }
}

private fun exact(text: String): Rational =
    text.split('/').map { Rational.of(BigDecimal(it)) }.reduce(Rational::div)
