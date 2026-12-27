package com.personal.jellyfintv

import com.personal.jellyfintv.data.model.MediaItem
import com.personal.jellyfintv.data.model.MediaItemType
import com.personal.jellyfintv.data.model.MediaSegment
import com.personal.jellyfintv.data.model.SkipSegmentType
import com.personal.jellyfintv.player.PlayerPlaybackRules
import com.personal.jellyfintv.player.PlayerUiState
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayerPlaybackRulesTest {

    private val nextEp = MediaItem(
        id = "ep-2",
        title = "Mountains",
        type = MediaItemType.EPISODE,
        overview = null,
        year = 2006,
        imageUrl = null,
        backdropUrl = null,
        runTimeMs = 3_000_000L,
        resumePositionMs = 0L,
        isPlayed = false,
    )

    @Test
    fun shouldAutoSkipIntro_onlyTriggersOncePerItemWhenEnabled() {
        val intro = MediaSegment(SkipSegmentType.INTRO, 10_000L, 60_000L)
        val state = PlayerUiState(
            currentItemId = "ep-1",
            autoSkipIntro = true,
            activeSkipSegment = intro,
        )
        assertTrue(PlayerPlaybackRules.shouldAutoSkipIntro(state, alreadySkippedItemId = null))
        assertFalse(PlayerPlaybackRules.shouldAutoSkipIntro(state, alreadySkippedItemId = "ep-1"))
        assertFalse(PlayerPlaybackRules.shouldAutoSkipIntro(state.copy(autoSkipIntro = false), null))
        assertFalse(
            PlayerPlaybackRules.shouldAutoSkipIntro(
                state.copy(activeSkipSegment = MediaSegment(SkipSegmentType.RECAP, 0L, 20_000L)),
                null,
            ),
        )
    }

    @Test
    fun shouldTriggerUpNext_firesInOutroOrLast25Seconds() {
        val base = PlayerUiState(
            currentItemId = "ep-1",
            isLoading = false,
            autoPlayNext = true,
            nextEpisode = nextEp,
            durationMs = 100_000L,
            currentPositionMs = 50_000L,
        )
        assertFalse(PlayerPlaybackRules.shouldTriggerUpNext(base, dismissedItemId = null))

        // Near end (20s remaining)
        assertTrue(PlayerPlaybackRules.shouldTriggerUpNext(base.copy(currentPositionMs = 80_000L), null))

        // Outro segment active even if >25s remain
        val inOutro = base.copy(
            currentPositionMs = 40_000L,
            activeSkipSegment = MediaSegment(SkipSegmentType.OUTRO, 35_000L, 95_000L),
        )
        assertTrue(PlayerPlaybackRules.shouldTriggerUpNext(inOutro, null))

        // Dismissed or autoPlayNext disabled suppresses trigger
        assertFalse(PlayerPlaybackRules.shouldTriggerUpNext(inOutro, dismissedItemId = "ep-1"))
        assertFalse(PlayerPlaybackRules.shouldTriggerUpNext(inOutro.copy(autoPlayNext = false), null))
    }

    @Test
    fun shouldCancelUpNext_cancelsWhenSeekingMoreThan30SecondsBeforeEnd() {
        val base = PlayerUiState(
            currentItemId = "ep-1",
            durationMs = 100_000L,
            currentPositionMs = 60_000L,
        )
        assertTrue(PlayerPlaybackRules.shouldCancelUpNext(base))
        assertFalse(PlayerPlaybackRules.shouldCancelUpNext(base.copy(currentPositionMs = 75_000L)))
        assertFalse(PlayerPlaybackRules.shouldCancelUpNext(base.copy(isEnded = true)))
    }
}
