package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.superAiDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "superai_settings"
)

class SettingsPreferences(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val THEME_PALETTE = stringPreferencesKey("theme_palette")
        val BUBBLE_STYLE = stringPreferencesKey("bubble_style")
        val AMBIENT_EFFECTS = booleanPreferencesKey("ambient_effects")
        val SHOW_TIMESTAMPS = booleanPreferencesKey("show_timestamps")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val TEXT_SCALE = stringPreferencesKey("text_scale")
        val MEMORY_ENABLED = booleanPreferencesKey("memory_enabled")
        val AUTO_SAVE_RECAPS = booleanPreferencesKey("auto_save_recaps")
        val NICKNAME = stringPreferencesKey("nickname")
        val CUSTOM_INSTRUCTIONS = stringPreferencesKey("custom_instructions")
        val PERSONALITY_STYLE = stringPreferencesKey("personality_style")
        val REPLY_LENGTH = stringPreferencesKey("reply_length")
        val LEBANESE_TRACK = stringPreferencesKey("lebanese_track")
        val LANGUAGE_VIBE = stringPreferencesKey("language_vibe")
        val EMOJI_VIBE = stringPreferencesKey("emoji_vibe")
        val VOICE_STYLE = stringPreferencesKey("voice_style")
        val SPEECH_SPEED = floatPreferencesKey("speech_speed")
        val AUTO_LISTEN_VOICE = booleanPreferencesKey("auto_listen_voice")
        val AUTO_READ_REPLIES = booleanPreferencesKey("auto_read_replies")
        val DEFAULT_MODEL_PRESET = stringPreferencesKey("default_model_preset")
        val DEFAULT_CHAT_MODE = stringPreferencesKey("default_chat_mode")
        val INSTAGRAM_HANDLE = stringPreferencesKey("instagram_handle")
        val TIKTOK_HANDLE = stringPreferencesKey("tiktok_handle")
        val X_HANDLE = stringPreferencesKey("x_handle")
        val WHATSAPP_NUMBER = stringPreferencesKey("whatsapp_number")
    }

    val settingsFlow: Flow<UserSettings> = context.superAiDataStore.data
        .catch { error ->
            if (error is IOException) emit(emptyPreferences())
            else throw error
        }
        .map { prefs ->
        UserSettings(
            themeMode = ThemeMode.fromKey(prefs[Keys.THEME_MODE]),
            themePalette = AppThemePalette.fromKey(prefs[Keys.THEME_PALETTE]),
            bubbleStyle = BubbleStyle.fromId(prefs[Keys.BUBBLE_STYLE]),
            ambientEffectsEnabled = prefs[Keys.AMBIENT_EFFECTS] ?: true,
            showTimestamps = prefs[Keys.SHOW_TIMESTAMPS] ?: false,
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
            textScale = TextScale.fromKey(prefs[Keys.TEXT_SCALE]),
            memoryEnabled = prefs[Keys.MEMORY_ENABLED] ?: true,
            autoSaveChatRecaps = prefs[Keys.AUTO_SAVE_RECAPS] ?: true,
            nickname = prefs[Keys.NICKNAME].orEmpty(),
            customInstructions = prefs[Keys.CUSTOM_INSTRUCTIONS].orEmpty(),
            personalityStyle = PersonalityStyle.fromId(prefs[Keys.PERSONALITY_STYLE]),
            replyLength = ReplyLength.fromId(prefs[Keys.REPLY_LENGTH]),
            lebaneseTrack = LebaneseTrack.fromId(prefs[Keys.LEBANESE_TRACK]),
            languageVibe = LanguageVibe.fromId(prefs[Keys.LANGUAGE_VIBE]),
            emojiVibe = EmojiVibe.fromId(prefs[Keys.EMOJI_VIBE]),
            voiceStyle = VoiceStyle.fromId(prefs[Keys.VOICE_STYLE]),
            speechSpeed = (prefs[Keys.SPEECH_SPEED] ?: 1.0f).coerceIn(0.75f, 1.4f),
            autoListenVoice = prefs[Keys.AUTO_LISTEN_VOICE] ?: true,
            autoReadReplies = prefs[Keys.AUTO_READ_REPLIES] ?: false,
            defaultModelPreset = ModelPreset.fromId(prefs[Keys.DEFAULT_MODEL_PRESET]),
            defaultChatMode = ChatMode.fromId(prefs[Keys.DEFAULT_CHAT_MODE]),
            instagramHandle = prefs[Keys.INSTAGRAM_HANDLE].orEmpty(),
            tiktokHandle = prefs[Keys.TIKTOK_HANDLE].orEmpty(),
            xHandle = prefs[Keys.X_HANDLE].orEmpty(),
            whatsappNumber = prefs[Keys.WHATSAPP_NUMBER].orEmpty()
        )
    }

    suspend fun updateThemeMode(mode: ThemeMode) {
        context.superAiDataStore.edit { it[Keys.THEME_MODE] = mode.key }
    }

    suspend fun updateThemePalette(palette: AppThemePalette) {
        context.superAiDataStore.edit { it[Keys.THEME_PALETTE] = palette.key }
    }

    suspend fun updateBubbleStyle(style: BubbleStyle) {
        context.superAiDataStore.edit { it[Keys.BUBBLE_STYLE] = style.id }
    }

    suspend fun updateAmbientEffects(enabled: Boolean) {
        context.superAiDataStore.edit { it[Keys.AMBIENT_EFFECTS] = enabled }
    }

    suspend fun updateShowTimestamps(enabled: Boolean) {
        context.superAiDataStore.edit { it[Keys.SHOW_TIMESTAMPS] = enabled }
    }

    suspend fun updateHapticsEnabled(enabled: Boolean) {
        context.superAiDataStore.edit { it[Keys.HAPTICS_ENABLED] = enabled }
    }

    suspend fun updateTextScale(scale: TextScale) {
        context.superAiDataStore.edit { it[Keys.TEXT_SCALE] = scale.key }
    }

    suspend fun updateMemoryEnabled(enabled: Boolean) {
        context.superAiDataStore.edit { it[Keys.MEMORY_ENABLED] = enabled }
    }

    suspend fun updateAutoSaveChatRecaps(enabled: Boolean) {
        context.superAiDataStore.edit { it[Keys.AUTO_SAVE_RECAPS] = enabled }
    }

    suspend fun updatePersonalityStyle(style: PersonalityStyle) {
        context.superAiDataStore.edit { it[Keys.PERSONALITY_STYLE] = style.id }
    }

    suspend fun updateReplyLength(length: ReplyLength) {
        context.superAiDataStore.edit { it[Keys.REPLY_LENGTH] = length.id }
    }

    suspend fun updatePersonalization(
        nickname: String,
        customInstructions: String,
        lebaneseTrack: LebaneseTrack,
        languageVibe: LanguageVibe,
        emojiVibe: EmojiVibe
    ) {
        context.superAiDataStore.edit {
            it[Keys.NICKNAME] = nickname.trim().take(40)
            it[Keys.CUSTOM_INSTRUCTIONS] = customInstructions.trim().take(500)
            it[Keys.LEBANESE_TRACK] = lebaneseTrack.id
            it[Keys.LANGUAGE_VIBE] = languageVibe.id
            it[Keys.EMOJI_VIBE] = emojiVibe.id
        }
    }

    suspend fun updateLebaneseTrack(track: LebaneseTrack) {
        context.superAiDataStore.edit { it[Keys.LEBANESE_TRACK] = track.id }
    }

    suspend fun updateVoiceSettings(
        voiceStyle: VoiceStyle,
        speechSpeed: Float,
        autoListen: Boolean
    ) {
        context.superAiDataStore.edit {
            it[Keys.VOICE_STYLE] = voiceStyle.id
            it[Keys.SPEECH_SPEED] = speechSpeed.coerceIn(0.75f, 1.4f)
            it[Keys.AUTO_LISTEN_VOICE] = autoListen
        }
    }

    suspend fun updateAutoReadReplies(enabled: Boolean) {
        context.superAiDataStore.edit { it[Keys.AUTO_READ_REPLIES] = enabled }
    }

    suspend fun updateDefaultModelPreset(preset: ModelPreset) {
        context.superAiDataStore.edit { it[Keys.DEFAULT_MODEL_PRESET] = preset.id }
    }

    suspend fun updateDefaultChatMode(mode: ChatMode) {
        context.superAiDataStore.edit { it[Keys.DEFAULT_CHAT_MODE] = mode.id }
    }

    suspend fun updateSocialLinks(
        instagram: String,
        tiktok: String,
        xHandle: String,
        whatsapp: String
    ) {
        context.superAiDataStore.edit {
            it[Keys.INSTAGRAM_HANDLE] = instagram.trim().removePrefix("@").take(60)
            it[Keys.TIKTOK_HANDLE] = tiktok.trim().removePrefix("@").take(60)
            it[Keys.X_HANDLE] = xHandle.trim().removePrefix("@").take(60)
            it[Keys.WHATSAPP_NUMBER] = whatsapp.trim().take(30)
        }
    }

    suspend fun resetToDefaults() {
        context.superAiDataStore.edit { it.clear() }
    }
}
