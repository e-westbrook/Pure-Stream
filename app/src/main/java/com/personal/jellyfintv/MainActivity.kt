package com.personal.jellyfintv

import android.app.SearchManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.mutableStateOf
import com.personal.jellyfintv.ui.navigation.JellyfinAppRoot
import com.personal.jellyfintv.ui.theme.JellyfinTvTheme

class MainActivity : ComponentActivity() {
    private val deepLinkItemId = mutableStateOf<String?>(null)
    private val incomingSearchQuery = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handleIntent(intent)
        val appContainer = (application as JellyfinTvApp).appContainer
        setContent {
            JellyfinTvTheme {
                JellyfinAppRoot(
                    appContainer = appContainer,
                    deepLinkItemId = deepLinkItemId.value,
                    onDeepLinkConsumed = { deepLinkItemId.value = null },
                    incomingSearchQuery = incomingSearchQuery.value,
                    onSearchQueryConsumed = { incomingSearchQuery.value = null },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        if (intent == null) return
        if (intent.action == Intent.ACTION_SEARCH) {
            val query = intent.getStringExtra(SearchManager.QUERY)?.trim()
            if (!query.isNullOrEmpty()) {
                incomingSearchQuery.value = query
            }
            return
        }
        extractPlayItemId(intent)?.let { itemId ->
            deepLinkItemId.value = itemId
        }
    }

    private fun extractPlayItemId(intent: Intent?): String? {
        val uri = intent?.data ?: return null
        if (uri.scheme == "jellyfintv" && uri.host == "play") {
            return uri.pathSegments.firstOrNull()?.takeIf { it.isNotBlank() }
        }
        return null
    }
}
