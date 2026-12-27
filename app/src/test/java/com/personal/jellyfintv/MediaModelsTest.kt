package com.personal.jellyfintv

import com.personal.jellyfintv.data.auth.DefaultAuthRepository
import com.personal.jellyfintv.data.model.JellyfinTicks
import com.personal.jellyfintv.data.model.MediaItem
import com.personal.jellyfintv.data.model.MediaItemType
import com.personal.jellyfintv.data.model.PlaybackDetails
import com.personal.jellyfintv.data.model.TrickplayMetadata
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MediaModelsTest {

    @Test
    fun ticksConversion_roundTripsCorrectly() {
        assertEquals(0L, JellyfinTicks.ticksToMs(null))
        assertEquals(0L, JellyfinTicks.ticksToMs(-100L))
        assertEquals(5_000L, JellyfinTicks.ticksToMs(50_000_000L))
        assertEquals(50_000_000L, JellyfinTicks.msToTicks(5_000L))
        assertEquals(0L, JellyfinTicks.msToTicks(-25L))
    }

    @Test
    fun trickplayMetadata_computesTileColumnRow() {
        val tp = TrickplayMetadata(
            width = 320,
            height = 180,
            tileWidth = 10,
            tileHeight = 10,
            thumbnailCount = 250,
            intervalMs = 10_000,
            mediaSourceId = "src-1",
            resolutionWidth = 320,
        )
        // 0s -> tile 0, col 0, row 0
        assertEquals(0, tp.tileIndexForPosition(0L))
        assertEquals(0, tp.columnForPosition(0L))
        assertEquals(0, tp.rowForPosition(0L))

        // 120s (index 12) -> tile 0, row 1, col 2
        assertEquals(0, tp.tileIndexForPosition(120_000L))
        assertEquals(2, tp.columnForPosition(120_000L))
        assertEquals(1, tp.rowForPosition(120_000L))

        // 1050s (index 105) -> tile 1, row 0, col 5
        assertEquals(1, tp.tileIndexForPosition(1_050_000L))
        assertEquals(5, tp.columnForPosition(1_050_000L))
        assertEquals(0, tp.rowForPosition(1_050_000L))

        // Clamped past end (index 249) -> tile 2, row 4, col 9
        assertEquals(2, tp.tileIndexForPosition(9_999_000L))
        assertEquals(9, tp.columnForPosition(9_999_000L))
        assertEquals(4, tp.rowForPosition(9_999_000L))
    }

    @Test
    fun mediaItem_formatsEpisodeSubtitleAndResumeProgress() {
        val ep = MediaItem(
            id = "ep1",
            title = "Fresh Water",
            type = MediaItemType.EPISODE,
            overview = null,
            year = 2006,
            imageUrl = null,
            backdropUrl = null,
            runTimeMs = 3_000_000L, // 50m
            resumePositionMs = 600_000L, // 10m
            isPlayed = false,
            seriesName = "Planet Earth",
            seasonIndex = 1,
            episodeIndex = 3,
        )
        assertEquals("Planet Earth • S1 E3", ep.displaySubtitle)
        assertEquals(0.2f, ep.resumeFraction ?: -1f, 0.001f)
        assertEquals(40, ep.remainingMinutes)
        assertEquals(50, ep.runTimeMinutes)

        val unstarted = ep.copy(resumePositionMs = 0L)
        assertNull(unstarted.resumeFraction)
        assertNull(unstarted.remainingMinutes)
    }

    @Test
    fun normalizeServerUrl_addsSchemeAndTrimsTrailingSlash() {
        assertEquals(
            "http://192.168.1.50:8096",
            DefaultAuthRepository.normalizeServerUrl("  192.168.1.50:8096/  "),
        )
        assertEquals(
            "https://media.example.com",
            DefaultAuthRepository.normalizeServerUrl("https://media.example.com///"),
        )
    }

    @Test
    fun subtitleOffSentinel_isDistinctFromUnset() {
        assertEquals(-2, PlaybackDetails.SUBTITLE_OFF_INDEX)
    }

    @Test
    fun mediaItem_primaryQualityBadgeAndCollectionSubtitle() {
        val base = MediaItem(
            id = "m1",
            title = "Test",
            type = MediaItemType.MOVIE,
            overview = null,
            year = 2024,
            imageUrl = null,
            backdropUrl = null,
            runTimeMs = 6_000_000L,
            resumePositionMs = 0L,
            isPlayed = false,
        )
        assertNull(base.primaryQualityBadge)
        assertEquals("4K", base.copy(technicalBadges = listOf("4K", "Dolby Vision", "HDR")).primaryQualityBadge)
        assertEquals("DV", base.copy(technicalBadges = listOf("1080p", "Dolby Vision", "HDR")).primaryQualityBadge)
        assertEquals("HDR10+", base.copy(technicalBadges = listOf("1080p", "HDR10+")).primaryQualityBadge)
        assertEquals("HDR", base.copy(technicalBadges = listOf("1080p", "HDR")).primaryQualityBadge)

        val collection = base.copy(type = MediaItemType.COLLECTION, childCount = null)
        assertEquals("Collection", collection.displaySubtitle)
        assertEquals("1 title", collection.copy(childCount = 1).displaySubtitle)
        assertEquals("4 titles", collection.copy(childCount = 4).displaySubtitle)
    }
}
