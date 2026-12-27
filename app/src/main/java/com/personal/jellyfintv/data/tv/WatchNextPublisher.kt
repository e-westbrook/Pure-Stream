package com.personal.jellyfintv.data.tv

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.tvprovider.media.tv.TvContractCompat
import androidx.tvprovider.media.tv.WatchNextProgram
import com.personal.jellyfintv.data.model.MediaItem
import com.personal.jellyfintv.data.model.MediaItemType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Publishes in-progress Jellyfin movies and episodes into the Android TV / Google TV
 * "Watch Next" launcher row. Fails gracefully on emulators or devices without TV provider access.
 */
class WatchNextPublisher(
    context: Context,
) {
    private val appContext = context.applicationContext

    suspend fun syncContinueWatching(items: List<MediaItem>) = withContext(Dispatchers.IO) {
        try {
            val resolver = appContext.contentResolver
            val activeIds = items.map { it.id }.toSet()

            // Map existing Watch Next rows owned by this app by internal provider id
            val existingById = mutableMapOf<String, Long>()
            resolver.query(
                TvContractCompat.WatchNextPrograms.CONTENT_URI,
                arrayOf(
                    TvContractCompat.WatchNextPrograms._ID,
                    TvContractCompat.WatchNextPrograms.COLUMN_INTERNAL_PROVIDER_ID,
                ),
                null,
                null,
                null,
            )?.use { cursor ->
                val idCol = cursor.getColumnIndex(TvContractCompat.WatchNextPrograms._ID)
                val extCol = cursor.getColumnIndex(TvContractCompat.WatchNextPrograms.COLUMN_INTERNAL_PROVIDER_ID)
                while (cursor.moveToNext()) {
                    if (idCol >= 0 && extCol >= 0) {
                        val extId = cursor.getString(extCol)
                        val rowId = cursor.getLong(idCol)
                        if (!extId.isNullOrBlank()) {
                            existingById[extId] = rowId
                        }
                    }
                }
            }

            // Remove stale entries no longer in Continue Watching
            existingById.forEach { (extId, rowId) ->
                if (extId !in activeIds) {
                    resolver.delete(TvContractCompat.buildWatchNextProgramUri(rowId), null, null)
                }
            }

            items.take(MAX_WATCH_NEXT_ITEMS).forEach { item ->
                val program = buildProgram(item)
                val existingRowId = existingById[item.id]
                if (existingRowId != null) {
                    resolver.update(
                        TvContractCompat.buildWatchNextProgramUri(existingRowId),
                        program.toContentValues(),
                        null,
                        null,
                    )
                } else {
                    resolver.insert(
                        TvContractCompat.WatchNextPrograms.CONTENT_URI,
                        program.toContentValues(),
                    )
                }
            }
        } catch (e: Exception) {
            Log.d(TAG, "Watch Next sync skipped: ${e.message}")
        }
    }

    private fun buildProgram(item: MediaItem): WatchNextProgram {
        val deepLinkIntent = Intent(Intent.ACTION_VIEW, Uri.parse("jellyfintv://play/${item.id}")).apply {
            setPackage(appContext.packageName)
        }
        val title = if (!item.seriesName.isNullOrBlank()) item.seriesName else item.title
        val type = when (item.type) {
            MediaItemType.EPISODE -> TvContractCompat.WatchNextPrograms.TYPE_TV_EPISODE
            else -> TvContractCompat.WatchNextPrograms.TYPE_MOVIE
        }

        val builder = WatchNextProgram.Builder()
            .setType(type)
            .setWatchNextType(TvContractCompat.WatchNextPrograms.WATCH_NEXT_TYPE_CONTINUE)
            .setInternalProviderId(item.id)
            .setTitle(title)
            .setDescription(item.overview.orEmpty())
            .setDurationMillis(item.runTimeMs.toInt().coerceAtLeast(0))
            .setLastPlaybackPositionMillis(item.resumePositionMs.toInt().coerceAtLeast(0))
            .setLastEngagementTimeUtcMillis(System.currentTimeMillis())
            .setIntent(deepLinkIntent)

        val artUrl = item.backdropUrl ?: item.imageUrl
        if (!artUrl.isNullOrBlank()) {
            builder.setPosterArtUri(Uri.parse(artUrl))
            builder.setThumbnailUri(Uri.parse(artUrl))
            builder.setPosterArtAspectRatio(TvContractCompat.WatchNextPrograms.ASPECT_RATIO_16_9)
        }
        if (item.type == MediaItemType.EPISODE) {
            item.seasonIndex?.let { builder.setSeasonNumber(it) }
            item.episodeIndex?.let { builder.setEpisodeNumber(it) }
            builder.setEpisodeTitle(item.title)
        }
        return builder.build()
    }

    private companion object {
        const val TAG = "WatchNextPublisher"
        const val MAX_WATCH_NEXT_ITEMS = 10
    }
}
