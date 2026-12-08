package com.spendly.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.spendly.app.ui.theme.IceBottom
import com.spendly.app.ui.theme.LocalDarkAppearance
import com.spendly.app.ui.theme.LocalHighContrast
import com.spendly.app.ui.theme.LocalReduceMotion
import androidx.compose.ui.res.stringResource
import com.spendly.app.R
import com.spendly.app.ui.theme.IceTop

@Composable
internal fun SpendlyScaffold(
    bottomBar: @Composable () -> Unit = {},
    gradientTop: Color = IceTop,
    content: @Composable () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val gradient = when {
        LocalHighContrast.current -> listOf(colors.background, colors.background)
        LocalDarkAppearance.current -> listOf(colors.background, colors.surfaceVariant)
        else -> listOf(gradientTop, IceBottom)
    }
    Scaffold(
        modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(gradient)),
        containerColor = Color.Transparent,
        contentColor = colors.onBackground,
        contentWindowInsets = WindowInsets.safeDrawing,
        bottomBar = bottomBar
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding)) {
            content()
        }
    }
}

@Composable
internal fun SpendlyScreen(
    horizontalPadding: Dp = 24.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState())
            .padding(start = horizontalPadding, end = horizontalPadding, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
        content = content
    )
}

@Composable
internal fun SpendlyCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = if (LocalHighContrast.current) BorderStroke(1.dp, MaterialTheme.colorScheme.outline) else null
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content
        )
    }
}

@Composable
internal fun SpendlyPrimaryButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    minHeight: Dp = 60.dp
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = minHeight),
        shape = RoundedCornerShape(16.dp),
        contentPadding = PaddingValues(14.dp)
    ) {
        Text(label, textAlign = TextAlign.Center, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
internal fun SectionHeading(title: String) {
    Text(title, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
}

@Composable
internal fun EmptyState(message: String) {
    SpendlyCard { Text(message) }
}


@Composable
internal fun SpendlyLoading() {
    val label = stringResource(R.string.notice_loading)
    Row(
        Modifier.fillMaxWidth().padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (!LocalReduceMotion.current) CircularProgressIndicator(
            modifier = Modifier.size(24.dp).clearAndSetSemantics {},
            color = MaterialTheme.colorScheme.onSurface,
            strokeWidth = 2.dp
        )
        Text(label, Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
internal fun textFitsWidth(text: String, style: TextStyle, width: Dp): Boolean =
    measuredTextWidth(text, style) <= width

@Composable
internal fun measuredTextWidth(text: String, style: TextStyle): Dp {
    val measurement = rememberTextMeasurer().measure(text, style, softWrap = false)
    return with(LocalDensity.current) { measurement.size.width.toDp() }
}
