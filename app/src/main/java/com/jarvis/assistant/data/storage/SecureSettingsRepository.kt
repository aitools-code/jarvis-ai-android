package com.jarvis.assistant.data.storage

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.jarvis.assistant.data.model.AiProvider
import com.jarvis.assistant.data.model.AppSettings

class SecureSettingsRepository(context: Context) {

    private val prefs: SharedPreferences = try {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        EncryptedSharedPreferences.create(
            context,
            "jarvis_secure_prefs",
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    } catch (_: Exception) {
        context.getSharedPreferences("jarvis_prefs_fallback", Context.MODE_PRIVATE)
    }

    fun loadSettings(): AppSettings {
        val providerName = prefs.getString(KEY_PROVIDER, AiProvider.GEMINI.name)
        val provider = runCatching { AiProvider.valueOf(providerName ?: AiProvider.GEMINI.name) }
            .getOrDefault(AiProvider.GEMINI)
        return AppSettings(
            activeProvider = provider,
            geminiApiKey = prefs.getString(KEY_GEMINI, "") ?: "",
            groqApiKey = prefs.getString(KEY_GROQ, "") ?: "",
            openaiApiKey = prefs.getString(KEY_OPENAI, "") ?: "",
            wakeWordEnabled = prefs.getBoolean(KEY_WAKE_WORD, true),
            autoSpeakReplies = prefs.getBoolean(KEY_AUTO_SPEAK, true),
            voiceStyle = prefs.getString(KEY_VOICE_STYLE, "Jarvis Deep") ?: "Jarvis Deep"
        )
    }

    fun saveSettings(settings: AppSettings) {
        prefs.edit()
            .putString(KEY_PROVIDER, settings.activeProvider.name)
            .putString(KEY_GEMINI, settings.geminiApiKey.trim())
            .putString(KEY_GROQ, settings.groqApiKey.trim())
            .putString(KEY_OPENAI, settings.openaiApiKey.trim())
            .putBoolean(KEY_WAKE_WORD, settings.wakeWordEnabled)
            .putBoolean(KEY_AUTO_SPEAK, settings.autoSpeakReplies)
            .putString(KEY_VOICE_STYLE, settings.voiceStyle)
            .apply()
    }

    companion object {
        private const val KEY_PROVIDER = "active_provider"
        private const val KEY_GEMINI = "gemini_api_key"
        private const val KEY_GROQ = "groq_api_key"
        private const val KEY_OPENAI = "openai_api_key"
        private const val KEY_WAKE_WORD = "wake_word_enabled"
        private const val KEY_AUTO_SPEAK = "auto_speak_replies"
        private const val KEY_VOICE_STYLE = "voice_style"
    }
}
