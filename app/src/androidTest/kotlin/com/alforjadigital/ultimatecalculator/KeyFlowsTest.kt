// SPDX-FileCopyrightText: 2026 UltimateCalculator contributors
// SPDX-License-Identifier: GPL-3.0-or-later

package com.alforjadigital.ultimatecalculator

import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** The whole app on a device: real storage, injection and resources. */
@RunWith(AndroidJUnit4::class)
class KeyFlowsTest {
    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private fun string(id: Int, vararg args: Any) = rule.activity.getString(id, *args)

    private fun waitFor(description: String) = rule.waitUntil(TIMEOUT) {
        rule.onAllNodes(hasContentDescription(description)).fetchSemanticsNodes().isNotEmpty()
    }

    private fun tap(vararg labels: String) = labels.forEach {
        rule.onNodeWithText(it).performClick()
    }

    private fun say(id: Int) = rule.onNodeWithContentDescription(string(id)).performClick()

    @Test
    fun aSumIsShownRememberedAndSurvivesRecreation() {
        waitFor(string(R.string.say_clear))
        say(R.string.say_clear)
        tap("7", "8")
        say(R.string.say_multiply)
        tap("2")
        waitFor(string(R.string.result_is, "156"))
        say(R.string.say_equals)
        waitFor("156")
        rule.activityRule.scenario.recreate()
        waitFor("156")
        say(R.string.history)
        rule.waitUntil(TIMEOUT) {
            rule.onAllNodes(androidx.compose.ui.test.hasText("78×2"))
                .fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun settingsOpensAndCloses() {
        waitFor(string(R.string.say_clear))
        say(R.string.more)
        tap(string(R.string.settings))
        rule.onNodeWithText(string(R.string.angle_unit)).assertExists()
        say(R.string.back)
        waitFor(string(R.string.say_clear))
    }

    private companion object {
        const val TIMEOUT = 10_000L
    }
}
