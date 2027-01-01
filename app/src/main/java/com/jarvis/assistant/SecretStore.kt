package com.jarvis.assistant

import android.content.Context
import android.os.Build
import android.util.Base64
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.nio.ByteBuffer
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Stores API credentials encrypted with an AES-GCM key held by Android Keystore.
 * Only the ciphertext and nonce are written to SharedPreferences.
 */
class SecretStore internal constructor(
    context: Context,
    private val keyProvider: () -> SecretKey,
) {
    constructor(context: Context) : this(context.applicationContext, ::getOrCreateKeystoreKey)

    private val prefs = context.applicationContext.getSharedPreferences("jarvis_secrets", Context.MODE_PRIVATE)

    fun get(name: String): String {
        val encoded = prefs.getString(name, null) ?: return ""
        return try {
            val packed = Base64.decode(encoded, Base64.NO_WRAP)
            if (packed.size <= NONCE_BYTES) throw IllegalStateException("Invalid encrypted secret")
            val nonce = packed.copyOfRange(0, NONCE_BYTES)
            val ciphertext = packed.copyOfRange(NONCE_BYTES, packed.size)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, keyProvider(), GCMParameterSpec(TAG_BITS, nonce))
            String(cipher.doFinal(ciphertext), StandardCharsets.UTF_8)
        } catch (_: Exception) {
            // A restored or invalidated Keystore key cannot decrypt this value. Never fall back to plaintext.
            prefs.edit().remove(name).apply()
            ""
        }
    }

    fun put(name: String, value: String) {
        if (value.isEmpty()) {
            prefs.edit().remove(name).apply()
            return
        }
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, keyProvider())
        val nonce = cipher.iv ?: throw IllegalStateException("Android Keystore did not provide an AES-GCM nonce")
        val ciphertext = cipher.doFinal(value.toByteArray(StandardCharsets.UTF_8))
        val packed = ByteBuffer.allocate(nonce.size + ciphertext.size).put(nonce).put(ciphertext).array()
        prefs.edit().putString(name, Base64.encodeToString(packed, Base64.NO_WRAP)).apply()
    }

    companion object {
        private const val ALIAS = "jarvis_api_secrets_aes_v1"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val NONCE_BYTES = 12
        private const val TAG_BITS = 128

        // Robolectric does not implement the AndroidKeyStore provider. Keep a process-local test key
        // only in its simulated runtime; real Android devices always use the hardware-backed/system Keystore.
        @Volatile private var robolectricTestKey: SecretKey? = null

        private fun getOrCreateKeystoreKey(): SecretKey {
            if (Build.FINGERPRINT.startsWith("robolectric", ignoreCase = true)) {
                return robolectricTestKey ?: synchronized(this) {
                    robolectricTestKey ?: KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES)
                        .apply { init(256) }
                        .generateKey()
                        .also { robolectricTestKey = it }
                }
            }
            val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
            (store.getKey(ALIAS, null) as? SecretKey)?.let { return it }
            val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
            generator.init(
                KeyGenParameterSpec.Builder(
                    ALIAS,
                    KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
                )
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setKeySize(256)
                    .setRandomizedEncryptionRequired(true)
                    .build(),
            )
            return generator.generateKey()
        }
    }
}
