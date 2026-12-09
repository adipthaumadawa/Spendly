package com.spendly.app.ui.screens.security

import android.app.Application
import android.os.Build
import android.os.CancellationSignal
import android.os.SystemClock
import android.provider.Settings
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.spendly.app.data.security.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal enum class SecurityScreen { Loading, App, Locked, Verify, Create, Confirm, BiometricSetup, DeviceDelete, DeleteConfirm, StorageError }
internal enum class SecurityAction { Change, Disable, EnableBiometrics, DisableBiometrics, Timeout, Delete }
internal enum class SecurityNotice { Wrong, Mismatch, Storage, BiometricFailed, BiometricChanged, DeviceCredential, DeleteFailed, PinSaved }

internal data class SecurityUi(
    val screen: SecurityScreen = SecurityScreen.Loading,
    val pinEnabled: Boolean = false,
    val biometrics: Boolean = false,
    val timeout: LockTimeout = LockTimeout.OneMinute,
    val busy: Boolean = false,
    val waitSeconds: Int = 0,
    val notice: SecurityNotice? = null
)

internal class AppSecurityViewModel(
    application: Application,
    private val store: SecurityStore,
    private val forgetBiometric: () -> Unit = { AndroidBiometrics(application).forget() }
) : AndroidViewModel(application) {
    constructor(application: Application) : this(application, AndroidSecurityStore(application))

    private val _state = MutableStateFlow(SecurityUi())
    val state = _state.asStateFlow()
    private var config: SecurityConfig? = null
    private var pendingPin: CharArray? = null
    private var action: SecurityAction? = null
    private var newTimeout: LockTimeout? = null
    private var prompt: CancellationSignal? = null
    private var foreground = false
    private var lastInteraction = SystemClock.elapsedRealtime()
    private var backgroundAt: Long? = null
    private var authenticated = false
    private var deletionDeadline = 0L
    private val boot = runCatching {
        Settings.Global.getInt(application.contentResolver, Settings.Global.BOOT_COUNT, -1)
    }.getOrDefault(-1)

    init {
        viewModelScope.launch {
            try {
                config = withContext(Dispatchers.IO) { store.read() }?.let {
                    it.copy(attempts = it.attempts.restore(SystemClock.elapsedRealtime(), boot))
                }
                show(if (config == null) SecurityScreen.App else SecurityScreen.Locked)
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                show(SecurityScreen.StorageError)
            }
        }
    }

    fun foreground() {
        foreground = true
        tick()
        backgroundAt = null
        lastInteraction = SystemClock.elapsedRealtime()
    }

    fun background() {
        foreground = false
        backgroundAt = SystemClock.elapsedRealtime()
        cancelBiometric()
        if (_state.value.screen == SecurityScreen.DeleteConfirm) cancel()
        if (config?.timeout == LockTimeout.Immediate) lock()
    }

    fun touch() {
        tick()
        lastInteraction = SystemClock.elapsedRealtime()
    }

    internal val needsClockCheck: Boolean
        get() = (config != null && authenticated) || _state.value.waitSeconds > 0 ||
            _state.value.screen == SecurityScreen.DeleteConfirm

    fun tick() {
        val now = SystemClock.elapsedRealtime()
        val current = config
        if (current != null && authenticated && current.timeout.expired(lastInteraction, backgroundAt, now)) lock()
        if (_state.value.screen == SecurityScreen.DeleteConfirm && now >= deletionDeadline) cancel()
        val seconds = ((config?.attempts?.remaining(now) ?: 0) + 999) / 1000
        if (_state.value.waitSeconds != seconds.toInt()) _state.update { it.copy(waitSeconds = seconds.toInt()) }
    }

    fun lock() {
        if (config == null || _state.value.screen in setOf(SecurityScreen.Loading, SecurityScreen.StorageError)) return
        authenticated = false
        forgetAuthorization()
        show(SecurityScreen.Locked)
    }

    fun create() {
        if (_state.value.screen == SecurityScreen.App && config == null) show(SecurityScreen.Create)
    }

    fun verifyFor(next: SecurityAction, timeout: LockTimeout? = null) {
        if (_state.value.screen != SecurityScreen.App || _state.value.busy) return
        if (config == null) {
            if (next == SecurityAction.Delete) show(SecurityScreen.DeviceDelete)
            return
        }
        action = next
        newTimeout = timeout
        show(SecurityScreen.Verify)
    }

    fun deviceCredentialResult(verified: Boolean) {
        if (_state.value.screen == SecurityScreen.DeviceDelete && config == null) {
            if (verified) readyToDelete()
            else show(SecurityScreen.App, SecurityNotice.DeviceCredential)
        }
    }

    fun cancel() {
        if (_state.value.busy) return
        when (_state.value.screen) {
            SecurityScreen.Verify, SecurityScreen.Create, SecurityScreen.Confirm, SecurityScreen.BiometricSetup,
            SecurityScreen.DeviceDelete, SecurityScreen.DeleteConfirm -> finishSettings()
            else -> Unit
        }
    }

    fun submit(pin: CharArray) {
        val screen = _state.value.screen
        if (_state.value.busy || !validPin(pin) ||
            (screen in setOf(SecurityScreen.Verify, SecurityScreen.Locked) && _state.value.waitSeconds > 0)) {
            pin.fill(' ')
            return
        }
        when (screen) {
            SecurityScreen.Create -> {
                pendingPin?.fill(' ')
                pendingPin = pin
                show(SecurityScreen.Confirm)
            }
            SecurityScreen.Confirm -> {
                val matches = pendingPin?.contentEquals(pin) == true
                clearPin()
                if (matches) saveNewPin(pin)
                else {
                    pin.fill(' ')
                    show(SecurityScreen.Create, SecurityNotice.Mismatch)
                }
            }
            SecurityScreen.Locked, SecurityScreen.Verify -> verify(pin, screen)
            else -> pin.fill(' ')
        }
    }

    private fun saveNewPin(pin: CharArray) {
        val previous = config
        updateStorage(
            onAbort = { pin.fill(' '); clearPin() },
            save = {
                try {
                    val verifier = PinVerifier.create(pin, Build.VERSION.SDK_INT >= 26)
                    SecurityConfig(verifier, previous?.timeout ?: LockTimeout.OneMinute).also(store::write)
                } finally { pin.fill(' ') }
            },
            success = {
                forgetBiometric()
                authenticated = foreground && _state.value.screen != SecurityScreen.Locked
                lastInteraction = SystemClock.elapsedRealtime()
                show(if (authenticated) SecurityScreen.App else SecurityScreen.Locked,
                    if (authenticated) SecurityNotice.PinSaved else null)
            }
        )
    }

    private fun verify(pin: CharArray, screen: SecurityScreen) {
        val current = config ?: run { pin.fill(' '); return }
        cancelBiometric()
        var matches = false
        updateStorage(onAbort = { pin.fill(' ') }, save = {
            try {
                matches = current.verifier.matches(pin)
                val attempts = if (matches) PinAttempts() else current.attempts.failed(SystemClock.elapsedRealtime(), boot)
                current.copy(attempts = attempts).also(store::write)
            } finally { pin.fill(' ') }
        }, success = {
            if (_state.value.screen != screen || !foreground) {
                lock()
            } else if (!matches) show(screen, SecurityNotice.Wrong)
            else if (screen == SecurityScreen.Locked) {
                authenticated = true
                lastInteraction = SystemClock.elapsedRealtime()
                show(SecurityScreen.App)
            } else authorizedAction()
        })
    }

    private fun authorizedAction() {
        val current = config ?: return
        when (action) {
            SecurityAction.Change -> show(SecurityScreen.Create)
            SecurityAction.EnableBiometrics -> show(SecurityScreen.BiometricSetup)
            SecurityAction.DisableBiometrics -> updateStorage(save = {
                current.copy(biometrics = false).also(store::write)
            }, success = {
                forgetBiometric()
                finishSettings()
            })
            SecurityAction.Timeout -> {
                val timeout = newTimeout ?: return cancel()
                updateStorage(save = { current.copy(timeout = timeout).also(store::write) }, success = ::finishSettings)
            }
            SecurityAction.Disable -> updateStorage(save = { store.disable(); null }, success = {
                forgetBiometric()
                authenticated = false
                forgetAuthorization()
                show(SecurityScreen.App)
            })
            SecurityAction.Delete -> readyToDelete()
            null -> cancel()
        }
    }

    fun biometric(authenticate: (Boolean, CancellationSignal, (BiometricResult) -> Unit) -> Unit) {
        val screen = _state.value.screen
        val enrollment = screen == SecurityScreen.BiometricSetup
        val current = config ?: return
        if (prompt != null || _state.value.busy || !foreground ||
            (!enrollment && (screen != SecurityScreen.Locked || !current.biometrics))) return
        val signal = CancellationSignal()
        prompt = signal
        authenticate(enrollment, signal) { result ->
            if (prompt !== signal || !foreground || _state.value.screen != screen) return@authenticate
            prompt = null
            when (result) {
                BiometricResult.Authorized -> if (enrollment) {
                    updateStorage(save = { current.copy(biometrics = true).also(store::write) }, success = ::finishSettings)
                } else {
                    authenticated = true
                    lastInteraction = SystemClock.elapsedRealtime()
                    show(SecurityScreen.App)
                }
                BiometricResult.Cancelled -> Unit
                BiometricResult.Failed -> show(screen, SecurityNotice.BiometricFailed)
                BiometricResult.KeyUnavailable -> show(screen, SecurityNotice.BiometricChanged)
            }
        }
    }

    private fun readyToDelete() {
        deletionDeadline = SystemClock.elapsedRealtime() + 60_000
        show(SecurityScreen.DeleteConfirm)
    }

    fun confirmDeletion(erase: () -> Boolean) {
        tick()
        if (_state.value.screen != SecurityScreen.DeleteConfirm || !foreground) return
        show(SecurityScreen.Loading)
        if (!runCatching(erase).getOrDefault(false)) {
            finishSettings()
            _state.update { it.copy(notice = SecurityNotice.DeleteFailed) }
        }
    }

    private fun finishSettings() {
        forgetAuthorization()
        show(if (config != null && !authenticated) SecurityScreen.Locked else SecurityScreen.App)
    }

    private fun updateStorage(
        onAbort: () -> Unit = {},
        save: () -> SecurityConfig?,
        success: () -> Unit
    ) {
        _state.update { it.copy(busy = true, notice = null) }
        viewModelScope.launch {
            try {
                config = withContext(Dispatchers.IO) { save() }
                _state.update { it.copy(busy = false) }
                success()
            } catch (e: Exception) {
                onAbort()
                if (e is CancellationException) throw e
                // A failed attempt write must never permit an unthrottled retry.
                forgetAuthorization()
                show(SecurityScreen.StorageError)
            }
        }
    }

    private fun show(screen: SecurityScreen, notice: SecurityNotice? = null) {
        val current = config
        _state.update {
            SecurityUi(screen, current != null, current?.biometrics == true,
                current?.timeout ?: LockTimeout.OneMinute, it.busy,
                (((current?.attempts?.remaining(SystemClock.elapsedRealtime()) ?: 0) + 999) / 1000).toInt(), notice)
        }
    }

    private fun clearPin() {
        pendingPin?.fill(' ')
        pendingPin = null
    }

    private fun cancelBiometric() {
        val active = prompt
        prompt = null
        active?.cancel()
    }

    private fun forgetAuthorization() {
        clearPin()
        action = null
        newTimeout = null
        deletionDeadline = 0
        cancelBiometric()
    }

    override fun onCleared() { forgetAuthorization() }
}
