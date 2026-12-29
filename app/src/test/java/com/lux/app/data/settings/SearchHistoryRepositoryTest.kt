package com.lux.app.data.settings

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class SearchHistoryRepositoryTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private fun repository(scope: CoroutineScope): SearchHistoryRepositoryImpl {
        val dataStore = PreferenceDataStoreFactory.create(
            scope = scope,
            produceFile = { File(tempFolder.root, "search_history.preferences_pb") },
        )
        return SearchHistoryRepositoryImpl(dataStore)
    }

    @Test
    fun keepsOnlyTheLastThreeSearchesNewestFirst() = runBlocking {
        val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        try {
            val repository = repository(scope)
            repository.add("pizza")
            repository.add("pasta")
            repository.add("cake")
            repository.add("salad")
            assertEquals(listOf("salad", "cake", "pasta"), repository.recent.first())
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun addingAnExistingSearchMovesItToTheFrontWithoutDuplicates() = runBlocking {
        val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        try {
            val repository = repository(scope)
            repository.add("pizza")
            repository.add("pasta")
            repository.add("PIZZA")
            assertEquals(listOf("PIZZA", "pasta"), repository.recent.first())
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun clearRemovesEverySearch() = runBlocking {
        val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        try {
            val repository = repository(scope)
            repository.add("pizza")
            repository.add("pasta")
            repository.clear()
            assertEquals(emptyList<String>(), repository.recent.first())
            repository.add("cake")
            assertEquals(listOf("cake"), repository.recent.first())
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun removeDeletesOneSearchAndBlankIsIgnored() = runBlocking {
        val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        try {
            val repository = repository(scope)
            repository.add("pizza")
            repository.add("pasta")
            repository.add("   ")
            repository.remove("pizza")
            assertEquals(listOf("pasta"), repository.recent.first())
            repository.remove("pasta")
            assertEquals(emptyList<String>(), repository.recent.first())
        } finally {
            scope.cancel()
        }
    }
}
