package com.personal.jellyfintv.player

import com.personal.jellyfintv.data.model.SkipSegmentType

/**
 * Pure playback state transition rules used by PlayerViewModel and unit tests.
 */
object PlayerPlaybackRules {
    const val UP_NEXT_TRIGGER_REMAINING_MS = 25_000L
    const val UP_NEXT_CANCEL_REMAINING_MS = 30_000L
    const val UP_NEXT_COUNTDOWN_SECONDS = 15

    fun shouldAutoSkipIntro(
        state: PlayerUiState,
        alreadySkippedItemId: String?,
    ): Boolean {
        if (!state.autoSkipIntro || state.currentItemId.isBlank()) return false
        if (alreadySkippedItemId == state.currentItemId) return false
        return state.activeSkipSegment?.type == SkipSegmentType.INTRO
    }

    fun canShowUpNext(
        state: PlayerUiState,
        dismissedItemId: String?,
    ): Boolean {
        return state.nextEpisode != null &&
            state.autoPlayNext &&
            state.currentItemId.isNotBlank() &&
            dismissedItemId != state.currentItemId &&
            !state.isLoading &&
            state.durationMs > 0L
    }

    fun shouldTriggerUpNext(
        state: PlayerUiState,
        dismissedItemId: String?,
    ): Boolean {
        if (!canShowUpNext(state, dismissedItemId)) return false
        val remainingMs = (state.durationMs - state.currentPositionMs).coerceAtLeast(0L)
        val inOutro = state.activeSkipSegment?.type == SkipSegmentType.OUTRO
        val nearEnd = remainingMs in 1L..UP_NEXT_TRIGGER_REMAINING_MS || state.isEnded
        return inOutro || nearEnd
    }

    fun shouldCancelUpNext(state: PlayerUiState): Boolean {
        val remainingMs = (state.durationMs - state.currentPositionMs).coerceAtLeast(0L)
        val inOutro = state.activeSkipSegment?.type == SkipSegmentType.OUTRO
        return !inOutro && !state.isEnded && remainingMs > UP_NEXT_CANCEL_REMAINING_MS
    }
}
