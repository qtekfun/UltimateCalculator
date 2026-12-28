// SPDX-FileCopyrightText: 2026 UltimateCalculator contributors
// SPDX-License-Identifier: GPL-3.0-or-later

package com.alforjadigital.ultimatecalculator.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import com.alforjadigital.ultimatecalculator.calculator.CalculatorState
import com.alforjadigital.ultimatecalculator.converter.Conversion
import com.alforjadigital.ultimatecalculator.data.HistoryEntry
import com.alforjadigital.ultimatecalculator.data.Settings
import com.alforjadigital.ultimatecalculator.designsystem.CalculatorTheme
import com.alforjadigital.ultimatecalculator.engine.CalcError
import com.alforjadigital.ultimatecalculator.engine.Expression
import com.alforjadigital.ultimatecalculator.engine.Localizer
import com.alforjadigital.ultimatecalculator.engine.MeasureUnit
import com.alforjadigital.ultimatecalculator.engine.Tokenizer
import com.alforjadigital.ultimatecalculator.engine.Value
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** One device and look to render every screen in. */
data class Look(
    val name: String,
    val qualifiers: String,
    val dark: Boolean = false,
    val fontScale: Float = 1f,
    val pureBlack: Boolean = false
) {
    override fun toString() = name
}

private fun typed(text: String) = Expression(Tokenizer.tokenize(text)!!)

/**
 * Renders the screens on the JVM (Robolectric native graphics) into `build/screenshots/<look>/`,
 * so the design can be reviewed without a device. Not compared against goldens.
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = android.app.Application::class, sdk = [35])
class ScreenshotTest(private val look: Look) {
    companion object {
        private const val PHONE = "w411dp-h891dp-420dpi"
        private const val SMALL = "w360dp-h640dp-xhdpi"
        private const val SIDE = "w891dp-h411dp-land-420dpi"
        private const val TABLET = "w1280dp-h800dp-land-mdpi"
        private const val UPRIGHT = "w800dp-h1280dp-port-mdpi"

        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun looks(): List<Look> = listOf(
            Look("phone-en-light", "en-rUS-$PHONE"),
            Look("phone-en-dark", "en-rUS-$PHONE", dark = true),
            Look("phone-es-light", "es-rES-$PHONE"),
            Look("phone-es-dark", "es-rES-$PHONE", dark = true),
            Look("phone-es-black", "es-rES-$PHONE", dark = true, pureBlack = true),
            Look("phone-es-font2", "es-rES-$PHONE", fontScale = 2f),
            Look("small-es-light", "es-rES-$SMALL"),
            Look("small-es-font1.5", "es-rES-$SMALL", dark = true, fontScale = 1.5f),
            Look("landscape-es-light", "es-rES-$SIDE"),
            Look("landscape-en-dark", "en-rUS-$SIDE", dark = true),
            Look("tablet-es-light", "es-rES-$TABLET"),
            Look("tablet-en-dark", "en-rUS-$TABLET", dark = true),
            Look("tablet-upright-es", "es-rES-$UPRIGHT")
        )
    }

    @get:Rule(order = 0)
    val activity = ComposeActivityRule()

    @get:Rule(order = 1)
    val rule = createComposeRule()

    private val spanish get() = look.qualifiers.startsWith("es")
    private val localizer get() = if (spanish) Localizer(',', '.') else Localizer('.', ',')

    private val history: List<HistoryEntry>
        get() {
            val now = System.currentTimeMillis()
            val yesterday = now - 24 * 60 * 60 * 1000
            return listOf(
                HistoryEntry(5, "200+10%", "220", now),
                HistoryEntry(4, "1999×1.21", "2418.79", now),
                HistoryEntry(3, "√(2)×√(2)", "2", now),
                HistoryEntry(2, "1÷3×3", "1", yesterday),
                HistoryEntry(1, "(12.5+7.5)×40", "800", yesterday)
            )
        }

    private fun show(content: @Composable () -> Unit) {
        RuntimeEnvironment.setQualifiers(look.qualifiers)
        RuntimeEnvironment.setFontScale(look.fontScale)
        rule.setContent {
            CalculatorTheme(dark = look.dark, pureBlack = look.pureBlack) {
                Surface(color = MaterialTheme.colorScheme.background) { content() }
            }
        }
    }

    private fun calculator(state: CalculatorState, settings: Settings = Settings()) = show {
        CalculatorScreen(state, settings, history, localizer, CalculatorActions())
    }

    private fun capture(name: String) {
        rule.onRoot().captureRoboImage("build/screenshots/${look.name}/$name.png")
    }

    @Test
    fun basic() {
        calculator(CalculatorState(typed("1250×3+18.5").moveTo(9), preview = "3768.5"))
        capture("basic")
    }

    @Test
    fun scientific() {
        calculator(
            CalculatorState(typed("√(2)×sin(30)+π"), preview = "3.84869943477634"),
            Settings(scientificOpen = true)
        )
        capture("scientific")
    }

    @Test
    fun inverseFunctions() {
        calculator(
            CalculatorState(
                typed("asin(0.5)"),
                preview = "30",
                second = true,
                memory = Value.of(1234)
            ),
            Settings(scientificOpen = true)
        )
        capture("inverse")
    }

    @Test
    fun empty() {
        calculator(CalculatorState())
        capture("empty")
    }

    @Test
    fun result() {
        calculator(
            CalculatorState(
                typed("2418.79").copy(fresh = true),
                previous = Tokenizer.tokenize("1999×1.21")
            )
        )
        capture("result")
    }

    @Test
    fun error() {
        calculator(CalculatorState(typed("5÷0"), error = CalcError.DIVIDE_BY_ZERO))
        capture("error")
    }

    @Test
    fun longCalculation() {
        calculator(
            CalculatorState(
                typed("123456789×987654321+".repeat(6) + "1"),
                preview = "7.31593550735207E17"
            ),
            Settings(scientificOpen = true)
        )
        capture("long")
    }

    @OptIn(ExperimentalRoborazziApi::class)
    @Test
    fun historySheet() {
        calculator(CalculatorState(typed("200+10%"), preview = "220"))
        val label = if (spanish) "Historial" else "History"
        // On a tablet the history is already at the side.
        if (look.name.startsWith("tablet-en") || look.name.startsWith("tablet-es")) return
        rule.onNodeWithContentDescription(label).performClick()
        rule.waitForIdle()
        captureScreenRoboImage("build/screenshots/${look.name}/history.png")
    }

    @OptIn(ExperimentalRoborazziApi::class)
    @Test
    fun menu() {
        calculator(CalculatorState(typed("2+2"), preview = "4"))
        rule.onNodeWithContentDescription(if (spanish) "Más opciones" else "More options")
            .performClick()
        rule.onNodeWithText(if (spanish) "Ajustes" else "Settings").assertExists()
        captureScreenRoboImage("build/screenshots/${look.name}/menu.png")
    }

    private fun converter(state: Conversion, name: String) {
        show {
            ConverterScreen(state, localizer, onChange = {}, onKey = {}, onCopy = {}, onBack = {})
        }
        capture(name)
    }

    @Test
    fun converter() = converter(
        Conversion("3768.5", MeasureUnit.KILOMETER_PER_HOUR, MeasureUnit.MILE_PER_HOUR),
        "converter"
    )

    @Test
    fun converterWithLongNames() = converter(
        Conversion("123456789012345", MeasureUnit.PSI, MeasureUnit.MILLIMETER_OF_MERCURY),
        "converter-long"
    )

    @Test
    fun settings() {
        show { SettingsScreen(Settings(), onChange = {}, onBack = {}) }
        capture("settings")
    }
}
