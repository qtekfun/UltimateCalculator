// SPDX-FileCopyrightText: 2026 UltimateCalculator contributors
// SPDX-License-Identifier: GPL-3.0-or-later

package com.alforjadigital.ultimatecalculator.designsystem

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

/** The brand palette, seeded from the amber of the launcher icon. */
internal val LightColors: ColorScheme = lightColorScheme(
    primary = Color(0xFF7A5900),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFDF9E),
    onPrimaryContainer = Color(0xFF261A00),
    inversePrimary = Color(0xFFF5BF48),
    secondary = Color(0xFF6B5D3F),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFF4E0BB),
    onSecondaryContainer = Color(0xFF241A04),
    tertiary = Color(0xFF4A6547),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFDFE7C4),
    onTertiaryContainer = Color(0xFF1F2A06),
    background = Color(0xFFFFF8F1),
    onBackground = Color(0xFF201B10),
    surface = Color(0xFFFFF8F1),
    onSurface = Color(0xFF201B10),
    surfaceVariant = Color(0xFFECE1CF),
    onSurfaceVariant = Color(0xFF5B5244),
    surfaceTint = Color(0xFF7A5900),
    inverseSurface = Color(0xFF353024),
    inverseOnSurface = Color(0xFFF9EFDF),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    outline = Color(0xFF7E7565),
    outlineVariant = Color(0xFFD0C5B0),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFFFFF8F1),
    surfaceDim = Color(0xFFE3D9C8),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFAF2E4),
    surfaceContainer = Color(0xFFF6EDDF),
    surfaceContainerHigh = Color(0xFFF3E9DA),
    surfaceContainerHighest = Color(0xFFECE2D0)
)

internal val DarkColors: ColorScheme = darkColorScheme(
    primary = Color(0xFFF5BF48),
    onPrimary = Color(0xFF3F2E00),
    primaryContainer = Color(0xFF5C4300),
    onPrimaryContainer = Color(0xFFFFDF9E),
    inversePrimary = Color(0xFF7A5900),
    secondary = Color(0xFFD7C4A0),
    onSecondary = Color(0xFF3A2F15),
    secondaryContainer = Color(0xFF52452A),
    onSecondaryContainer = Color(0xFFF4E0BB),
    tertiary = Color(0xFFB0CFAA),
    onTertiary = Color(0xFF1D361C),
    tertiaryContainer = Color(0xFF3B4522),
    onTertiaryContainer = Color(0xFFDAE8B0),
    background = Color(0xFF17130B),
    onBackground = Color(0xFFECE1CF),
    surface = Color(0xFF17130B),
    onSurface = Color(0xFFECE1CF),
    surfaceVariant = Color(0xFF4D4639),
    onSurfaceVariant = Color(0xFFCFC5B4),
    surfaceTint = Color(0xFFF5BF48),
    inverseSurface = Color(0xFFECE1CF),
    inverseOnSurface = Color(0xFF353024),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    outline = Color(0xFF989080),
    outlineVariant = Color(0xFF4D4639),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFF3E382D),
    surfaceDim = Color(0xFF17130B),
    surfaceContainerLowest = Color(0xFF110E07),
    surfaceContainerLow = Color(0xFF201B11),
    surfaceContainer = Color(0xFF231F15),
    surfaceContainerHigh = Color(0xFF2B261B),
    surfaceContainerHighest = Color(0xFF383226)
)

/** The same scheme on true black, for OLED screens. */
fun ColorScheme.onPureBlack(): ColorScheme = copy(
    background = Color.Black,
    surface = Color.Black,
    surfaceDim = Color.Black,
    surfaceContainerLowest = Color.Black,
    surfaceContainerLow = Color(0xFF101010),
    surfaceContainer = Color(0xFF151515),
    surfaceContainerHigh = Color(0xFF1C1C1C),
    surfaceContainerHighest = Color(0xFF242424)
)
