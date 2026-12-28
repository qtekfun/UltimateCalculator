// SPDX-FileCopyrightText: 2026 UltimateCalculator contributors
// SPDX-License-Identifier: GPL-3.0-or-later

package com.alforjadigital.ultimatecalculator.ui

import android.content.ComponentName
import androidx.activity.ComponentActivity
import androidx.test.core.app.ApplicationProvider
import org.junit.rules.ExternalResource
import org.robolectric.Shadows.shadowOf

/**
 * Lets `createComposeRule()` start its `ComponentActivity` without the test manifest in the build;
 * order it before the compose rule.
 */
class ComposeActivityRule : ExternalResource() {
    override fun before() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        shadowOf(app.packageManager).addActivityIfNotPresent(
            ComponentName(app.packageName, ComponentActivity::class.java.name)
        )
    }
}
