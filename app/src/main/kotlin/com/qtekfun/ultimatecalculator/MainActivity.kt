// SPDX-FileCopyrightText: 2026 UltimateCalculator contributors
// SPDX-License-Identifier: GPL-3.0-or-later

package com.qtekfun.ultimatecalculator

import android.content.ClipData
import android.content.ClipboardManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.HapticFeedbackConstants
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.qtekfun.ultimatecalculator.calculator.CalculatorViewModel
import com.qtekfun.ultimatecalculator.data.ThemeMode
import com.qtekfun.ultimatecalculator.designsystem.CalculatorTheme
import com.qtekfun.ultimatecalculator.engine.Localizer
import com.qtekfun.ultimatecalculator.ui.CalculatorActions
import com.qtekfun.ultimatecalculator.ui.CalculatorScreen
import com.qtekfun.ultimatecalculator.ui.SettingsScreen
import com.qtekfun.ultimatecalculator.ui.localizer
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private val viewModel: CalculatorViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val settings = viewModel.settings.collectAsStateWithLifecycle().value
                ?: return@setContent
            val state by viewModel.state.collectAsStateWithLifecycle()
            val history by viewModel.history.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            val dark = when (settings.theme) {
                ThemeMode.SYSTEM -> systemDark
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            // The system bar icons follow the theme of the app, not the one of the phone.
            LaunchedEffect(dark) {
                val style = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            }
            val configuration = LocalConfiguration.current
            val localizer = remember(configuration) { localizer(configuration.locales[0]) }
            val view = LocalView.current
            var showSettings by rememberSaveable { mutableStateOf(false) }
            CalculatorTheme(dark, settings.pureBlack, settings.systemColors) {
                Surface(color = MaterialTheme.colorScheme.background) {
                    if (showSettings) {
                        SettingsScreen(
                            settings = settings,
                            onChange = viewModel::updateSettings,
                            onBack = { showSettings = false }
                        )
                    } else {
                        CalculatorScreen(
                            state = state,
                            settings = settings,
                            history = history,
                            localizer = localizer,
                            actions = CalculatorActions(
                                press = { key ->
                                    if (settings.haptics) {
                                        view.performHapticFeedback(
                                            HapticFeedbackConstants.VIRTUAL_KEY
                                        )
                                    }
                                    viewModel.press(key)
                                },
                                moveCursor = viewModel::moveCursor,
                                recall = viewModel::recall,
                                delete = viewModel::delete,
                                clearHistory = viewModel::clearHistory,
                                copy = ::copy,
                                paste = { paste(localizer) },
                                openSettings = { showSettings = true }
                            )
                        )
                    }
                }
            }
        }
    }

    private fun copy(text: String) {
        val clipboard = getSystemService(ClipboardManager::class.java)
        clipboard.setPrimaryClip(ClipData.newPlainText(getString(R.string.app_name), text))
        // From Android 13 on the system says so itself.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) toast(R.string.copied)
    }

    private fun paste(localizer: Localizer) {
        val clipboard = getSystemService(ClipboardManager::class.java)
        val text = clipboard.primaryClip?.getItemAt(0)?.coerceToText(this)?.toString()
        val tokens = text?.let(localizer::parse)
        if (tokens == null) toast(R.string.nothing_to_paste) else viewModel.paste(tokens)
    }

    private fun toast(message: Int) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }
}
