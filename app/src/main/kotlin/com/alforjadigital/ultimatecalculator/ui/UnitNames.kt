// SPDX-FileCopyrightText: 2026 UltimateCalculator contributors
// SPDX-License-Identifier: GPL-3.0-or-later

package com.alforjadigital.ultimatecalculator.ui

import com.alforjadigital.ultimatecalculator.R
import com.alforjadigital.ultimatecalculator.engine.MeasureUnit
import com.alforjadigital.ultimatecalculator.engine.Quantity

private val QUANTITIES = mapOf(
    Quantity.LENGTH to R.string.quantity_length,
    Quantity.AREA to R.string.quantity_area,
    Quantity.VOLUME to R.string.quantity_volume,
    Quantity.MASS to R.string.quantity_mass,
    Quantity.TEMPERATURE to R.string.quantity_temperature,
    Quantity.SPEED to R.string.quantity_speed,
    Quantity.TIME to R.string.quantity_time,
    Quantity.DATA to R.string.quantity_data,
    Quantity.ENERGY to R.string.quantity_energy,
    Quantity.PRESSURE to R.string.quantity_pressure
)

private val UNITS = mapOf(
    MeasureUnit.MILLIMETER to R.string.unit_millimeter,
    MeasureUnit.CENTIMETER to R.string.unit_centimeter,
    MeasureUnit.METER to R.string.unit_meter,
    MeasureUnit.KILOMETER to R.string.unit_kilometer,
    MeasureUnit.INCH to R.string.unit_inch,
    MeasureUnit.FOOT to R.string.unit_foot,
    MeasureUnit.YARD to R.string.unit_yard,
    MeasureUnit.MILE to R.string.unit_mile,
    MeasureUnit.NAUTICAL_MILE to R.string.unit_nautical_mile,
    MeasureUnit.SQUARE_CENTIMETER to R.string.unit_square_centimeter,
    MeasureUnit.SQUARE_METER to R.string.unit_square_meter,
    MeasureUnit.HECTARE to R.string.unit_hectare,
    MeasureUnit.SQUARE_KILOMETER to R.string.unit_square_kilometer,
    MeasureUnit.SQUARE_INCH to R.string.unit_square_inch,
    MeasureUnit.SQUARE_FOOT to R.string.unit_square_foot,
    MeasureUnit.ACRE to R.string.unit_acre,
    MeasureUnit.SQUARE_MILE to R.string.unit_square_mile,
    MeasureUnit.MILLILITER to R.string.unit_milliliter,
    MeasureUnit.CENTILITER to R.string.unit_centiliter,
    MeasureUnit.LITER to R.string.unit_liter,
    MeasureUnit.CUBIC_METER to R.string.unit_cubic_meter,
    MeasureUnit.TEASPOON_US to R.string.unit_teaspoon_us,
    MeasureUnit.TABLESPOON_US to R.string.unit_tablespoon_us,
    MeasureUnit.FLUID_OUNCE_US to R.string.unit_fluid_ounce_us,
    MeasureUnit.CUP_US to R.string.unit_cup_us,
    MeasureUnit.PINT_US to R.string.unit_pint_us,
    MeasureUnit.GALLON_US to R.string.unit_gallon_us,
    MeasureUnit.GALLON_UK to R.string.unit_gallon_uk,
    MeasureUnit.MILLIGRAM to R.string.unit_milligram,
    MeasureUnit.GRAM to R.string.unit_gram,
    MeasureUnit.KILOGRAM to R.string.unit_kilogram,
    MeasureUnit.TONNE to R.string.unit_tonne,
    MeasureUnit.OUNCE to R.string.unit_ounce,
    MeasureUnit.POUND to R.string.unit_pound,
    MeasureUnit.STONE to R.string.unit_stone,
    MeasureUnit.CELSIUS to R.string.unit_celsius,
    MeasureUnit.FAHRENHEIT to R.string.unit_fahrenheit,
    MeasureUnit.KELVIN to R.string.unit_kelvin,
    MeasureUnit.KILOMETER_PER_HOUR to R.string.unit_kilometer_per_hour,
    MeasureUnit.METER_PER_SECOND to R.string.unit_meter_per_second,
    MeasureUnit.MILE_PER_HOUR to R.string.unit_mile_per_hour,
    MeasureUnit.KNOT to R.string.unit_knot,
    MeasureUnit.MILLISECOND to R.string.unit_millisecond,
    MeasureUnit.SECOND to R.string.unit_second,
    MeasureUnit.MINUTE to R.string.unit_minute,
    MeasureUnit.HOUR to R.string.unit_hour,
    MeasureUnit.DAY to R.string.unit_day,
    MeasureUnit.WEEK to R.string.unit_week,
    MeasureUnit.YEAR to R.string.unit_year,
    MeasureUnit.BIT to R.string.unit_bit,
    MeasureUnit.BYTE to R.string.unit_byte,
    MeasureUnit.KILOBYTE to R.string.unit_kilobyte,
    MeasureUnit.MEGABYTE to R.string.unit_megabyte,
    MeasureUnit.GIGABYTE to R.string.unit_gigabyte,
    MeasureUnit.TERABYTE to R.string.unit_terabyte,
    MeasureUnit.KIBIBYTE to R.string.unit_kibibyte,
    MeasureUnit.MEBIBYTE to R.string.unit_mebibyte,
    MeasureUnit.GIBIBYTE to R.string.unit_gibibyte,
    MeasureUnit.TEBIBYTE to R.string.unit_tebibyte,
    MeasureUnit.JOULE to R.string.unit_joule,
    MeasureUnit.KILOJOULE to R.string.unit_kilojoule,
    MeasureUnit.CALORIE to R.string.unit_calorie,
    MeasureUnit.KILOCALORIE to R.string.unit_kilocalorie,
    MeasureUnit.WATT_HOUR to R.string.unit_watt_hour,
    MeasureUnit.KILOWATT_HOUR to R.string.unit_kilowatt_hour,
    MeasureUnit.PASCAL to R.string.unit_pascal,
    MeasureUnit.HECTOPASCAL to R.string.unit_hectopascal,
    MeasureUnit.KILOPASCAL to R.string.unit_kilopascal,
    MeasureUnit.BAR to R.string.unit_bar,
    MeasureUnit.ATMOSPHERE to R.string.unit_atmosphere,
    MeasureUnit.PSI to R.string.unit_psi,
    MeasureUnit.MILLIMETER_OF_MERCURY to R.string.unit_millimeter_of_mercury
)

/** The name of the quantity, as a text of the app. */
fun Quantity.label(): Int = QUANTITIES.getValue(this)

/** The name of the unit, as a text of the app. */
fun MeasureUnit.label(): Int = UNITS.getValue(this)
