package com.personal.jellyfintv.data.auth

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.sessionDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "jellyfin_session",
)

interface SessionStore {
    val sessionFlow: Flow<SessionData?>
    val savedSessionsFlow: Flow<List<SessionData>>
    suspend fun getSession(): SessionData?
    suspend fun saveSession(session: SessionData)
    suspend fun clearSession(removeFromSaved: Boolean = false)
    suspend fun removeSavedSession(session: SessionData)
}

class DataStoreSessionStore(
    private val context: Context,
) : SessionStore {

    override val sessionFlow: Flow<SessionData?> = context.sessionDataStore.data.map { prefs ->
        val serverUrl = prefs[KEY_SERVER_URL]
        val accessToken = prefs[KEY_ACCESS_TOKEN]
        val userId = prefs[KEY_USER_ID]

        if (serverUrl.isNullOrBlank() || accessToken.isNullOrBlank() || userId.isNullOrBlank()) {
            null
        } else {
            SessionData(
                serverUrl = serverUrl,
                accessToken = accessToken,
                userId = userId,
                username = prefs[KEY_USERNAME].orEmpty(),
                serverName = prefs[KEY_SERVER_NAME].orEmpty(),
            )
        }
    }

    override val savedSessionsFlow: Flow<List<SessionData>> = context.sessionDataStore.data.map { prefs ->
        val raw = prefs[KEY_SAVED_PROFILES].orEmpty()
        decodeProfiles(raw)
    }

    override suspend fun getSession(): SessionData? = sessionFlow.first()

    override suspend fun saveSession(session: SessionData) {
        context.sessionDataStore.edit { prefs ->
            prefs[KEY_SERVER_URL] = session.serverUrl
            prefs[KEY_ACCESS_TOKEN] = session.accessToken
            prefs[KEY_USER_ID] = session.userId
            prefs[KEY_USERNAME] = session.username
            prefs[KEY_SERVER_NAME] = session.serverName

            val current = decodeProfiles(prefs[KEY_SAVED_PROFILES].orEmpty())
                .filterNot { it.userId == session.userId && it.serverUrl == session.serverUrl }
            val updated = (listOf(session) + current).take(MAX_PROFILES)
            prefs[KEY_SAVED_PROFILES] = encodeProfiles(updated)
        }
    }

    override suspend fun clearSession(removeFromSaved: Boolean) {
        context.sessionDataStore.edit { prefs ->
            val currentUserId = prefs[KEY_USER_ID]
            val currentUrl = prefs[KEY_SERVER_URL]
            prefs.remove(KEY_SERVER_URL)
            prefs.remove(KEY_ACCESS_TOKEN)
            prefs.remove(KEY_USER_ID)
            prefs.remove(KEY_USERNAME)
            prefs.remove(KEY_SERVER_NAME)
            if (removeFromSaved && currentUserId != null && currentUrl != null) {
                val filtered = decodeProfiles(prefs[KEY_SAVED_PROFILES].orEmpty())
                    .filterNot { it.userId == currentUserId && it.serverUrl == currentUrl }
                prefs[KEY_SAVED_PROFILES] = encodeProfiles(filtered)
            }
        }
    }

    override suspend fun removeSavedSession(session: SessionData) {
        context.sessionDataStore.edit { prefs ->
            val filtered = decodeProfiles(prefs[KEY_SAVED_PROFILES].orEmpty())
                .filterNot { it.userId == session.userId && it.serverUrl == session.serverUrl }
            prefs[KEY_SAVED_PROFILES] = encodeProfiles(filtered)
        }
    }

    private fun encodeProfiles(profiles: List<SessionData>): String =
        profiles.joinToString(PROFILE_SEP) { profile ->
            listOf(
                profile.serverUrl,
                profile.accessToken,
                profile.userId,
                profile.username,
                profile.serverName,
            ).joinToString(FIELD_SEP)
        }

    private fun decodeProfiles(encoded: String): List<SessionData> {
        if (encoded.isBlank()) return emptyList()
        return encoded.split(PROFILE_SEP).mapNotNull { entry ->
            val parts = entry.split(FIELD_SEP)
            if (parts.size < 3 || parts[0].isBlank() || parts[1].isBlank() || parts[2].isBlank()) {
                null
            } else {
                SessionData(
                    serverUrl = parts[0],
                    accessToken = parts[1],
                    userId = parts[2],
                    username = parts.getOrElse(3) { "" },
                    serverName = parts.getOrElse(4) { "" },
                )
            }
        }
    }

    private companion object {
        val KEY_SERVER_URL = stringPreferencesKey("server_url")
        val KEY_ACCESS_TOKEN = stringPreferencesKey("access_token")
        val KEY_USER_ID = stringPreferencesKey("user_id")
        val KEY_USERNAME = stringPreferencesKey("username")
        val KEY_SERVER_NAME = stringPreferencesKey("server_name")
        val KEY_SAVED_PROFILES = stringPreferencesKey("saved_profiles")
        const val PROFILE_SEP = "\u001E"
        const val FIELD_SEP = "\u001F"
        const val MAX_PROFILES = 6
    }
}
