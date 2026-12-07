package com.spendly.app.data.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.AtomicFile
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

internal interface SecurityStore {
    fun read(): SecurityConfig?
    fun write(value: SecurityConfig)
    fun disable()
}

internal fun appKeyStore(): KeyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }

internal class AndroidSecurityStore(context: Context, namespace: String = "spendly-security") : SecurityStore {
    private val base = File(context.noBackupFilesDir, "$namespace.bin")
    private val file = AtomicFile(base)
    private fun credentialExists() = base.exists() || File(base.parentFile, base.name + ".bak").exists()
    private val alias = "$namespace.verifier.v1"

    override fun read(): SecurityConfig? {
        if (!credentialExists()) return null
        val sealed = file.readFully()
        require(sealed.size in 30..512 && sealed[0] == 1.toByte())
        val key = appKeyStore().getKey(alias, null) as? SecretKey ?: error("Missing verifier key")
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, sealed, 1, 12))
        val clear = cipher.doFinal(sealed, 13, sealed.size - 13)
        return try {
            DataInputStream(ByteArrayInputStream(clear)).use { input ->
                val salt = ByteArray(16).also(input::readFully)
                val hash = ByteArray(32).also(input::readFully)
                val verifier = PinVerifier(salt, hash, input.readBoolean())
                val timeout = LockTimeout.valueOf(input.readUTF())
                val biometrics = input.readBoolean()
                val attempts = PinAttempts(input.readInt(), input.readLong(), input.readInt())
                require(input.available() == 0 && attempts.failures in 0..12 && attempts.recordedAt >= 0)
                SecurityConfig(verifier, timeout, biometrics, attempts)
            }
        } finally { clear.fill(0) }
    }

    override fun write(value: SecurityConfig) {
        val store = appKeyStore()
        val key = (store.getKey(alias, null) as? SecretKey) ?: run {
            // An existing file must never be silently re-keyed after a storage failure.
            check(!credentialExists())
            KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore").run {
                init(KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setKeySize(256).build())
                generateKey()
            }
        }
        val encoded = ByteArrayOutputStream()
        DataOutputStream(encoded).use { out ->
            out.write(value.verifier.salt)
            out.write(value.verifier.hash)
            out.writeBoolean(value.verifier.sha256)
            out.writeUTF(value.timeout.name)
            out.writeBoolean(value.biometrics)
            out.writeInt(value.attempts.failures)
            out.writeLong(value.attempts.recordedAt)
            out.writeInt(value.attempts.boot)
        }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key)
        check(cipher.iv.size == 12)
        val clear = encoded.toByteArray()
        val sealed = try { cipher.doFinal(clear) } finally { clear.fill(0) }
        val output = file.startWrite()
        try {
            output.write(1)
            output.write(cipher.iv)
            output.write(sealed)
            file.finishWrite(output)
        } catch (e: Exception) {
            file.failWrite(output)
            throw e
        }
        val stored = checkNotNull(read())
        check(stored.attempts == value.attempts && stored.timeout == value.timeout &&
            stored.biometrics == value.biometrics && stored.verifier.sha256 == value.verifier.sha256 &&
            stored.verifier.salt.contentEquals(value.verifier.salt) && stored.verifier.hash.contentEquals(value.verifier.hash))
    }

    override fun disable() {
        file.delete()
        check(!credentialExists())
        // Once the durable credential is removed, key cleanup cannot undo the disable action.
        runCatching { appKeyStore().deleteEntry(alias) }
    }
}
