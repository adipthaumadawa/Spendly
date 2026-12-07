package com.spendly.app.data.security

import android.content.Context
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import com.spendly.app.R
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey

internal enum class BiometricAvailability { Ready, NoEnrollment, Unavailable }
internal enum class BiometricResult { Authorized, Cancelled, Failed, KeyUnavailable }

internal class AndroidBiometrics(private val context: Context) {
    @Suppress("DEPRECATION")
    fun availability(): BiometricAvailability {
        if (Build.VERSION.SDK_INT < 29) return BiometricAvailability.Unavailable
        val manager = context.getSystemService(BiometricManager::class.java) ?: return BiometricAvailability.Unavailable
        val status = if (Build.VERSION.SDK_INT >= 30) manager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG)
            else manager.canAuthenticate()
        return when (status) {
            BiometricManager.BIOMETRIC_SUCCESS -> BiometricAvailability.Ready
            BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> BiometricAvailability.NoEnrollment
            else -> BiometricAvailability.Unavailable
        }
    }

    @Suppress("DEPRECATION")
    fun authenticate(
        enrollment: Boolean, cancellation: CancellationSignal, complete: (BiometricResult) -> Unit
    ) {
        if (Build.VERSION.SDK_INT < 29 || availability() != BiometricAvailability.Ready) {
            complete(BiometricResult.Failed)
            return
        }
        val cipher = try {
            val store = appKeyStore()
            val key = if (enrollment) {
                store.deleteEntry(KEY_ALIAS)
                KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore").run {
                    val spec = KeyGenParameterSpec.Builder(KEY_ALIAS, KeyProperties.PURPOSE_ENCRYPT)
                        .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                        .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                        .setUserAuthenticationRequired(true)
                        .setInvalidatedByBiometricEnrollment(true)
                    if (Build.VERSION.SDK_INT >= 30) spec.setUserAuthenticationParameters(0, KeyProperties.AUTH_BIOMETRIC_STRONG)
                    else spec.setUserAuthenticationValidityDurationSeconds(-1)
                    init(spec.build())
                    generateKey()
                }
            } else store.getKey(KEY_ALIAS, null) as? SecretKey ?: error("Biometric key unavailable")
            Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.ENCRYPT_MODE, key) }
        } catch (_: Exception) {
            complete(BiometricResult.KeyUnavailable)
            return
        }

        val main = context.mainExecutor
        try {
            val prompt = BiometricPrompt.Builder(context)
                .setTitle(context.getString(if (enrollment) R.string.sec_bio_title else R.string.sec_bio_prompt))
                .setNegativeButton(context.getString(R.string.sec_use_pin), main) { _, _ -> complete(BiometricResult.Cancelled) }
            if (Build.VERSION.SDK_INT >= 30) prompt.setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
            prompt.build().authenticate(BiometricPrompt.CryptoObject(cipher), cancellation, main,
                object : BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                        val authorized = runCatching {
                            check(result.cryptoObject?.cipher === cipher)
                            // Keystore only permits this operation after authenticating this prompt.
                            cipher.doFinal(ByteArray(32).also(SecureRandom()::nextBytes))
                        }.isSuccess
                        complete(if (authorized) BiometricResult.Authorized else BiometricResult.KeyUnavailable)
                    }

                    override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                        complete(when (errorCode) {
                            BiometricPrompt.BIOMETRIC_ERROR_CANCELED, BiometricPrompt.BIOMETRIC_ERROR_USER_CANCELED -> BiometricResult.Cancelled
                            else -> BiometricResult.Failed
                        })
                    }
                })
        } catch (_: RuntimeException) {
            complete(BiometricResult.Failed)
        }
    }

    fun forget() { runCatching { appKeyStore().deleteEntry(KEY_ALIAS) } }

    private companion object { const val KEY_ALIAS = "spendly-security.biometric.v1" }
}
