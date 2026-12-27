/**
 * Application class for Folio.
 * Configures Coil for low-RAM privacy (no disk cache, RGB_565), purges stale sessions, and restores DND.
 */
package com.folio.app

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.memory.MemoryCache
import coil.request.CachePolicy
import com.folio.app.core.lock.DndController
import com.folio.app.core.storage.SessionStorage

class FolioApp : Application(), ImageLoaderFactory {

    override fun onCreate() {
        super.onCreate()
        // Restore DND and purge any stale session left over from unexpected process termination
        DndController(this).restoreIfApplied()
        SessionStorage.wipeSession(this, clearMemoryCache = false)
    }

    override fun newImageLoader(): ImageLoader {
        return ImageLoader.Builder(this)
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.15)
                    .build()
            }
            .diskCache { null }
            .diskCachePolicy(CachePolicy.DISABLED)
            .networkCachePolicy(CachePolicy.DISABLED)
            .allowRgb565(true)
            .respectCacheHeaders(false)
            .build()
    }
}