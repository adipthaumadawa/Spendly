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
    error = Color(0xFFB3261E)
)
