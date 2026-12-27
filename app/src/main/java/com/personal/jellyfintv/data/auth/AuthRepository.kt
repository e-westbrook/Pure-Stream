package com.personal.jellyfintv.data.auth

import java.net.URI
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import org.jellyfin.sdk.api.client.exception.InvalidStatusException
import org.jellyfin.sdk.api.client.extensions.quickConnectApi
import org.jellyfin.sdk.api.client.extensions.systemApi
import org.jellyfin.sdk.api.client.extensions.userApi
import org.jellyfin.sdk.model.api.AuthenticateUserByName
import org.jellyfin.sdk.model.api.AuthenticationResult
import org.jellyfin.sdk.model.api.QuickConnectDto

interface AuthRepository {
    val sessionState: StateFlow<SessionState>
    val savedProfiles: Flow<List<SessionData>>
    suspend fun restoreSession(): SessionState
    suspend fun loginWithPassword(
        serverUrl: String,
        username: String,
        password: String,
    ): Result<SessionData>

    suspend fun initiateQuickConnect(serverUrl: String): Result<QuickConnectTicket>
    fun pollQuickConnect(ticket: QuickConnectTicket): Flow<QuickConnectStatus>
    suspend fun switchProfile(session: SessionData): SessionState
    suspend fun startAddAccount()
    suspend fun removeSavedProfile(session: SessionData)
    suspend fun handleUnauthorized()
    suspend fun logout()
}

