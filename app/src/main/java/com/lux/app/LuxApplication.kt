package com.lux.app

import android.app.Application
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.memory.MemoryCache
import com.lux.app.core.locale.AppLocaleState
import com.lux.app.core.locale.LuxLocaleState
import com.lux.app.core.locale.LuxStrings
import com.lux.app.data.repository.SeedSynchronizer
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class LuxApplication : Application(), SingletonImageLoader.Factory {

    @Inject
    lateinit var seedSynchronizer: SeedSynchronizer

    override fun onCreate() {
        super.onCreate()
        LuxStrings.init(this)
        LuxLocaleState.language = AppLocaleState.language(this)
        seedSynchronizer.ensureSynced()
    }

    /**
     * Coil decodes every image at the size it is drawn (hardware bitmaps on API 26+), so cards
     * and the recipe page do not hold full-size bitmaps. The memory cache is kept a little below
     * Coil's default share of the heap to leave room for the recipe list on low-RAM phones.
     */
    override fun newImageLoader(context: PlatformContext): ImageLoader =
        ImageLoader.Builder(context)
            .memoryCache {
                MemoryCache.Builder()
                    .maxSizePercent(context, MEMORY_CACHE_PERCENT)
                    .build()
            }
            .build()

    private companion object {
        const val MEMORY_CACHE_PERCENT = 0.20
    }
}
