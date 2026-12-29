package com.lux.app.domain.repository

import kotlinx.coroutines.flow.Flow

/** Recent searches shown in the search popup. Newest first, at most [MAX_RECENT]. */
interface SearchHistoryRepository {
    val recent: Flow<List<String>>

    suspend fun add(query: String)

    suspend fun remove(query: String)

    suspend fun clear()

    companion object {
        const val MAX_RECENT = 3
    }
}
