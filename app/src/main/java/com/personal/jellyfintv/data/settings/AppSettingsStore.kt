package com.personal.jellyfintv.data.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.personal.jellyfintv.data.model.StreamQuality
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.appSettingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "jellyfin_app_settings",
)

enum class SubtitleSizeOption(val label: String, val fixedSizeSp: Float) {
    SMALL("Small", 18f),
    NORMAL("Normal", 22f),
    LARGE("Large", 28f),
    EXTRA_LARGE("Extra Large", 34f),
}

enum class SubtitleBgOption(val label: String, val alpha: Float) {
    NONE("None", 0f),
    TRANSLUCENT("Translucent", 0.55f),
    SOLID("Solid Black", 0.90f),
}

data class AppSettings(
    val defaultQuality: StreamQuality = StreamQuality.DIRECT_PLAY,
    val autoPlayNext: Boolean = true,
    val autoSkipIntro: Boolean = false,
    val matchFrameRate: Boolean = true,
    val ambientModeEnabled: Boolean = true,
    val subtitleSize: SubtitleSizeOption = SubtitleSizeOption.NORMAL,
    val subtitleBg: SubtitleBgOption = SubtitleBgOption.TRANSLUCENT,
    val recentSearches: List<String> = emptyList(),
)

interface AppSettingsStore {
    val settingsFlow: Flow<AppSettings>
    suspend fun setDefaultQuality(quality: StreamQuality)
    suspend fun setAutoPlayNext(enabled: Boolean)
    suspend fun setAutoSkipIntro(enabled: Boolean)
    suspend fun setMatchFrameRate(enabled: Boolean)
    suspend fun setAmbientModeEnabled(enabled: Boolean)
    suspend fun setSubtitleSize(size: SubtitleSizeOption)
    suspend fun setSubtitleBg(bg: SubtitleBgOption)
    suspend fun addRecentSearch(query: String)
    suspend fun clearRecentSearches()
}

class DataStoreAppSettingsStore(
    private val context: Context,
) : AppSettingsStore {

    override val settingsFlow: Flow<AppSettings> = context.appSettingsDataStore.data.map { prefs ->
        val qualityId = prefs[KEY_DEFAULT_QUALITY]
        val quality = StreamQuality.entries.firstOrNull { it.id == qualityId }
            ?: StreamQuality.DIRECT_PLAY
        val subSizeName = prefs[KEY_SUBTITLE_SIZE]
        val subSize = SubtitleSizeOption.entries.firstOrNull { it.name == subSizeName }
            ?: SubtitleSizeOption.NORMAL
        val subBgName = prefs[KEY_SUBTITLE_BG]
        val subBg = SubtitleBgOption.entries.firstOrNull { it.name == subBgName }
            ?: SubtitleBgOption.TRANSLUCENT
        val recents = prefs[KEY_RECENT_SEARCHES]
            ?.split(SEARCH_DELIMITER)
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() }
            .orEmpty()

        AppSettings(
            defaultQuality = quality,
            autoPlayNext = prefs[KEY_AUTO_PLAY_NEXT] ?: true,
            autoSkipIntro = prefs[KEY_AUTO_SKIP_INTRO] ?: false,
            matchFrameRate = prefs[KEY_MATCH_FRAME_RATE] ?: true,
            ambientModeEnabled = prefs[KEY_AMBIENT_MODE] ?: true,
            subtitleSize = subSize,
            subtitleBg = subBg,
            recentSearches = recents,
        )
    }

    override suspend fun setDefaultQuality(quality: StreamQuality) {
        context.appSettingsDataStore.edit { it[KEY_DEFAULT_QUALITY] = quality.id }
    }

    override suspend fun setAutoPlayNext(enabled: Boolean) {
        context.appSettingsDataStore.edit { it[KEY_AUTO_PLAY_NEXT] = enabled }
    }

    override suspend fun setAutoSkipIntro(enabled: Boolean) {
        context.appSettingsDataStore.edit { it[KEY_AUTO_SKIP_INTRO] = enabled }
    }

    override suspend fun setMatchFrameRate(enabled: Boolean) {
        context.appSettingsDataStore.edit { it[KEY_MATCH_FRAME_RATE] = enabled }
    }

    override suspend fun setAmbientModeEnabled(enabled: Boolean) {
        context.appSettingsDataStore.edit { it[KEY_AMBIENT_MODE] = enabled }
    }

    override suspend fun setSubtitleSize(size: SubtitleSizeOption) {
        context.appSettingsDataStore.edit { it[KEY_SUBTITLE_SIZE] = size.name }
    }

    override suspend fun setSubtitleBg(bg: SubtitleBgOption) {
        context.appSettingsDataStore.edit { it[KEY_SUBTITLE_BG] = bg.name }
    }

    override suspend fun addRecentSearch(query: String) {
        val cleaned = query.trim()
        if (cleaned.length < 2) return
        context.appSettingsDataStore.edit { prefs ->
            val current = prefs[KEY_RECENT_SEARCHES]
                ?.split(SEARCH_DELIMITER)
                ?.filter { it.isNotBlank() && !it.equals(cleaned, ignoreCase = true) }
                .orEmpty()
            val updated = (listOf(cleaned) + current).take(MAX_RECENT_SEARCHES)
            prefs[KEY_RECENT_SEARCHES] = updated.joinToString(SEARCH_DELIMITER)
        }
    }

    override suspend fun clearRecentSearches() {
        context.appSettingsDataStore.edit { it.remove(KEY_RECENT_SEARCHES) }
    }

    private companion object {
        val KEY_DEFAULT_QUALITY = stringPreferencesKey("default_quality")
        val KEY_AUTO_PLAY_NEXT = booleanPreferencesKey("auto_play_next")
        val KEY_AUTO_SKIP_INTRO = booleanPreferencesKey("auto_skip_intro")
        val KEY_MATCH_FRAME_RATE = booleanPreferencesKey("match_frame_rate")
        val KEY_AMBIENT_MODE = booleanPreferencesKey("ambient_mode_enabled")
        val KEY_SUBTITLE_SIZE = stringPreferencesKey("subtitle_size")
        val KEY_SUBTITLE_BG = stringPreferencesKey("subtitle_bg")
        val KEY_RECENT_SEARCHES = stringPreferencesKey("recent_searches")
        const val SEARCH_DELIMITER = "\u001F"
        const val MAX_RECENT_SEARCHES = 8
    }
}
