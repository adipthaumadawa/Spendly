package com.spendly.app.ui.screens.security

import android.app.Activity
import android.app.ActivityManager
import android.app.KeyguardManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.spendly.app.R
import com.spendly.app.data.security.*
import com.spendly.app.ui.components.*
import com.spendly.app.ui.screens.entry.EntryHeading
import com.spendly.app.ui.screens.onboarding.PreferenceSwitch
import com.spendly.app.ui.screens.profile.ProfileAction

internal val LocalAppSecurity = staticCompositionLocalOf<AppSecurityViewModel?> { null }

@Composable
@Suppress("DEPRECATION")
internal fun SecurityGate(screen: SecurityUi, model: AppSecurityViewModel) {
    val context = LocalContext.current
    val biometrics = remember(context) { AndroidBiometrics(context) }
    val result = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        model.deviceCredentialResult(it.resultCode == Activity.RESULT_OK)
    }
    var launched by rememberSaveable { mutableStateOf(false) }
    val credentialTitle = stringResource(R.string.sec_delete_title)
    val credentialBody = stringResource(R.string.sec_device_prompt)
    LaunchedEffect(screen.screen) {
        if (screen.screen == SecurityScreen.DeviceDelete && !launched) {
            launched = true
            val keyguard = context.getSystemService(KeyguardManager::class.java)
            val intent = keyguard?.takeIf { it.isDeviceSecure }
                ?.createConfirmDeviceCredentialIntent(credentialTitle, credentialBody)
            if (intent == null) model.deviceCredentialResult(false)
            else {
                try { result.launch(intent) }
                catch (_: RuntimeException) { model.deviceCredentialResult(false) }
            }
        } else if (screen.screen != SecurityScreen.DeviceDelete) launched = false
    }
    BackHandler(screen.screen !in setOf(SecurityScreen.Locked, SecurityScreen.StorageError, SecurityScreen.Loading)) {
        model.cancel()
    }
    SpendlyScaffold(gradientTop = Color(0xFFF5FDFB)) {
        when (screen.screen) {
            SecurityScreen.Locked, SecurityScreen.Verify, SecurityScreen.Create, SecurityScreen.Confirm ->
                PinScreen(screen, model) { model.biometric(biometrics::authenticate) }
            SecurityScreen.BiometricSetup -> SpendlyScreen {
                EntryHeading(stringResource(R.string.sec_bio_title), model::cancel, serif = true)
                Text(stringResource(R.string.sec_bio_help))
                Image(painterResource(R.drawable.security_fingerprint), null,
                    Modifier.align(Alignment.CenterHorizontally).size(126.dp))
                val available = biometrics.availability()
                if (available != BiometricAvailability.Ready) Text(stringResource(availabilityText(available)))
                SecurityFeedback(screen)
                SpendlyPrimaryButton(stringResource(R.string.sec_enable_bio), { model.biometric(biometrics::authenticate) },
                    Modifier.fillMaxWidth(), enabled = available == BiometricAvailability.Ready && !screen.busy)
                TextButton(model::cancel, Modifier.align(Alignment.CenterHorizontally)) {
                    Text(stringResource(R.string.sec_cancel), color = MaterialTheme.colorScheme.onSurface)
                }
            }
            SecurityScreen.DeleteConfirm -> SpendlyScreen {
                EntryHeading(stringResource(R.string.sec_delete_title), model::cancel, serif = true)
                Text(stringResource(R.string.sec_delete_body))
                Button(onClick = {
                    model.confirmDeletion { context.getSystemService(ActivityManager::class.java).clearApplicationUserData() }
                }, colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError), modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                    Text(stringResource(R.string.sec_delete_confirm))
                }
                TextButton(model::cancel) { Text(stringResource(R.string.sec_cancel), color = MaterialTheme.colorScheme.onSurface) }
            }
            SecurityScreen.StorageError -> SpendlyScreen {
                Text(stringResource(R.string.sec_storage_title), style = MaterialTheme.typography.headlineMedium)
                Text(stringResource(R.string.sec_storage_error))
                Text(stringResource(R.string.sec_recovery_body))
            }
            else -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { SpendlyLoading() }
        }
    }
}

