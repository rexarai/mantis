package com.mantis.storage

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import android.util.Log
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Single source of truth for all persistent MANTIS configuration.
 *
 * Two storage tiers:
 *  1. Android Keystore (alias "mantis_api_key") — AES/GCM encryption of the
 *     user's LLM API key. The raw key never touches disk unencrypted.
 *  2. EncryptedSharedPreferences backed by MasterKey — all other settings
 *     (name, onboarding state, PIN hash/salt, lock config, etc.).
 *
 * Instantiate once in MantisApp and access via (context.applicationContext as MantisApp).secureConfig.
 */
class SecureConfig(context: Context) {

    private val appContext = context.applicationContext

    // ── EncryptedSharedPreferences ────────────────────────────────────────────

    private val masterKey = MasterKey.Builder(appContext)
        .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
        .build()

    private val prefs = EncryptedSharedPreferences.create(
        appContext,
        "mantis_secure_prefs",
        masterKey,
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
    )

    // ── Android Keystore — API key ────────────────────────────────────────────

    private val keyStore = KeyStore.getInstance("AndroidKeyStore").also { it.load(null) }

    private fun getOrCreateApiSecretKey(): SecretKey {
        keyStore.getKey(API_KEY_ALIAS, null)?.let { return it as SecretKey }
        KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore").apply {
            init(
                KeyGenParameterSpec.Builder(
                    API_KEY_ALIAS,
                    KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
                )
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setKeySize(256)
                    .build()
            )
            generateKey()
        }
        return keyStore.getKey(API_KEY_ALIAS, null) as SecretKey
    }

    fun setApiKey(apiKey: String) {
        // Strip all non-printable / non-ASCII characters before storing.
        // Samsung's clipboard sometimes injects zero-width spaces (U+200B) and other
        // invisible Unicode when pasting — these are invisible to the user but cause
        // Anthropic to reject the key with HTTP 401.
        val cleaned = apiKey.filter { it.code in 33..126 }
        Log.d(TAG, "setApiKey: original len=${apiKey.length} cleaned len=${cleaned.length}" +
            if (cleaned.length != apiKey.length) " (stripped ${apiKey.length - cleaned.length} invisible chars)" else "")

        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateApiSecretKey())
        val encrypted = cipher.doFinal(cleaned.toByteArray(Charsets.UTF_8))
        prefs.edit()
            .putString(KEY_API_KEY_ENCRYPTED, Base64.encodeToString(encrypted, Base64.NO_WRAP))
            .putString(KEY_API_KEY_IV, Base64.encodeToString(cipher.iv, Base64.NO_WRAP))
            .apply()
    }

    fun getApiKey(): String? {
        val encryptedB64 = prefs.getString(KEY_API_KEY_ENCRYPTED, null) ?: return null
        val ivB64 = prefs.getString(KEY_API_KEY_IV, null) ?: return null
        return try {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(
                Cipher.DECRYPT_MODE,
                getOrCreateApiSecretKey(),
                GCMParameterSpec(128, Base64.decode(ivB64, Base64.NO_WRAP))
            )
            String(cipher.doFinal(Base64.decode(encryptedB64, Base64.NO_WRAP)), Charsets.UTF_8)
        } catch (e: Exception) {
            Log.e(TAG, "getApiKey: decryption failed — Keystore key may be stale after Clear Data", e)
            null
        }
    }

    fun clearApiKey() {
        prefs.edit()
            .remove(KEY_API_KEY_ENCRYPTED)
            .remove(KEY_API_KEY_IV)
            .apply()
        if (keyStore.containsAlias(API_KEY_ALIAS)) {
            keyStore.deleteEntry(API_KEY_ALIAS)
        }
    }

    fun hasApiKey(): Boolean = prefs.contains(KEY_API_KEY_ENCRYPTED)

    // ── Config properties ─────────────────────────────────────────────────────

    var name: String
        get() = prefs.getString(KEY_NAME, "") ?: ""
        set(value) { prefs.edit().putString(KEY_NAME, value).apply() }

    var llmChoice: String
        get() = prefs.getString(KEY_LLM_CHOICE, "") ?: ""
        set(value) { prefs.edit().putString(KEY_LLM_CHOICE, value).apply() }

    var modelId: String
        get() = prefs.getString(KEY_MODEL_ID, "") ?: ""
        set(value) { prefs.edit().putString(KEY_MODEL_ID, value).apply() }

    var isOnboarded: Boolean
        get() = prefs.getBoolean(KEY_ONBOARDED, false)
        set(value) { prefs.edit().putBoolean(KEY_ONBOARDED, value).apply() }

    var pinHash: String
        get() = prefs.getString(KEY_PIN_HASH, "") ?: ""
        set(value) { prefs.edit().putString(KEY_PIN_HASH, value).apply() }

    var pinSalt: String
        get() = prefs.getString(KEY_PIN_SALT, "") ?: ""
        set(value) { prefs.edit().putString(KEY_PIN_SALT, value).apply() }

    var isBiometricEnabled: Boolean
        get() = prefs.getBoolean(KEY_BIOMETRIC_ENABLED, false)
        set(value) { prefs.edit().putBoolean(KEY_BIOMETRIC_ENABLED, value).apply() }

    var isLockEnabled: Boolean
        get() = prefs.getBoolean(KEY_LOCK_ENABLED, false)
        set(value) { prefs.edit().putBoolean(KEY_LOCK_ENABLED, value).apply() }

    var lastActiveTimestamp: Long
        get() = prefs.getLong(KEY_LAST_ACTIVE_TIMESTAMP, 0L)
        set(value) { prefs.edit().putLong(KEY_LAST_ACTIVE_TIMESTAMP, value).apply() }

    var maxStepsSetting: Int
        get() = prefs.getInt(KEY_MAX_STEPS_SETTING, 50)
        set(value) { prefs.edit().putInt(KEY_MAX_STEPS_SETTING, value).apply() }

    var isMediaProjectionValid: Boolean
        get() = prefs.getBoolean(KEY_MEDIA_PROJECTION_VALID, false)
        set(value) { prefs.edit().putBoolean(KEY_MEDIA_PROJECTION_VALID, value).apply() }

    // ── Constants ─────────────────────────────────────────────────────────────

    companion object {
        private const val TAG = "SecureConfig"
        private const val API_KEY_ALIAS = "mantis_api_key"

        private const val KEY_NAME = "name"
        private const val KEY_LLM_CHOICE = "llm_choice"
        private const val KEY_MODEL_ID = "model_id"
        private const val KEY_ONBOARDED = "onboarded"
        private const val KEY_API_KEY_ENCRYPTED = "api_key_encrypted"
        private const val KEY_API_KEY_IV = "api_key_iv"
        private const val KEY_PIN_HASH = "pin_hash"
        private const val KEY_PIN_SALT = "pin_salt"
        private const val KEY_BIOMETRIC_ENABLED = "biometric_enabled"
        private const val KEY_LOCK_ENABLED = "lock_enabled"
        private const val KEY_LAST_ACTIVE_TIMESTAMP = "last_active_timestamp"
        private const val KEY_MAX_STEPS_SETTING = "max_steps_setting"
        private const val KEY_MEDIA_PROJECTION_VALID = "media_projection_valid"
    }
}
