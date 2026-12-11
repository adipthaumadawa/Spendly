package com.spendly.app

import android.app.Application
import android.content.ComponentName
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import androidx.lifecycle.ViewModelStore
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import com.spendly.app.data.preferences.OPEN_ADD
import com.spendly.app.data.preferences.isTrustedReminderEntry
import com.spendly.app.data.preferences.reminderEntryIntent
import com.spendly.app.data.security.*
import com.spendly.app.ui.screens.security.*
import java.io.File
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.*
import org.junit.Test

class AppSecurityTest {
    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val viewModels = ViewModelStore()
    private val instrumentation = InstrumentationRegistry.getInstrumentation()

    private class MemoryStore : SecurityStore {
        var config: SecurityConfig? = null
        override fun read() = config
        override fun write(value: SecurityConfig) { config = value }
        override fun disable() { config = null }
    }

    @After
    fun close() = instrumentation.runOnMainSync { viewModels.clear() }

    @Test
    fun clockChecksRunOnlyWhenSecurityHasAnActiveDeadline() {
        val model = newModel(MemoryStore())
        ui {
            assertFalse(model.needsClockCheck)
            model.create()
            model.submit("2851".toCharArray())
            model.submit("2851".toCharArray())
        }
        await(model, SecurityScreen.App)
        ui {
            assertTrue(model.needsClockCheck)
            model.lock()
            assertFalse(model.needsClockCheck)
        }
    }

    @Test
    fun keystoreProtectsVerifierAndPersistsSecurityPreferences() {
        val namespace = "test-security-${UUID.randomUUID()}"
        val store = AndroidSecurityStore(app, namespace)
        try {
            val verifier = PinVerifier.create("2851".toCharArray(), true)
            val config = SecurityConfig(verifier, LockTimeout.ThirtySeconds, biometrics = true,
                attempts = PinAttempts(3, 12000, 4))
            assertNull(store.read())
            store.write(config)
            val reopened = AndroidSecurityStore(app, namespace).read()!!
            assertEquals(LockTimeout.ThirtySeconds, reopened.timeout)
            assertTrue(reopened.biometrics)
            assertEquals(config.attempts, reopened.attempts)
            assertTrue(reopened.verifier.matches("2851".toCharArray()))
            val ciphertext = File(app.noBackupFilesDir, "$namespace.bin").readBytes()
            assertFalse(ciphertext.toString(Charsets.ISO_8859_1).contains(verifier.hash.toString(Charsets.ISO_8859_1)))
            appKeyStore().deleteEntry("$namespace.verifier.v1")
            assertTrue(runCatching { store.read() }.isFailure)
        } finally { store.disable() }
        assertNull(store.read())
    }

    @Test
    fun notificationUsesPrivateAliasAndExportedLauncherRejectsSpoofedAction() {
        val entry = reminderEntryIntent(app)
        assertTrue(isTrustedReminderEntry(app, entry))
        val info = app.packageManager.getActivityInfo(checkNotNull(entry.component), 0)
        assertFalse(info.exported)
        assertEquals(MainActivity::class.java.name, info.targetActivity)
        assertFalse(isTrustedReminderEntry(app, Intent(app, MainActivity::class.java).setAction(OPEN_ADD)))
        assertFalse(isTrustedReminderEntry(app, Intent(OPEN_ADD).setComponent(ComponentName("other.app", "ReminderEntry"))))
        val manifest = app.packageManager.getPackageInfo(app.packageName, PackageManager.GET_PERMISSIONS)
        assertEquals(0, checkNotNull(manifest.applicationInfo).flags and ApplicationInfo.FLAG_ALLOW_BACKUP)
        assertFalse(manifest.requestedPermissions.orEmpty().contains("android.permission.INTERNET"))
        val activity = instrumentation.startActivitySync(entry.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) as MainActivity
        try {
            assertEquals(entry.component, activity.intent.component)
            assertTrue(activity.window.attributes.flags and android.view.WindowManager.LayoutParams.FLAG_SECURE != 0)
        } finally {
            instrumentation.runOnMainSync { activity.finish() }
            instrumentation.waitForIdleSync()
        }
    }

    @Test
    fun changingDisablingAndDeletingRequireFreshPinAndAnExplicitConfirmation() {
        val store = MemoryStore()
        val model = newModel(store)
        var wipes = 0
        ui {
            model.confirmDeletion { wipes++; true }
            model.create()
            model.submit("2851".toCharArray())
            model.submit("2852".toCharArray())
        }
        assertEquals(SecurityNotice.Mismatch, await(model, SecurityScreen.Create).notice)
        ui {
            model.submit("2851".toCharArray())
            model.submit("2851".toCharArray())
        }
        assertTrue(await(model, SecurityScreen.App).pinEnabled)
        ui {
            model.verifyFor(SecurityAction.Change)
            model.submit("2851".toCharArray())
        }
        await(model, SecurityScreen.Create)
        ui {
            model.submit("5103".toCharArray())
            model.submit("5103".toCharArray())
        }
        await(model, SecurityScreen.App)
        assertFalse(checkNotNull(store.config).verifier.matches("2851".toCharArray()))
        ui {
            model.verifyFor(SecurityAction.Delete)
            model.submit("5103".toCharArray())
        }
        await(model, SecurityScreen.DeleteConfirm)
        assertEquals(0, wipes)
        ui { model.cancel(); model.confirmDeletion { wipes++; true } }
        assertEquals(0, wipes)
        ui {
            model.verifyFor(SecurityAction.Delete)
            model.submit("5103".toCharArray())
        }
        await(model, SecurityScreen.DeleteConfirm)
        ui { model.confirmDeletion { wipes++; false } }
        assertEquals(1, wipes)
        assertEquals(SecurityNotice.DeleteFailed, await(model, SecurityScreen.App).notice)
        ui {
            model.verifyFor(SecurityAction.Disable)
            model.submit("5103".toCharArray())
        }
        assertFalse(await(model, SecurityScreen.App).pinEnabled)
        assertNull(store.config)
    }