@Composable
private fun PinScreen(screen: SecurityUi, model: AppSecurityViewModel, biometric: () -> Unit) {
    // The digits and confirmation are never serialized into Activity or Compose saved state.
    val digits = remember(screen.screen, screen.notice) { CharArray(PIN_LENGTH) }
    var length by remember(screen.screen, screen.notice) { mutableIntStateOf(0) }
    var recovery by remember { mutableStateOf(false) }
    DisposableEffect(digits) { onDispose { digits.fill(' ') } }
    val enabled = !screen.busy && screen.waitSeconds == 0
    val title = stringResource(when (screen.screen) {
        SecurityScreen.Create -> R.string.sec_create_pin
        SecurityScreen.Confirm -> R.string.sec_confirm_pin
        SecurityScreen.Verify -> R.string.sec_verify_pin
        else -> R.string.sec_unlock
    })
    val instruction = stringResource(when (screen.screen) {
        SecurityScreen.Create -> R.string.sec_create_help
        SecurityScreen.Confirm -> R.string.sec_confirm_help
        else -> R.string.sec_enter_help
    })
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val height = maxHeight
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).heightIn(min = height)
            .padding(horizontal = 24.dp, vertical = 24.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                if (screen.screen == SecurityScreen.Locked) {
                    Text(title, style = MaterialTheme.typography.headlineMedium)
                } else EntryHeading(title, model::cancel, serif = true)
                Text(instruction)
                val count = stringResource(R.string.sec_pin_count, length, PIN_LENGTH)
                Row(Modifier.align(Alignment.CenterHorizontally).semantics { contentDescription = count },
                    horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    repeat(PIN_LENGTH) { index ->
                        Box(Modifier.size(14.dp).border(1.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                            .background(if (index < length) MaterialTheme.colorScheme.onSurface else Color.Transparent, CircleShape))
                    }
                }
                SecurityFeedback(screen)
                if (screen.waitSeconds > 0) {
                    Text(pluralStringResource(R.plurals.sec_wait, screen.waitSeconds, screen.waitSeconds), color = MaterialTheme.colorScheme.error)
                }
                if (screen.screen == SecurityScreen.Locked) {
                    if (screen.biometrics) TextButton(biometric, Modifier.align(Alignment.CenterHorizontally),
                        enabled = !screen.busy) {
                        Text(stringResource(R.string.sec_use_bio), color = MaterialTheme.colorScheme.onSurface)
                    }
                    TextButton({ recovery = true }, Modifier.align(Alignment.CenterHorizontally)) {
                        Text(stringResource(R.string.sec_forgot), color = MaterialTheme.colorScheme.onSurface)
                    }
                } else TextButton(model::cancel, Modifier.align(Alignment.CenterHorizontally), enabled = !screen.busy) {
                    Text(stringResource(R.string.sec_cancel), color = MaterialTheme.colorScheme.onSurface)
                }
            }
            Column(Modifier.padding(top = 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for (row in listOf("123", "456", "789", " 0⌫")) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (key in row) {
                            if (key == ' ') Spacer(Modifier.weight(1f))
                            else Surface(onClick = {
                                if (key == '⌫') {
                                    if (length > 0) digits[--length] = ' '
                                } else if (length < PIN_LENGTH) {
                                    digits[length++] = key
                                    if (length == PIN_LENGTH) {
                                        model.submit(digits.copyOf())
                                        digits.fill(' ')
                                        length = 0
                                    }
                                }
                            }, enabled = enabled, modifier = Modifier.weight(1f).heightIn(min = 52.dp)
                                .semantics { role = Role.Button }, shape = MaterialTheme.shapes.medium) {
                                Box(Modifier.heightIn(min = 52.dp).padding(vertical = 6.dp), contentAlignment = Alignment.Center) {
                                    if (key == '⌫') Icon(painterResource(R.drawable.ic_delete), stringResource(R.string.sec_delete_digit),
                                        Modifier.size(24.dp))
                                    else Text(key.toString(), style = MaterialTheme.typography.headlineSmall)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    if (recovery) AlertDialog(onDismissRequest = { recovery = false },
        title = { Text(stringResource(R.string.sec_forgot)) },
        text = { Text(stringResource(R.string.sec_recovery_body)) },
        confirmButton = { TextButton({ recovery = false }) { Text(stringResource(R.string.sec_done)) } })
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SecurityPreferences(model: AppSecurityViewModel) {
    val state by model.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val available = AndroidBiometrics(context).availability()
    PreferenceSwitch(stringResource(R.string.sec_app_lock), state.pinEnabled) { enabled ->
        if (enabled) model.create() else model.verifyFor(SecurityAction.Disable)
    }
    if (state.pinEnabled) {
        PreferenceSwitch(stringResource(R.string.sec_use_bio), state.biometrics) { enabled ->
            model.verifyFor(if (enabled) SecurityAction.EnableBiometrics else SecurityAction.DisableBiometrics)
        }
        if (available != BiometricAvailability.Ready) Text(stringResource(availabilityText(available)),
            style = MaterialTheme.typography.bodySmall)
        ProfileAction(stringResource(R.string.sec_change_pin)) { model.verifyFor(SecurityAction.Change) }
        Text(stringResource(R.string.sec_timeout))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (timeout in LockTimeout.entries) {
                FilterChip(selected = state.timeout == timeout, onClick = {
                    if (state.timeout != timeout) model.verifyFor(SecurityAction.Timeout, timeout)
                }, label = { Text(stringResource(when (timeout) {
                    LockTimeout.Immediate -> R.string.sec_immediate
                    LockTimeout.ThirtySeconds -> R.string.sec_thirty
                    LockTimeout.OneMinute -> R.string.sec_minute
                    LockTimeout.FiveMinutes -> R.string.sec_five
                })) }, modifier = Modifier.heightIn(min = 48.dp))
            }
        }
        ProfileAction(stringResource(R.string.sec_lock_now), model::lock)
    }
    Text(stringResource(R.string.sec_lock_help), style = MaterialTheme.typography.bodySmall)
    SecurityFeedback(state)
}

@Composable
private fun SecurityFeedback(state: SecurityUi) {
    val id = when (state.notice) {
        SecurityNotice.Wrong -> R.string.sec_wrong
        SecurityNotice.Mismatch -> R.string.sec_mismatch
        SecurityNotice.Storage -> R.string.sec_storage_error
        SecurityNotice.BiometricFailed -> R.string.sec_bio_failed
        SecurityNotice.BiometricChanged -> R.string.sec_bio_changed
        SecurityNotice.DeviceCredential -> R.string.sec_device_missing
        SecurityNotice.DeleteFailed -> R.string.sec_delete_failed
        SecurityNotice.PinSaved -> R.string.sec_pin_saved
        null -> null
    }
    if (id != null) Text(stringResource(id), Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        color = if (state.notice == SecurityNotice.PinSaved) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.error)
    if (state.busy) SpendlyLoading()
}

private fun availabilityText(value: BiometricAvailability) = if (value == BiometricAvailability.NoEnrollment)
    R.string.sec_no_enrollment else R.string.sec_no_bio
