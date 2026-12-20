package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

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

enum class GlowIntensityMode(
    val displayName: String,
    val subtitle: String,
) {
    REALISTIC(
        displayName = "Realistic",
        subtitle = "High brightness & sharp specular refraction",
    ),
    NATURAL(
        displayName = "Natural",
        subtitle = "Balanced glow & smooth glass diffusion",
    ),
    SOFT(
        displayName = "Soft",
        subtitle = "Subtle ambient highlight & gentle touch feedback",
    ),
}

data class QuickChipItem(
    val id: String = UUID.randomUUID().toString(),
    val label: String,
    val prompt: String,
    val iconKey: String = "spark",
)

fun defaultQuickChips(): List<QuickChipItem> = listOf(
    QuickChipItem(
        id = "quick_chip_translate_hindi",
        label = "Translate to Hindi",
        prompt = "Translate \"Hello, how are you today?\" into natural Hindi",
        iconKey = "translate",
    ),
    QuickChipItem(
        id = "quick_chip_quantum_hinglish",
        label = "Explain quantum physics in Hinglish",
        prompt = "Explain quantum physics in simple Hinglish",
        iconKey = "spark",
    ),
    QuickChipItem(
        id = "quick_chip_write_email",
        label = "Write an email",
        prompt = "Write a polite and professional email",
        iconKey = "mail",
    ),
    QuickChipItem(
        id = "quick_chip_trip_plan",
        label = "Plan Mumbai to Pune trip",
        prompt = "Plan a fun 2-day Mumbai to Pune trip itinerary",
        iconKey = "bolt",
    ),
    QuickChipItem(
        id = "quick_chip_productivity",
        label = "Productivity tip",
        prompt = "Give me a quick, practical productivity tip for today",
        iconKey = "book",
    ),
    QuickChipItem(
        id = "quick_chip_summarize_notes",
        label = "Summarize notes",
        prompt = "Help me summarize my notes into clear bullet points",
        iconKey = "doc",
    ),
)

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
    val glowOnTouchEnabled: Boolean = true,
    val glowIntensityMode: GlowIntensityMode = GlowIntensityMode.NATURAL,
    val customQuickChips: List<QuickChipItem> = defaultQuickChips(),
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
        val GLOW_ON_TOUCH_ENABLED = booleanPreferencesKey("glow_on_touch_enabled")
        val GLOW_INTENSITY_MODE = stringPreferencesKey("glow_intensity_mode")
        val CUSTOM_QUICK_CHIPS = stringPreferencesKey("custom_quick_chips_json")
    }

    val settingsFlow: Flow<MonoSettings> = context.monoSettingsDataStore.data.map { prefs ->
        val langName = prefs[Keys.VOICE_LANGUAGE] ?: VoiceLanguage.HINGLISH.name
        val language = VoiceLanguage.entries.firstOrNull { it.name == langName }
            ?: VoiceLanguage.HINGLISH
        val glowModeName = prefs[Keys.GLOW_INTENSITY_MODE] ?: GlowIntensityMode.NATURAL.name
        val glowMode = GlowIntensityMode.entries.firstOrNull { it.name == glowModeName }
            ?: GlowIntensityMode.NATURAL
        val chipsJson = prefs[Keys.CUSTOM_QUICK_CHIPS]
        val quickChips = if (chipsJson.isNullOrBlank()) {
            defaultQuickChips()
        } else {
            decodeQuickChips(chipsJson)
        }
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
            glowOnTouchEnabled = prefs[Keys.GLOW_ON_TOUCH_ENABLED] ?: true,
            glowIntensityMode = glowMode,
            customQuickChips = quickChips,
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

    suspend fun updateGlowOnTouch(enabled: Boolean) {
        context.monoSettingsDataStore.edit { prefs ->
            prefs[Keys.GLOW_ON_TOUCH_ENABLED] = enabled
        }
    }

    suspend fun updateGlowIntensityMode(mode: GlowIntensityMode) {
        context.monoSettingsDataStore.edit { prefs ->
            prefs[Keys.GLOW_INTENSITY_MODE] = mode.name
        }
    }

    suspend fun updateCustomQuickChips(chips: List<QuickChipItem>) {
        context.monoSettingsDataStore.edit { prefs ->
            prefs[Keys.CUSTOM_QUICK_CHIPS] = encodeQuickChips(chips)
        }
    }

    suspend fun resetQuickChipsToDefault() {
        context.monoSettingsDataStore.edit { prefs ->
            prefs.remove(Keys.CUSTOM_QUICK_CHIPS)
        }
    }

    suspend fun clearAll() {
        context.monoSettingsDataStore.edit { prefs ->
            prefs.clear()
        }
    }

    companion object {
        private fun encodeQuickChips(chips: List<QuickChipItem>): String {
            val arr = JSONArray()
            chips.forEach { chip ->
                arr.put(
                    JSONObject().apply {
                        put("id", chip.id)
                        put("label", chip.label)
                        put("prompt", chip.prompt)
                        put("iconKey", chip.iconKey)
                    },
                )
            }
            return arr.toString()
        }

        private fun decodeQuickChips(raw: String): List<QuickChipItem> {
            return runCatching {
                val arr = JSONArray(raw)
                buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val label = obj.optString("label", "").trim()
                        val prompt = obj.optString("prompt", "").trim()
                        if (label.isEmpty() || prompt.isEmpty()) continue
                        add(
                            QuickChipItem(
                                id = obj.optString("id", UUID.randomUUID().toString()),
                                label = label,
                                prompt = prompt,
                                iconKey = obj.optString("iconKey", "spark").ifBlank { "spark" },
                            ),
                        )
                    }
                }
            }.getOrElse { defaultQuickChips() }
        }
    }
}
