package com.mindbloom.app.data.session

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Author: Syahmul
 * Purpose: Store a JWT encrypted with an Android Keystore-backed key.
 *
 * Security:
 * - Never stores the JWT as plaintext.
 * - Uses AES-GCM authenticated encryption.
 * - Does not log the JWT or encryption key.
 */
class SessionManager(context: Context) {
    private val preferences = context.applicationContext
        .getSharedPreferences(
            "mindbloom_secure_session",
            Context.MODE_PRIVATE
        )
    private val keyAlias = "mindbloom_session_key"
    private val tokenKey = "encrypted_access_token"

    /**
     * Retrieve or create a non-exportable AES key.
     */
    private fun getSecretKey(): SecretKey {
        val keyStore = KeyStore.getInstance("AndroidKeyStore")
        keyStore.load(null)

        val existingKey = keyStore.getKey(
            keyAlias,
            null
        ) as? SecretKey

        if (existingKey != null) {
            return existingKey
        }

        val keyGenerator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            "AndroidKeyStore"
        )

        val specification = KeyGenParameterSpec.Builder(
            keyAlias,
            KeyProperties.PURPOSE_ENCRYPT or
                    KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(
                KeyProperties.ENCRYPTION_PADDING_NONE
            )
            .setKeySize(256)
            .build()

        keyGenerator.init(specification)

        return keyGenerator.generateKey()
    }

    /**
     * Encrypt and persist the JWT.
     */
    fun saveToken(token: String) {
        require(token.isNotBlank()) {
            "Access token cannot be empty."
        }

        val cipher = Cipher.getInstance(
            "AES/GCM/NoPadding"
        )

        cipher.init(
            Cipher.ENCRYPT_MODE,
            getSecretKey()
        )

        val encryptedBytes = cipher.doFinal(
            token.toByteArray(StandardCharsets.UTF_8)
        )

        // Store the random GCM IV together with the ciphertext.
        val combined = cipher.iv + encryptedBytes

        val encoded = Base64.encodeToString(
            combined,
            Base64.NO_WRAP
        )

        check(
            preferences.edit()
                .putString(tokenKey, encoded)
                .commit()
        ) {
            "Unable to save encrypted session."
        }
    }

    /**
     * Decrypt the saved JWT.
     * Returns null if no usable session exists.
     */
    fun getToken(): String? {
        val encoded = preferences.getString(
            tokenKey,
            null
        ) ?: return null

        return try {
            val combined = Base64.decode(
                encoded,
                Base64.NO_WRAP
            )

            // AES-GCM uses a 12-byte IV and a 16-byte tag.
            if (combined.size < 29) {
                clearSession()
                return null
            }

            val iv = combined.copyOfRange(0, 12)
            val ciphertext = combined.copyOfRange(
                12,
                combined.size
            )

            val cipher = Cipher.getInstance(
                "AES/GCM/NoPadding"
            )

            cipher.init(
                Cipher.DECRYPT_MODE,
                getSecretKey(),
                GCMParameterSpec(128, iv)
            )

            String(
                cipher.doFinal(ciphertext),
                StandardCharsets.UTF_8
            )

        } catch (e: Exception) {
            // Corrupted or undecryptable session:
            // discard it and require a fresh login.
            clearSession()
            null
        }
    }

    /**
     * Remove the saved session.
     */
    fun clearSession() {
        preferences.edit()
            .remove(tokenKey)
            .commit()
    }

    /**
     * Check whether a decryptable token is stored.
     * This does NOT prove the token is valid or unexpired.
     */
    fun hasSession(): Boolean {
        return !getToken().isNullOrBlank()
    }
}
