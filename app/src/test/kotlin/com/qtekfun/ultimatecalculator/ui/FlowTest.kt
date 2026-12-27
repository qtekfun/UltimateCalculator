// SPDX-FileCopyrightText: 2026 UltimateCalculator contributors
// SPDX-License-Identifier: GPL-3.0-or-later

package com.qtekfun.ultimatecalculator.ui

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.SavedStateHandle
import com.qtekfun.ultimatecalculator.calculator.CalculatorViewModel
import com.qtekfun.ultimatecalculator.data.FakeStore
import com.qtekfun.ultimatecalculator.data.HistoryStore
import com.qtekfun.ultimatecalculator.data.Settings
import com.qtekfun.ultimatecalculator.data.SettingsStore
import com.qtekfun.ultimatecalculator.designsystem.CalculatorTheme
import com.qtekfun.ultimatecalculator.engine.Localizer
import kotlinx.coroutines.Dispatchers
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
}