    @Test
    fun deletionWithoutPinRequiresDeviceCredentialAndBackgroundCancelsConfirmation() {
        val model = newModel(MemoryStore())
        var erased = false
        ui {
            model.verifyFor(SecurityAction.Delete)
            model.deviceCredentialResult(false)
            model.confirmDeletion { erased = true; true }
        }
        assertEquals(SecurityNotice.DeviceCredential, await(model, SecurityScreen.App).notice)
        assertFalse(erased)
        ui {
            model.verifyFor(SecurityAction.Delete)
            model.deviceCredentialResult(true)
        }
        await(model, SecurityScreen.DeleteConfirm)
        ui {
            model.background()
            model.foreground()
            model.confirmDeletion { erased = true; true }
        }
        await(model, SecurityScreen.App)
        assertFalse(erased)

        ui {
            model.verifyFor(SecurityAction.Delete)
            model.deviceCredentialResult(true)
            model.confirmDeletion { erased = true; true }
            model.cancel()
            model.lock()
        }
        assertTrue(erased)
        await(model, SecurityScreen.Loading)
    }

    @Test
    fun biometricsRequirePinEnrollmentAndKeepPinFallbackAfterFailure() {
        val model = newModel(MemoryStore())
        ui { model.create(); model.submit("2851".toCharArray()); model.submit("2851".toCharArray()) }
        await(model, SecurityScreen.App)
        ui { model.verifyFor(SecurityAction.EnableBiometrics); model.submit("2851".toCharArray()) }
        await(model, SecurityScreen.BiometricSetup)
        ui { model.biometric { enrollment, _, reply -> assertTrue(enrollment); reply(BiometricResult.Authorized) } }
        assertTrue(await(model, SecurityScreen.App).biometrics)
        ui {
            model.lock()
            model.biometric { enrollment, _, reply -> assertFalse(enrollment); reply(BiometricResult.KeyUnavailable) }
        }
        assertEquals(SecurityNotice.BiometricChanged, await(model, SecurityScreen.Locked).notice)
        ui {
            model.biometric { _, _, reply -> reply(BiometricResult.Cancelled) }
            lateinit var prompt: android.os.CancellationSignal
            lateinit var reply: (BiometricResult) -> Unit
            model.biometric { _, signal, callback ->
                prompt = signal
                reply = callback
            }
            model.submit("2851".toCharArray())
            assertTrue(prompt.isCanceled)
            reply(BiometricResult.Authorized)
            assertEquals(SecurityScreen.Locked, model.state.value.screen)
        }
        await(model, SecurityScreen.App)
        if (android.os.Build.VERSION.SDK_INT >= 30) {
            val manager = app.getSystemService(android.hardware.biometrics.BiometricManager::class.java)
            val supported = manager.canAuthenticate(android.hardware.biometrics.BiometricManager.Authenticators.BIOMETRIC_STRONG)
            assertEquals(supported == android.hardware.biometrics.BiometricManager.BIOMETRIC_SUCCESS,
                AndroidBiometrics(app).availability() == BiometricAvailability.Ready)
        }
    }

    @Test
    fun recreatedSecurityGateEnforcesPersistedPinDelay() {
        val now = android.os.SystemClock.elapsedRealtime()
        val boot = android.provider.Settings.Global.getInt(app.contentResolver, android.provider.Settings.Global.BOOT_COUNT, -1)
        val store = MemoryStore().apply {
            config = SecurityConfig(PinVerifier.create("2851".toCharArray(), true),
                attempts = PinAttempts(12, now, boot))
        }
        val model = newModel(store, SecurityScreen.Locked)
        ui {
            assertTrue(model.state.value.waitSeconds > 0)
            model.submit("2851".toCharArray())
            assertFalse(model.state.value.busy)
            assertEquals(SecurityScreen.Locked, model.state.value.screen)
        }
        assertEquals(12, store.config?.attempts?.failures)
    }

    private fun newModel(store: SecurityStore, initial: SecurityScreen = SecurityScreen.App): AppSecurityViewModel {
        lateinit var model: AppSecurityViewModel
        ui {
            model = AppSecurityViewModel(app, store) {}
            viewModels.put(UUID.randomUUID().toString(), model)
            model.foreground()
        }
        await(model, initial)
        return model
    }

    private fun ui(block: () -> Unit) = instrumentation.runOnMainSync(block)
    private fun await(model: AppSecurityViewModel, screen: SecurityScreen): SecurityUi = runBlocking {
        // Device PIN verification uses 600,000 PBKDF2 iterations. Wait for the state transition
        // rather than assuming emulator-speed crypto on a physical handset.
        withTimeout(45_000) { model.state.first { it.screen == screen && !it.busy } }
    }
}
