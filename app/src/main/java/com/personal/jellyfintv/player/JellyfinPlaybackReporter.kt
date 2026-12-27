package com.personal.jellyfintv.player

import android.util.Log
import com.personal.jellyfintv.data.auth.JellyfinClientManager
import com.personal.jellyfintv.data.model.JellyfinTicks
import com.personal.jellyfintv.data.model.PlaybackDetails
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jellyfin.sdk.api.client.extensions.playStateApi
import org.jellyfin.sdk.model.api.PlayMethod
import org.jellyfin.sdk.model.api.PlaybackOrder
import org.jellyfin.sdk.model.api.PlaybackProgressInfo
import org.jellyfin.sdk.model.api.PlaybackStartInfo
import org.jellyfin.sdk.model.api.PlaybackStopInfo
import org.jellyfin.sdk.model.api.RepeatMode

data class PlaybackSnapshot(
    val positionMs: Long,
    val isPaused: Boolean,
    val isMuted: Boolean = false,
)

class JellyfinPlaybackReporter(
    private val clientManager: JellyfinClientManager,
    private val progressIntervalMs: Long = DEFAULT_PROGRESS_INTERVAL_MS,
) {
    private var activeDetails: PlaybackDetails? = null
    private var activeItemUuid: UUID? = null
    private var progressJob: Job? = null
    private var started = false
    private var stopped = false

    fun beginSession(
        details: PlaybackDetails,
        scope: CoroutineScope,
        snapshotProvider: () -> PlaybackSnapshot,
    ) {
        progressJob?.cancel()
        activeDetails = details
        activeItemUuid = UUID.fromString(details.itemId)
        started = false
        stopped = false

        scope.launch(Dispatchers.IO) {
            reportStart(details, snapshotProvider())
        }

        progressJob = scope.launch(Dispatchers.IO) {
            while (isActive) {
                delay(progressIntervalMs)
                if (stopped) break
                reportProgressInternal(details, snapshotProvider())
            }
        }
    }

    suspend fun reportProgressNow(snapshot: PlaybackSnapshot) {
        val details = activeDetails ?: return
        if (stopped || !started) return
        withContext(Dispatchers.IO) {
            reportProgressInternal(details, snapshot)
        }
    }

    suspend fun endSession(
        finalPositionMs: Long,
        failed: Boolean = false,
    ) {
        val details = activeDetails ?: return
        val itemUuid = activeItemUuid ?: return
        if (stopped) return
        stopped = true
        progressJob?.cancel()
        progressJob = null

        withContext(NonCancellable + Dispatchers.IO) {
            safeCall("reportPlaybackStopped") {
                clientManager.apiClient.playStateApi.reportPlaybackStopped(
                    PlaybackStopInfo(
                        itemId = itemUuid,
                        mediaSourceId = details.mediaSourceId,
                        playSessionId = details.playSessionId,
                        positionTicks = JellyfinTicks.msToTicks(finalPositionMs),
                        failed = failed,
                    ),
                )
            }
        }
    }

    private suspend fun reportStart(
        details: PlaybackDetails,
        snapshot: PlaybackSnapshot,
    ) {
        val itemUuid = activeItemUuid ?: return
        if (started || stopped) return
        started = true

        safeCall("reportPlaybackStart") {
            clientManager.apiClient.playStateApi.reportPlaybackStart(
                PlaybackStartInfo(
                    canSeek = true,
                    itemId = itemUuid,
                    mediaSourceId = details.mediaSourceId,
                    playSessionId = details.playSessionId,
                    isPaused = snapshot.isPaused,
                    isMuted = snapshot.isMuted,
                    positionTicks = JellyfinTicks.msToTicks(snapshot.positionMs),
                    playMethod = resolvePlayMethod(details),
                    repeatMode = RepeatMode.REPEAT_NONE,
                    playbackOrder = PlaybackOrder.DEFAULT,
                ),
            )
        }
    }

    private suspend fun reportProgressInternal(
        details: PlaybackDetails,
        snapshot: PlaybackSnapshot,
    ) {
        val itemUuid = activeItemUuid ?: return
        if (stopped) return

        safeCall("reportPlaybackProgress") {
            clientManager.apiClient.playStateApi.reportPlaybackProgress(
                PlaybackProgressInfo(
                    canSeek = true,
                    itemId = itemUuid,
                    mediaSourceId = details.mediaSourceId,
                    playSessionId = details.playSessionId,
                    isPaused = snapshot.isPaused,
                    isMuted = snapshot.isMuted,
                    positionTicks = JellyfinTicks.msToTicks(snapshot.positionMs),
                    playMethod = resolvePlayMethod(details),
                    repeatMode = RepeatMode.REPEAT_NONE,
                    playbackOrder = PlaybackOrder.DEFAULT,
                ),
            )
        }
    }

    private fun resolvePlayMethod(details: PlaybackDetails): PlayMethod = when {
        details.isDirectPlay -> PlayMethod.DIRECT_PLAY
        details.isHls -> PlayMethod.TRANSCODE
        else -> PlayMethod.DIRECT_STREAM
    }

    private suspend fun safeCall(
        operation: String,
        block: suspend () -> Unit,
    ) {
        try {
            block()
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Log.w(TAG, "$operation failed: ${e.message}")
        }
    }

    companion object {
        private const val TAG = "JellyfinPlaybackReport"
        const val DEFAULT_PROGRESS_INTERVAL_MS = 15_000L
    }
}
