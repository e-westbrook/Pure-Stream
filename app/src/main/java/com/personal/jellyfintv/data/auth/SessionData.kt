package com.personal.jellyfintv.data.auth

data class SessionData(
    val serverUrl: String,
    val accessToken: String,
    val userId: String,
    val username: String,
    val serverName: String,
)

sealed interface SessionState {
    data object Loading : SessionState
    data object Unauthenticated : SessionState
    data class Authenticated(val session: SessionData) : SessionState
    data class Offline(val session: SessionData, val message: String) : SessionState
}

data class QuickConnectTicket(
    val serverUrl: String,
    val serverName: String,
    val code: String,
    val secret: String,
)

sealed interface QuickConnectStatus {
    data class Waiting(val ticket: QuickConnectTicket) : QuickConnectStatus
    data class Authenticated(val session: SessionData) : QuickConnectStatus
    data class Error(val message: String) : QuickConnectStatus
}
