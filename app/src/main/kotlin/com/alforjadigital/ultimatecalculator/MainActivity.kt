// SPDX-FileCopyrightText: 2026 UltimateCalculator contributors
// SPDX-License-Identifier: GPL-3.0-or-later

package com.alforjadigital.ultimatecalculator

import android.content.ClipData
import android.content.ClipboardManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.HapticFeedbackConstants
import android.view.View
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alforjadigital.ultimatecalculator.calculator.CalculatorViewModel
import com.alforjadigital.ultimatecalculator.calculator.Key
import com.alforjadigital.ultimatecalculator.converter.ConverterViewModel
import com.alforjadigital.ultimatecalculator.data.Settings
import com.alforjadigital.ultimatecalculator.data.ThemeMode
import com.alforjadigital.ultimatecalculator.designsystem.CalculatorTheme
import com.alforjadigital.ultimatecalculator.engine.Localizer
import com.alforjadigital.ultimatecalculator.ui.CalculatorActions
import com.alforjadigital.ultimatecalculator.ui.CalculatorScreen
import com.alforjadigital.ultimatecalculator.ui.ConverterScreen
import com.alforjadigital.ultimatecalculator.ui.SettingsScreen
import com.alforjadigital.ultimatecalculator.ui.localizer
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private enum class Page { CALCULATOR, CONVERTER, SETTINGS }

    private val viewModel: CalculatorViewModel by viewModels()
    private val converter: ConverterViewModel by viewModels()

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
            SystemBars(dark)
            val configuration = LocalConfiguration.current
            val localizer = remember(configuration) { localizer(configuration.locales[0]) }
            val view = LocalView.current
            var page by rememberSaveable { mutableStateOf(Page.CALCULATOR) }
            CalculatorTheme(dark, settings.pureBlack, settings.systemColors) {
                Surface(color = MaterialTheme.colorScheme.background) {
                    when (page) {
                        Page.SETTINGS -> SettingsScreen(
                            settings = settings,
                            onChange = viewModel::updateSettings,
                            onBack = { page = Page.CALCULATOR }
                        )

                        Page.CONVERTER -> Converter(settings, localizer) {
                            page = Page.CALCULATOR
                        }

                        Page.CALCULATOR -> CalculatorScreen(
                            state = state,
                            settings = settings,
                            history = history,
                            localizer = localizer,
                            actions = CalculatorActions(
                                press = {
                                    view.tick(settings)
                                    viewModel.press(it)
                                },
                                moveCursor = viewModel::moveCursor,
                                recall = viewModel::recall,
                                delete = viewModel::delete,
                                clearHistory = viewModel::clearHistory,
                                copy = ::copy,
                                paste = { paste(localizer) },
                                openConverter = {
                                    converter.open(viewModel.currentResult(), settings)
                                    page = Page.CONVERTER
                                },
                                openSettings = { page = Page.SETTINGS }
                            )
                        )
                    }
                }
            }
        }
    }

    /** The system bar icons follow the theme of the app, not the one of the phone. */
    @Composable
    private fun SystemBars(dark: Boolean) {
        LaunchedEffect(dark) {
            val style = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark }
            enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
        }
    }

    @Composable
    private fun Converter(settings: Settings, localizer: Localizer, onBack: () -> Unit) {
        val conversion by converter.state.collectAsStateWithLifecycle()
        val view = LocalView.current
        ConverterScreen(
            state = conversion,
            localizer = localizer,
            onChange = converter::change,
            onKey = { key ->
                view.tick(settings)
                if (key == Key.Use) {
                    viewModel.take(conversion.result, replace = conversion.fromResult)
                    onBack()
                } else {
                    converter.change { it.press(key) }
                }
            },
            onCopy = ::copy,
            onBack = onBack
        )
    }

    private fun View.tick(settings: Settings) {
        if (settings.haptics) performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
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
