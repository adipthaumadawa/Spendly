package com.spendly.app.ui.screens.onboarding

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spendly.app.R
import com.spendly.app.ui.theme.LocalHighContrast
import com.spendly.app.ui.components.SpendlyPrimaryButton
import com.spendly.app.ui.components.SpendlyScaffold
import com.spendly.app.ui.theme.setupHeadingStyle

@Composable
internal fun SetupScreen(
    gap: Dp = 18.dp,
    gradient: Color = Color(0xFFF5FDFB),
    content: @Composable ColumnScope.() -> Unit
) {
    SpendlyScaffold(gradientTop = gradient) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            Column(
                Modifier.widthIn(max = 520.dp).fillMaxWidth().fillMaxHeight()
                    .imePadding().verticalScroll(rememberScrollState())
                    .padding(start = 24.dp, top = 16.dp, end = 24.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(gap),
                content = content
            )
        }
    }
}

@Composable
internal fun SetupHeading(text: String) {
    Text(text, Modifier.semantics { heading() }, style = setupHeadingStyle())
}

@Composable
internal fun SetupDescription(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp, lineHeight = 21.sp))
}

@Composable
internal fun SetupBack(onBack: () -> Unit) {
    IconButton(onClick = onBack) {
        Icon(painterResource(R.drawable.ic_back), stringResource(R.string.back))
    }
}

@Composable
internal fun Artwork(
    @DrawableRes asset: Int,
    modifier: Modifier = Modifier,
    description: String? = null
) {
    Image(painterResource(asset), description, modifier)
}

@Composable
internal fun SetupAction(label: String, onClick: () -> Unit, enabled: Boolean = true) {
    SpendlyPrimaryButton(label, onClick, Modifier.fillMaxWidth(), enabled = enabled, minHeight = 52.dp)
}

@Composable
internal fun SetupSkip(label: String, onClick: () -> Unit) {
    TextButton(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Text(label, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
internal fun ChoiceChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    multiple: Boolean = false,
    enabled: Boolean = true
) {
    val interaction = if (multiple) Modifier.toggleable(selected, enabled, Role.Checkbox) { onClick() }
    else Modifier.selectable(selected, enabled, Role.RadioButton, onClick = onClick)
    Surface(
        modifier = modifier,
        color = if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.surface,
        contentColor = if (selected) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onSurface,
        border = if (LocalHighContrast.current) BorderStroke(1.dp, MaterialTheme.colorScheme.outline) else null,
        shape = RoundedCornerShape(50)
    ) {
        Box(
            Modifier.then(interaction).heightIn(min = 48.dp).padding(horizontal = 14.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(label, style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
internal fun PreferenceSwitch(label: String, enabled: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp)
            .toggleable(enabled, role = Role.Switch, onValueChange = onChange),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        Switch(
            checked = enabled,
            onCheckedChange = null,
            colors = SwitchDefaults.colors(
                checkedTrackColor = MaterialTheme.colorScheme.secondary,
                checkedThumbColor = MaterialTheme.colorScheme.onSecondary,
                uncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant
            )
        )
    }
}
