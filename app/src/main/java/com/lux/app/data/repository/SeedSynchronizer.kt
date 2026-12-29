package com.lux.app.data.repository

import com.lux.app.di.ApplicationScope
import com.lux.app.domain.repository.RecipeRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Runs the bundled-seed sync once per process on the application scope, so screens do not each
 * start their own sync and the first frame is never blocked by it. [failed] is true when the last
 * run failed, so screens can show their load-failed state.
 */
@Singleton
class SeedSynchronizer @Inject constructor(
    private val repository: RecipeRepository,
    @ApplicationScope private val scope: CoroutineScope,
) {
    private val _failed = MutableStateFlow(false)
    val failed: StateFlow<Boolean> = _failed.asStateFlow()

    private val lock = Any()
    private var job: Job? = null

    fun ensureSynced() {
        synchronized(lock) {
            if (job?.isActive == true) return
            _failed.value = false
            job = scope.launch {
                runCatching { repository.syncPreloaded() }
                    .onFailure { _failed.value = true }
            }
        }
    }
}
