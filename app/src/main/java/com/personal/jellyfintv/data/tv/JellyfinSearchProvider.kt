package com.personal.jellyfintv.data.tv

import android.app.SearchManager
import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.provider.BaseColumns
import com.personal.jellyfintv.JellyfinTvApp
import kotlinx.coroutines.runBlocking

/**
 * Exposes Jellyfin library titles to Android TV / Google TV global voice & launcher search.
 */
class JellyfinSearchProvider : ContentProvider() {

    override fun onCreate(): Boolean = true

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?,
    ): Cursor {
        val cursor = MatrixCursor(COLUMNS)
        val rawQuery = (selectionArgs?.firstOrNull() ?: uri.lastPathSegment).orEmpty().trim()
        if (rawQuery.length < 2) return cursor

        val app = context?.applicationContext as? JellyfinTvApp ?: return cursor
        val results = runCatching {
            runBlocking {
                app.appContainer.libraryRepository.search(query = rawQuery, limit = 10)
            }.getOrNull()
        }.getOrNull() ?: return cursor

        val combined = results.movies + results.series + results.episodes
        combined.take(12).forEachIndexed { idx, item ->
            cursor.addRow(
                arrayOf<Any>(
                    idx.toLong(),
                    item.title,
                    item.displaySubtitle ?: item.overview?.take(80).orEmpty(),
                    item.id,
                    "jellyfintv://play/${item.id}",
                ),
            )
        }
        return cursor
    }

    override fun getType(uri: Uri): String = "vnd.android.cursor.dir/vnd.jellyfintv.search"
    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = 0
    override fun update(
        uri: Uri,
        values: ContentValues?,
        selection: String?,
        selectionArgs: Array<out String>?,
    ): Int = 0

    companion object {
        private val COLUMNS = arrayOf(
            BaseColumns._ID,
            SearchManager.SUGGEST_COLUMN_TEXT_1,
            SearchManager.SUGGEST_COLUMN_TEXT_2,
            SearchManager.SUGGEST_COLUMN_INTENT_DATA_ID,
            SearchManager.SUGGEST_COLUMN_INTENT_DATA,
        )
    }
}
