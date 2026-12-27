package com.personal.jellyfintv.data.auth

import android.content.Context
import com.personal.jellyfintv.BuildConfig
import org.jellyfin.sdk.Jellyfin
import org.jellyfin.sdk.api.client.ApiClient
import org.jellyfin.sdk.createJellyfin
import org.jellyfin.sdk.model.ClientInfo

class JellyfinClientManager(
    context: Context,
) {
    private val appContext = context.applicationContext

    val jellyfin: Jellyfin = createJellyfin {
        this.context = appContext
        clientInfo = ClientInfo(
            name = "Jellyfin TV",
            version = BuildConfig.VERSION_NAME,
        )
    }

    val apiClient: ApiClient = jellyfin.createApi()

    fun configure(
        baseUrl: String,
        accessToken: String? = null,
    ) {
        apiClient.update(
            baseUrl = baseUrl,
            accessToken = accessToken,
        )
    }

    fun clearCredentials() {
        apiClient.update(
            baseUrl = null,
            accessToken = null,
        )
    }

    fun buildAuthorizationHeader(tokenOverride: String? = null): String {
        val client = apiClient.clientInfo
        val device = apiClient.deviceInfo
        val token = tokenOverride ?: apiClient.accessToken

        val params = buildList {
            add("""Client="${escapeHeaderValue(client.name)}"""")
            add("""Device="${escapeHeaderValue(device.name)}"""")
            add("""DeviceId="${escapeHeaderValue(device.id)}"""")
            add("""Version="${escapeHeaderValue(client.version)}"""")
            if (!token.isNullOrBlank()) {
                add("""Token="${escapeHeaderValue(token)}"""")
            }
        }
        return "MediaBrowser ${params.joinToString(", ")}"
    }

    fun buildHttpHeaders(tokenOverride: String? = null): Map<String, String> {
        val token = tokenOverride ?: apiClient.accessToken
        return buildMap {
            put("Authorization", buildAuthorizationHeader(token))
            if (!token.isNullOrBlank()) {
                put("X-Emby-Token", token)
            }
        }
    }

    private fun escapeHeaderValue(value: String): String =
        value.replace("\\", "\\\\").replace("\"", "\\\"")
}