class DefaultAuthRepository(
    private val clientManager: JellyfinClientManager,
    private val sessionStore: SessionStore,
) : AuthRepository {

    private val _sessionState = MutableStateFlow<SessionState>(SessionState.Loading)
    override val sessionState: StateFlow<SessionState> = _sessionState.asStateFlow()
    override val savedProfiles: Flow<List<SessionData>> = sessionStore.savedSessionsFlow

    override suspend fun restoreSession(): SessionState = withContext(Dispatchers.IO) {
        _sessionState.value = SessionState.Loading
        val saved = sessionStore.getSession()
        if (saved == null) {
            _sessionState.value = SessionState.Unauthenticated
            return@withContext SessionState.Unauthenticated
        }

        clientManager.configure(
            baseUrl = saved.serverUrl,
            accessToken = saved.accessToken,
        )

        val result = try {
            val currentUser = clientManager.apiClient.userApi.getCurrentUser().content
            val refreshedSession = saved.copy(
                userId = currentUser.id.toString(),
                username = currentUser.name ?: saved.username,
            )
            sessionStore.saveSession(refreshedSession)
            SessionState.Authenticated(refreshedSession)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: InvalidStatusException) {
            if (e.status == HTTP_UNAUTHORIZED || e.status == HTTP_FORBIDDEN) {
                sessionStore.clearSession()
                clientManager.clearCredentials()
                SessionState.Unauthenticated
            } else {
                SessionState.Offline(saved, "Server returned HTTP ${e.status}.")
            }
        } catch (e: Exception) {
            SessionState.Offline(
                session = saved,
                message = e.message ?: "Unable to reach ${saved.serverUrl}.",
            )
        }

        _sessionState.value = result
        result
    }

    override suspend fun loginWithPassword(
        serverUrl: String,
        username: String,
        password: String,
    ): Result<SessionData> = withContext(Dispatchers.IO) {
        runCatchingNonCancel {
            val normalizedUrl = normalizeServerUrl(serverUrl)
            val trimmedUsername = username.trim()
            require(trimmedUsername.isNotEmpty()) { "Username cannot be empty." }

            clientManager.configure(baseUrl = normalizedUrl, accessToken = null)
            val serverName = clientManager.apiClient.systemApi.getPublicSystemInfo()
                .content
                .serverName
                .orEmpty()

            val authResult = clientManager.apiClient.userApi.authenticateUserByName(
                AuthenticateUserByName(
                    username = trimmedUsername,
                    pw = password,
                ),
            ).content

            persistAuthenticationResult(
                serverUrl = normalizedUrl,
                serverName = serverName,
                authResult = authResult,
                fallbackUsername = trimmedUsername,
            )
        }
    }

    override suspend fun initiateQuickConnect(serverUrl: String): Result<QuickConnectTicket> =
        withContext(Dispatchers.IO) {
            runCatchingNonCancel {
                val normalizedUrl = normalizeServerUrl(serverUrl)
                clientManager.configure(baseUrl = normalizedUrl, accessToken = null)

                val serverName = clientManager.apiClient.systemApi.getPublicSystemInfo()
                    .content
                    .serverName
                    .orEmpty()

                val enabled = clientManager.apiClient.quickConnectApi.getQuickConnectEnabled().content
                check(enabled) { "Quick Connect is not enabled on this Jellyfin server." }

                val qcResult = clientManager.apiClient.quickConnectApi.initiateQuickConnect().content
                QuickConnectTicket(
                    serverUrl = normalizedUrl,
                    serverName = serverName,
                    code = qcResult.code,
                    secret = qcResult.secret,
                )
            }
        }

    override fun pollQuickConnect(ticket: QuickConnectTicket): Flow<QuickConnectStatus> = flow {
        emit(QuickConnectStatus.Waiting(ticket))
        clientManager.configure(baseUrl = ticket.serverUrl, accessToken = null)

        while (true) {
            delay(QUICK_CONNECT_POLL_INTERVAL_MS)
            val state = try {
                clientManager.apiClient.quickConnectApi.getQuickConnectState(ticket.secret).content
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                emit(QuickConnectStatus.Error(e.message ?: "Quick Connect polling failed."))
                return@flow
            }

            if (state.authenticated) {
                val authOutcome = try {
                    val authResult = clientManager.apiClient.userApi.authenticateWithQuickConnect(
                        QuickConnectDto(secret = ticket.secret),
                    ).content
                    persistAuthenticationResult(
                        serverUrl = ticket.serverUrl,
                        serverName = ticket.serverName,
                        authResult = authResult,
                        fallbackUsername = "",
                    )
                } catch (ce: CancellationException) {
                    throw ce
                } catch (e: Exception) {
                    emit(
                        QuickConnectStatus.Error(
                            e.message ?: "Quick Connect authorization failed.",
                        ),
                    )
                    return@flow
                }

                emit(QuickConnectStatus.Authenticated(authOutcome))
                return@flow
            }
        }
    }.flowOn(Dispatchers.IO)

    override suspend fun switchProfile(session: SessionData): SessionState =
        withContext(Dispatchers.IO) {
            sessionStore.saveSession(session)
            clientManager.configure(
                baseUrl = session.serverUrl,
                accessToken = session.accessToken,
            )
            restoreSession()
        }

    override suspend fun startAddAccount() = withContext(Dispatchers.IO) {
        sessionStore.clearSession(removeFromSaved = false)
        clientManager.clearCredentials()
        _sessionState.value = SessionState.Unauthenticated
    }

    override suspend fun removeSavedProfile(session: SessionData) = withContext(Dispatchers.IO) {
        sessionStore.removeSavedSession(session)
    }

    override suspend fun handleUnauthorized() = withContext(Dispatchers.IO) {
        if (_sessionState.value is SessionState.Unauthenticated) return@withContext
        sessionStore.clearSession(removeFromSaved = true)
        clientManager.clearCredentials()
        _sessionState.value = SessionState.Unauthenticated
    }

    override suspend fun logout() = withContext(Dispatchers.IO) {
        sessionStore.clearSession(removeFromSaved = true)
        clientManager.clearCredentials()
        _sessionState.value = SessionState.Unauthenticated
    }

    private suspend fun persistAuthenticationResult(
        serverUrl: String,
        serverName: String,
        authResult: AuthenticationResult,
        fallbackUsername: String,
    ): SessionData {
        val accessToken = authResult.accessToken
            ?.takeIf { it.isNotBlank() }
            ?: error("Server did not return an access token.")
        val user = authResult.user ?: error("Server did not return user details.")

        val session = SessionData(
            serverUrl = serverUrl,
            accessToken = accessToken,
            userId = user.id.toString(),
            username = user.name ?: fallbackUsername,
            serverName = serverName,
        )

        clientManager.configure(
            baseUrl = session.serverUrl,
            accessToken = session.accessToken,
        )
        sessionStore.saveSession(session)
        _sessionState.value = SessionState.Authenticated(session)
        return session
    }

    companion object {
        private const val HTTP_UNAUTHORIZED = 401
        private const val HTTP_FORBIDDEN = 403
        private const val QUICK_CONNECT_POLL_INTERVAL_MS = 3_000L

        fun normalizeServerUrl(raw: String): String {
            val trimmed = raw.trim()
            require(trimmed.isNotEmpty()) { "Server URL cannot be empty." }

            val withScheme = if (trimmed.startsWith("http://", ignoreCase = true) ||
                trimmed.startsWith("https://", ignoreCase = true)
            ) {
                trimmed
            } else {
                "http://$trimmed"
            }

            val parsed = try {
                URI(withScheme)
            } catch (e: Exception) {
                throw IllegalArgumentException("Invalid server URL: $trimmed", e)
            }
            require(!parsed.host.isNullOrBlank()) { "Server URL must include a valid host." }

            return withScheme.trimEnd('/')
        }
    }
}

private inline fun <T> runCatchingNonCancel(block: () -> T): Result<T> = try {
    Result.success(block())
} catch (ce: CancellationException) {
    throw ce
} catch (e: Exception) {
    Result.failure(e)
}
