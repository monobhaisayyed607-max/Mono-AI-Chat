package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.monoSettingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "mono_ai_settings"
)

enum class VoiceLanguage(
    val displayName: String,
    val subtitle: String,
    val recognizerLocale: String,
    val ttsLanguageTag: String,
    val promptHint: String,
) {
    HINGLISH(
        displayName = "Hinglish",
        subtitle = "Hindi + English natural mix",
        recognizerLocale = "en-IN",
        ttsLanguageTag = "en-IN",
        promptHint = "Hinglish (natural conversational mix of Hindi and English)",
    ),
    HINDI(
        displayName = "Hindi (हिन्दी)",
        subtitle = "Devanagari script & Hindi voice",
        recognizerLocale = "hi-IN",
        ttsLanguageTag = "hi-IN",
        promptHint = "Hindi",
    ),
    ENGLISH(
        displayName = "English (India)",
        subtitle = "Clear Indian English",
        recognizerLocale = "en-IN",
        ttsLanguageTag = "en-IN",
        promptHint = "English",
    ),
}

data class MonoSettings(
    val customApiKey: String = "",
    val voiceLanguage: VoiceLanguage = VoiceLanguage.HINGLISH,
    val autoSpeak: Boolean = true,
    val isMuted: Boolean = false,
    val isDarkTheme: Boolean = false,
    val chatLockEnabled: Boolean = false,
    val restrictedChatEnabled: Boolean = false,
    val translateMessagesEnabled: Boolean = false,
    val isFavoriteChat: Boolean = false,
)

class SettingsRepository(private val context: Context) {

    private object Keys {
        val CUSTOM_API_KEY = stringPreferencesKey("custom_gemini_api_key")
        val VOICE_LANGUAGE = stringPreferencesKey("voice_language")
        val AUTO_SPEAK = booleanPreferencesKey("auto_speak")
        val IS_MUTED = booleanPreferencesKey("is_muted")
        val IS_DARK_THEME = booleanPreferencesKey("is_dark_theme")
        val CHAT_LOCK_ENABLED = booleanPreferencesKey("chat_lock_enabled")
        val RESTRICTED_CHAT_ENABLED = booleanPreferencesKey("restricted_chat_enabled")
        val TRANSLATE_MESSAGES_ENABLED = booleanPreferencesKey("translate_messages_enabled")
        val IS_FAVORITE_CHAT = booleanPreferencesKey("is_favorite_chat")
    }

    val settingsFlow: Flow<MonoSettings> = context.monoSettingsDataStore.data.map { prefs ->
        val langName = prefs[Keys.VOICE_LANGUAGE] ?: VoiceLanguage.HINGLISH.name
        val language = VoiceLanguage.entries.firstOrNull { it.name == langName }
            ?: VoiceLanguage.HINGLISH
        MonoSettings(
            customApiKey = prefs[Keys.CUSTOM_API_KEY].orEmpty(),
            voiceLanguage = language,
            autoSpeak = prefs[Keys.AUTO_SPEAK] ?: true,
            isMuted = prefs[Keys.IS_MUTED] ?: false,
            isDarkTheme = prefs[Keys.IS_DARK_THEME] ?: false,
            chatLockEnabled = prefs[Keys.CHAT_LOCK_ENABLED] ?: false,
            restrictedChatEnabled = prefs[Keys.RESTRICTED_CHAT_ENABLED] ?: false,
            translateMessagesEnabled = prefs[Keys.TRANSLATE_MESSAGES_ENABLED] ?: false,
            isFavoriteChat = prefs[Keys.IS_FAVORITE_CHAT] ?: false,
        )
    }

    suspend fun updateCustomApiKey(apiKey: String) {
        context.monoSettingsDataStore.edit { prefs ->
            prefs[Keys.CUSTOM_API_KEY] = apiKey.trim()
        }
    }

    suspend fun updateVoiceLanguage(language: VoiceLanguage) {
        context.monoSettingsDataStore.edit { prefs ->
            prefs[Keys.VOICE_LANGUAGE] = language.name
        }
    }

    suspend fun updateAutoSpeak(enabled: Boolean) {
        context.monoSettingsDataStore.edit { prefs ->
            prefs[Keys.AUTO_SPEAK] = enabled
        }
    }

    suspend fun updateMuted(muted: Boolean) {
        context.monoSettingsDataStore.edit { prefs ->
            prefs[Keys.IS_MUTED] = muted
        }
    }

    suspend fun updateDarkTheme(isDark: Boolean) {
        context.monoSettingsDataStore.edit { prefs ->
            prefs[Keys.IS_DARK_THEME] = isDark
        }
    }

    suspend fun updateChatLock(enabled: Boolean) {
        context.monoSettingsDataStore.edit { prefs ->
            prefs[Keys.CHAT_LOCK_ENABLED] = enabled
        }
    }

    suspend fun updateRestrictedChat(enabled: Boolean) {
        context.monoSettingsDataStore.edit { prefs ->
            prefs[Keys.RESTRICTED_CHAT_ENABLED] = enabled
        }
    }

    suspend fun updateTranslateMessages(enabled: Boolean) {
        context.monoSettingsDataStore.edit { prefs ->
            prefs[Keys.TRANSLATE_MESSAGES_ENABLED] = enabled
        }
    }

    suspend fun updateFavoriteChat(favorite: Boolean) {
        context.monoSettingsDataStore.edit { prefs ->
            prefs[Keys.IS_FAVORITE_CHAT] = favorite
        }
    }

    suspend fun clearAll() {
        context.monoSettingsDataStore.edit { prefs ->
            prefs.clear()
        }
    }
}
