package com.personal.jellyfintv.di

import android.content.Context
import com.personal.jellyfintv.data.auth.AuthRepository
import com.personal.jellyfintv.data.auth.DataStoreSessionStore
import com.personal.jellyfintv.data.auth.DefaultAuthRepository
import com.personal.jellyfintv.data.auth.JellyfinClientManager
import com.personal.jellyfintv.data.auth.SessionStore
import com.personal.jellyfintv.data.repository.DefaultJellyfinLibraryRepository
import com.personal.jellyfintv.data.repository.JellyfinLibraryRepository
import com.personal.jellyfintv.data.settings.AppSettingsStore
import com.personal.jellyfintv.data.settings.DataStoreAppSettingsStore
import com.personal.jellyfintv.data.tv.WatchNextPublisher
import com.personal.jellyfintv.player.JellyfinPlaybackReporter
import com.personal.jellyfintv.player.JellyfinPlayerController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AppContainer(
    context: Context,
) {
    private val appContext = context.applicationContext
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val sessionStore: SessionStore = DataStoreSessionStore(appContext)
    val settingsStore: AppSettingsStore = DataStoreAppSettingsStore(appContext)
    val watchNextPublisher: WatchNextPublisher = WatchNextPublisher(appContext)
    val clientManager: JellyfinClientManager = JellyfinClientManager(appContext)
    val authRepository: AuthRepository = DefaultAuthRepository(
        clientManager = clientManager,
        sessionStore = sessionStore,
    )
    val libraryRepository: JellyfinLibraryRepository = DefaultJellyfinLibraryRepository(
        clientManager = clientManager,
        sessionStore = sessionStore,
        onUnauthorized = {
            appScope.launch { authRepository.handleUnauthorized() }
        },
    )

    fun createPlaybackReporter(): JellyfinPlaybackReporter =
        JellyfinPlaybackReporter(clientManager = clientManager)

    fun createPlayerController(scope: CoroutineScope): JellyfinPlayerController =
        JellyfinPlayerController(
            context = appContext,
            reporter = createPlaybackReporter(),
            scope = scope,
        )
}
