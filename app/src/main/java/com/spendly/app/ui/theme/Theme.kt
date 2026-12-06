package com.spendly.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.spendly.app.data.preferences.Appearance
import com.spendly.app.data.preferences.Language

internal val LocalDarkAppearance = staticCompositionLocalOf { false }
internal val LocalHighContrast = staticCompositionLocalOf { false }
internal val LocalReduceMotion = staticCompositionLocalOf { false }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SpendlyTheme(
    language: Language = Language.English,
    appearance: Set<Appearance> = emptySet(),
    content: @Composable () -> Unit
) {
    val dark = Appearance.Dark in appearance
    val contrast = Appearance.HighContrast in appearance
    val reduce = Appearance.ReduceMotion in appearance
    val base = if (dark) SpendlyDarkColors else SpendlyColors
    val ink = if (dark) Color.White else Color.Black
    val background = if (dark) Color.Black else Color.White
    val colors = if (contrast) base.copy(
        background = background,
        surface = background,
        surfaceContainerHigh = background,
        onBackground = ink,
        onSurface = ink,
        onSurfaceVariant = ink,
        outline = ink,
        outlineVariant = ink,
        primary = if (dark) Color(0xFFFFD744) else Color.Black,
        onPrimary = if (dark) Color.Black else Color.White,
        onSecondary = Color.Black,
        error = if (dark) Color(0xFFFFB4AB) else Color(0xFF950000)
    ) else base
    CompositionLocalProvider(
        LocalDarkAppearance provides dark,
        LocalHighContrast provides contrast,
        LocalReduceMotion provides reduce,
        LocalRippleConfiguration provides if (reduce) null else LocalRippleConfiguration.current
    ) {
        MaterialTheme(
            colorScheme = colors,
            typography = typographyFor(language),
            shapes = Shapes(
                small = RoundedCornerShape(12.dp),
                medium = RoundedCornerShape(16.dp),
                large = RoundedCornerShape(20.dp)
            ),
            content = content
        )
    }
}
