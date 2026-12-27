package com.personal.jellyfintv

import com.personal.jellyfintv.data.model.MediaItem
import com.personal.jellyfintv.data.model.MediaItemType
import com.personal.jellyfintv.data.model.SearchResults
import com.personal.jellyfintv.ui.state.VoiceCommandParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VoiceCommandParserTest {

    @Test
    fun parse_plainQuery_doesNotAutoPlay() {
        val intent = VoiceCommandParser.parse("  The   Hobbit.  ")
        assertEquals("The Hobbit", intent.searchQuery)
        assertFalse(intent.autoPlayTopMatch)
    }

    @Test
    fun parse_playAndWatchPrefixes_enableAutoPlayAndStripPrefix() {
        val play = VoiceCommandParser.parse("play The Hobbit!")
        assertEquals("The Hobbit", play.searchQuery)
        assertTrue(play.autoPlayTopMatch)

        val watch = VoiceCommandParser.parse("WATCH Planet Earth")
        assertEquals("Planet Earth", watch.searchQuery)
        assertTrue(watch.autoPlayTopMatch)

        val resume = VoiceCommandParser.parse("Resume Fresh Water?")
        assertEquals("Fresh Water", resume.searchQuery)
        assertTrue(resume.autoPlayTopMatch)

        val putOn = VoiceCommandParser.parse("put on fellowship")
        assertEquals("fellowship", putOn.searchQuery)
        assertTrue(putOn.autoPlayTopMatch)
    }

    @Test
    fun parse_blankOrPrefixOnly_handledSafely() {
        assertEquals("", VoiceCommandParser.parse("   ").searchQuery)
        val prefixOnly = VoiceCommandParser.parse("play ")
        assertFalse(prefixOnly.autoPlayTopMatch)
    }

    @Test
    fun pickBestMatch_prefersExactMatchThenStartsWithThenFirstCandidate() {
        val fellowship = sampleItem("1", "The Lord of the Rings: Fellowship", MediaItemType.MOVIE)
        val hobbit = sampleItem("2", "The Hobbit", MediaItemType.MOVIE)
        val planetEarth = sampleItem("3", "Planet Earth", MediaItemType.SERIES)
        val ep = sampleItem("4", "Fresh Water", MediaItemType.EPISODE, seriesName = "Planet Earth")

        val results = SearchResults(
            movies = listOf(fellowship, hobbit),
            series = listOf(planetEarth),
            episodes = listOf(ep),
        )

        assertEquals(hobbit, VoiceCommandParser.pickBestMatch("the hobbit", results))
        assertEquals(ep, VoiceCommandParser.pickBestMatch("fresh water", results))
        assertEquals(fellowship, VoiceCommandParser.pickBestMatch("the lord", results))
        assertNull(VoiceCommandParser.pickBestMatch("hobbit", SearchResults()))
    }

    private fun sampleItem(
        id: String,
        title: String,
        type: MediaItemType,
        seriesName: String? = null,
    ) = MediaItem(
        id = id,
        title = title,
        type = type,
        overview = null,
        year = 2012,
        imageUrl = null,
        backdropUrl = null,
        runTimeMs = 60_000L,
        resumePositionMs = 0L,
        isPlayed = false,
        seriesName = seriesName,
    )
}
