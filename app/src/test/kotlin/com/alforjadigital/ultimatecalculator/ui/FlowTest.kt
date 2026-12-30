// SPDX-FileCopyrightText: 2026 UltimateCalculator contributors
// SPDX-License-Identifier: GPL-3.0-or-later

package com.alforjadigital.ultimatecalculator.ui

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.lifecycle.SavedStateHandle
import com.alforjadigital.ultimatecalculator.calculator.CalculatorViewModel
import com.alforjadigital.ultimatecalculator.converter.Conversion
import com.alforjadigital.ultimatecalculator.data.FakeStore
import com.alforjadigital.ultimatecalculator.data.HistoryStore
import com.alforjadigital.ultimatecalculator.data.Settings
import com.alforjadigital.ultimatecalculator.data.SettingsStore
import com.alforjadigital.ultimatecalculator.designsystem.CalculatorTheme
import com.alforjadigital.ultimatecalculator.engine.Localizer
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The real screen over the real view model: keys, history and Settings. */
@RunWith(RobolectricTestRunner::class)
@Config(
    application = android.app.Application::class,
    sdk = [35],
    qualifiers = "en-rUS-w411dp-h891dp-420dpi"
)
class FlowTest {
    @get:Rule(order = 0)
    val activity = ComposeActivityRule()

    @get:Rule(order = 1)
    val rule = createComposeRule()

    private fun start(): CalculatorViewModel {
        val model = CalculatorViewModel(
            SavedStateHandle(),
            SettingsStore(FakeStore()),
            HistoryStore(FakeStore()),
            Dispatchers.Unconfined
        )
        rule.setContent {
            val state by model.state.collectAsState()
            val settings by model.settings.collectAsState()
            val history by model.history.collectAsState()
            CalculatorTheme(dark = false) {
                CalculatorScreen(
                    state,
                    settings ?: Settings(),
                    history,
                    Localizer('.', ','),
                    CalculatorActions(
                        press = model::press,
                        moveCursor = model::moveCursor,
                        recall = model::recall,
                        clearHistory = model::clearHistory
                    )
                )
            }
        }
        return model
    }

    private fun tap(vararg labels: String) = labels.forEach {
        rule.onNodeWithText(it).performClick()
    }

    private fun hasRole(role: Role) = SemanticsMatcher.expectValue(SemanticsProperties.Role, role)

    private fun say(description: String) =
        rule.onNodeWithContentDescription(description).performClick()

    @Test
    fun aSumShowsItsResultAndGoesToHistory() {
        start()
        tap("7", "8")
        say("Multiply")
        tap("2")
        rule.onNodeWithContentDescription("Result: 156").assertIsDisplayed()
        say("Equals")
        rule.onNodeWithContentDescription("156").assertIsDisplayed()
        say("History")
        // Both the line over the result and the entry of the history show it; only one is tapped.
        rule.onNode(hasText("78×2") and hasClickAction()).performClick()
        rule.onNodeWithContentDescription("78×2").assertIsDisplayed()
    }

    @Test
    fun theScientificKeysOpenAndWork() {
        start()
        say("Show scientific keys")
        say("Sine")
        tap("3", "0")
        rule.onNodeWithContentDescription("Result: 0.5").assertIsDisplayed()
        say("Hide scientific keys")
        rule.onNodeWithContentDescription("Sine").assertDoesNotExist()
    }

    @Test
    fun anErrorIsSaidInWords() {
        start()
        tap("1")
        say("Divide")
        tap("0")
        say("Equals")
        rule.onNodeWithText("Can’t divide by zero").assertIsDisplayed()
        say("Clear")
        rule.onNodeWithContentDescription("Empty calculation").assertExists()
    }

    @Test
    fun theSettingsLinkToThePrivacyPolicy() {
        val opened = mutableListOf<String>()
        val browser = object : UriHandler {
            override fun openUri(uri: String) {
                opened += uri
            }
        }
        rule.setContent {
            CompositionLocalProvider(LocalUriHandler provides browser) {
                CalculatorTheme(dark = false) {
                    SettingsScreen(Settings(), onChange = {}, onBack = {})
                }
            }
        }
        rule.onNodeWithText("Privacy policy").performScrollTo().performClick()
        assertEquals(
            listOf("https://alforjadigital.com/en/apps/calculator/privacy/"),
            opened
        )
    }

    @Test
    fun everyUnitCanBeChosenAndConverted() {
        var state by mutableStateOf(Conversion())
        rule.setContent {
            CalculatorTheme(dark = false) {
                ConverterScreen(
                    state,
                    Localizer('.', ','),
                    onChange = { state = it(state) },
                    onKey = { state = state.press(it) },
                    onCopy = {},
                    onBack = {}
                )
            }
        }
        say("Clear")
        rule.onNode(hasText("1") and hasRole(Role.Button)).performClick()
        rule.onNode(hasText("0") and hasRole(Role.Button)).performClick()
        rule.onNodeWithContentDescription("3.93700787401575, Inches").assertExists()
        say("Swap units")
        rule.onNodeWithContentDescription("25.4, Centimeters").assertExists()
        rule.onNodeWithTag(QUANTITIES_TAG).performScrollToNode(hasText("Temperature"))
        tap("Temperature")
        rule.onNodeWithContentDescription("50, Fahrenheit").assertExists()
        rule.onNodeWithText("°F · Fahrenheit").performClick()
        rule.onNodeWithText("K · Kelvin").performClick()
        rule.onNodeWithContentDescription("283.15, Kelvin").assertExists()
    }
}
