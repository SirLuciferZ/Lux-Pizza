package com.lux.app.feature.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** A request to open a tab's search with a query ("See all" from the Home global search). */
class SearchRequests {
    private val pending = mutableMapOf<TopLevelTab, String>()
    var count by mutableIntStateOf(0)
        private set

    fun request(tab: TopLevelTab, query: String) {
        pending[tab] = query
        count += 1
    }

    /** Returns the query waiting for [tab] and clears it, or null when there is nothing new. */
    fun consume(tab: TopLevelTab): String? = pending.remove(tab)
}

/** Runs [onRequest] once for each new search request made for [tab], including one made before this composable entered composition. */
@Composable
fun SearchRequestEffect(
    requests: SearchRequests,
    tab: TopLevelTab,
    onRequest: (String) -> Unit,
) {
    LaunchedEffect(requests.count) {
        requests.consume(tab)?.let(onRequest)
    }
}
