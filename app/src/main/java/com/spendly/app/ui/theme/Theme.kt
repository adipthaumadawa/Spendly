package com.spendly.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.spendly.app.data.preferences.Language


@Composable
internal fun SpendlyTheme(language: Language = Language.English, content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = SpendlyColors,
        typography = typographyFor(language),
        shapes = Shapes(
            small = RoundedCornerShape(12.dp),
            medium = RoundedCornerShape(16.dp),
            large = RoundedCornerShape(20.dp)
        ),
        content = content
    )
}
