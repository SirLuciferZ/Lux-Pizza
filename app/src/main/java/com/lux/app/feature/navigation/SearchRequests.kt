package com.lux.app.feature.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

/** A request to open a tab's search with a query ("See all" from the Home global search). */
class SearchRequests {
    var tab by mutableStateOf<TopLevelTab?>(null)
        private set
    var query by mutableStateOf("")
        private set
    var count by mutableIntStateOf(0)
        private set

    fun request(tab: TopLevelTab, query: String) {
        this.tab = tab
        this.query = query
        count += 1
    }
}

/** Runs [onRequest] once for each new search request made for [tab]. */
@Composable
fun SearchRequestEffect(
    requests: SearchRequests,
    tab: TopLevelTab,
    onRequest: (String) -> Unit,
) {
    var handled by remember { mutableIntStateOf(requests.count) }
    LaunchedEffect(requests.count, requests.tab) {
        if (requests.tab == tab && requests.count != handled) {
            handled = requests.count
            onRequest(requests.query)
        }
    }
}
