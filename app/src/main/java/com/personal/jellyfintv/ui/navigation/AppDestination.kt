package com.personal.jellyfintv.ui.navigation

import android.net.Uri

sealed class AppDestination(val route: String) {
    data object Home : AppDestination("home")

    data object Library : AppDestination("library/{libraryId}/{libraryName}/{collectionType}") {
        const val ARG_LIBRARY_ID = "libraryId"
        const val ARG_LIBRARY_NAME = "libraryName"
        const val ARG_COLLECTION_TYPE = "collectionType"

        fun createRoute(
            libraryId: String,
            libraryName: String,
            collectionType: String?,
        ): String {
            val encodedName = Uri.encode(libraryName.ifBlank { "Library" })
            val encodedType = Uri.encode(collectionType.orEmpty().ifBlank { "unknown" })
            return "library/$libraryId/$encodedName/$encodedType"
        }
    }

    data object MovieDetail : AppDestination("movie/{itemId}/{movieTitle}") {
        const val ARG_ITEM_ID = "itemId"
        const val ARG_MOVIE_TITLE = "movieTitle"

        fun createRoute(
            itemId: String,
            movieTitle: String,
        ): String {
            val encodedTitle = Uri.encode(movieTitle.ifBlank { "Movie" })
            return "movie/$itemId/$encodedTitle"
        }
    }

    data object Series : AppDestination("series/{seriesId}/{seriesName}") {
        const val ARG_SERIES_ID = "seriesId"
        const val ARG_SERIES_NAME = "seriesName"

        fun createRoute(
            seriesId: String,
            seriesName: String,
        ): String {
            val encodedName = Uri.encode(seriesName.ifBlank { "Series" })
            return "series/$seriesId/$encodedName"
        }
    }

    data object PersonDetail : AppDestination("person/{personId}/{personName}") {
        const val ARG_PERSON_ID = "personId"
        const val ARG_PERSON_NAME = "personName"

        fun createRoute(
            personId: String,
            personName: String,
        ): String {
            val encodedName = Uri.encode(personName.ifBlank { "Person" })
            return "person/$personId/$encodedName"
        }
    }

    data object Player : AppDestination("player/{itemId}?audioIdx={audioIdx}&subIdx={subIdx}&restart={restart}") {
        const val ARG_ITEM_ID = "itemId"
        const val ARG_AUDIO_IDX = "audioIdx"
        const val ARG_SUB_IDX = "subIdx"
        const val ARG_RESTART = "restart"

        fun createRoute(
            itemId: String,
            audioStreamIndex: Int? = null,
            subtitleStreamIndex: Int? = null,
            restart: Boolean = false,
        ): String {
            val audio = audioStreamIndex ?: -1
            val sub = subtitleStreamIndex ?: -1
            return "player/$itemId?audioIdx=$audio&subIdx=$sub&restart=$restart"
        }
    }
}
