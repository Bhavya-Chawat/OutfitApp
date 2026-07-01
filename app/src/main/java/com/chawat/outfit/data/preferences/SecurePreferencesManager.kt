package com.chawat.outfit.data.preferences

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

val Context.dataStore by preferencesDataStore(name = "secure_settings")

class SecurePreferencesManager(private val context: Context) {

    private val keystoreAlias = "outfit_api_key_alias"
    private val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }

    init {
        if (!keyStore.containsAlias(keystoreAlias)) {
            val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
            val keyGenParameterSpec = KeyGenParameterSpec.Builder(
                keystoreAlias,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .build()
            keyGenerator.init(keyGenParameterSpec)
            keyGenerator.generateKey()
        }
    }

    private fun getSecretKey(): SecretKey {
        return keyStore.getKey(keystoreAlias, null) as SecretKey
    }

    private fun encrypt(data: String): Pair<String, String> {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, getSecretKey())
        val iv = cipher.iv
        val encryptedData = cipher.doFinal(data.toByteArray(Charsets.UTF_8))
        return Pair(
            Base64.encodeToString(iv, Base64.DEFAULT),
            Base64.encodeToString(encryptedData, Base64.DEFAULT)
        )
    }

    private fun decrypt(ivString: String, encryptedDataString: String): String {
        return try {
            val iv = Base64.decode(ivString, Base64.DEFAULT)
            val encryptedData = Base64.decode(encryptedDataString, Base64.DEFAULT)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            val spec = GCMParameterSpec(128, iv)
            cipher.init(Cipher.DECRYPT_MODE, getSecretKey(), spec)
            val decryptedData = cipher.doFinal(encryptedData)
            String(decryptedData, Charsets.UTF_8)
        } catch (e: Exception) {
            ""
        }
    }

    companion object {
        private val GROQ_API_KEY_DATA = stringPreferencesKey("groq_api_key_data")
        private val GROQ_API_KEY_IV = stringPreferencesKey("groq_api_key_iv")
        private val TOKEN_USAGE = androidx.datastore.preferences.core.intPreferencesKey("token_usage")
        private val TOKEN_USAGE_DATE = androidx.datastore.preferences.core.stringPreferencesKey("token_usage_date")
    }

    private fun getCurrentDateString(): String {
        val sdf = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault())
        return sdf.format(java.util.Date())
    }

    val tokenUsageFlow: Flow<Int> = context.dataStore.data.map { preferences ->
        val savedDate = preferences[TOKEN_USAGE_DATE]
        if (savedDate == getCurrentDateString()) {
            preferences[TOKEN_USAGE] ?: 0
        } else {
            0
        }
    }

    suspend fun incrementTokenUsage(tokens: Int) {
        context.dataStore.edit { preferences ->
            val today = getCurrentDateString()
            val savedDate = preferences[TOKEN_USAGE_DATE]
            if (savedDate == today) {
                val current = preferences[TOKEN_USAGE] ?: 0
                preferences[TOKEN_USAGE] = current + tokens
            } else {
                preferences[TOKEN_USAGE_DATE] = today
                preferences[TOKEN_USAGE] = tokens
            }
        }
    }

    val apiKeyFlow: Flow<String?> = context.dataStore.data.map { preferences ->
        val data = preferences[GROQ_API_KEY_DATA]
        val iv = preferences[GROQ_API_KEY_IV]
        if (data != null && iv != null) {
            val decrypted = decrypt(iv, data)
            if (decrypted.isNotEmpty()) decrypted else null
        } else {
            null
        }
    }

    suspend fun saveApiKey(apiKey: String) {
        val (iv, encryptedData) = encrypt(apiKey)
        context.dataStore.edit { preferences ->
            preferences[GROQ_API_KEY_IV] = iv
            preferences[GROQ_API_KEY_DATA] = encryptedData
        }
    }
}
