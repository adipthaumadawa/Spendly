package com.spendly.app.ui.theme

import androidx.compose.ui.graphics.Color

internal val IceTop = Color(0xFFF7FFFC)
internal val IceBottom = Color(0xFFC0E6F8)
private val Ink = Color(0xFF18353D)
private val SecondaryInk = Color(0xFF18353D)
private val Yellow = Color(0xFFFFC700)
private val Cyan = Color(0xFF5DE0E6)

internal val SpendlyColors = androidx.compose.material3.lightColorScheme(
    primary = Yellow,
    onPrimary = Ink,
    primaryContainer = Color(0xFFFFE999),
    onPrimaryContainer = Ink,
    secondary = Cyan,
    onSecondary = Ink,
    secondaryContainer = Color(0xFFCCF4F8),
    onSecondaryContainer = Ink,
    background = IceTop,
    onBackground = Ink,
    surface = Color.White,
    onSurface = Ink,
    onSurfaceVariant = SecondaryInk,
    surfaceVariant = IceBottom,
    surfaceContainerHigh = IceTop,
    outline = SecondaryInk,
    outlineVariant = Color(0xFFBFD6DE),
    error = Color(0xFFB3261E)
)

internal val SpendlyDarkColors = androidx.compose.material3.darkColorScheme(
    primary = Yellow,
    onPrimary = Ink,
    primaryContainer = Color(0xFF543F00),
    onPrimaryContainer = Color(0xFFFFE999),
    secondary = Cyan,
    onSecondary = Ink,
    secondaryContainer = Color(0xFF1D444B),
    onSecondaryContainer = Color(0xFFCEF7FA),
    background = Color(0xFF07171D),
    onBackground = Color(0xFFEAF7F9),
    surface = Color(0xFF122930),
    onSurface = Color(0xFFEAF7F9),
    onSurfaceVariant = Color(0xFFCAE0E4),
    surfaceVariant = Color(0xFF263F47),
    surfaceContainerHigh = Color(0xFF1A333B),
    outline = Color(0xFFA6C8CE),
    outlineVariant = Color(0xFF708D94),
    error = Color(0xFFFFB4AB)
)
