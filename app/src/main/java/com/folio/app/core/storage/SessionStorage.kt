/**
 * Manages the isolated file storage directory for guest photo sessions.
 * Provides safe creation, retrieval, and complete wiping of temporary files and image caches.
 */
package com.folio.app.core.storage

import android.content.Context
import coil.imageLoader
import java.io.File

object SessionStorage {

    private const val SESSION_DIR_NAME = "session"
    private const val LEGACY_IMAGE_CACHE_DIR = "image_cache"

    fun getSessionDirectory(context: Context): File {
        val dir = File(context.applicationContext.filesDir, SESSION_DIR_NAME)
        if (!dir.exists()) {
            dir.mkdirs()
        }
        return dir
    }

    fun getSessionImages(context: Context): List<File> {
        val dir = File(context.applicationContext.filesDir, SESSION_DIR_NAME)
        if (!dir.exists()) return emptyList()
        val files = dir.listFiles { file ->
            file.isFile && file.length() > 0L && (
                file.extension.equals("jpg", ignoreCase = true) ||
                    file.extension.equals("jpeg", ignoreCase = true) ||
                    file.extension.equals("png", ignoreCase = true) ||
                    file.extension.equals("webp", ignoreCase = true)
                )
        } ?: emptyArray()
        return files.sortedBy { it.name }
    }

    fun hasActiveSession(context: Context): Boolean {
        return getSessionImages(context).isNotEmpty()
    }

    fun wipeSession(context: Context, clearMemoryCache: Boolean = true): Boolean {
        val appContext = context.applicationContext
        var allDeleted = true

        val sessionDir = File(appContext.filesDir, SESSION_DIR_NAME)
        if (sessionDir.exists()) {
            val files = sessionDir.listFiles()
            if (files != null) {
                for (file in files) {
                    if (!file.deleteRecursively()) {
                        allDeleted = false
                    }
                }
            }
        }

        // Purge any legacy Coil disk cache directory if present
        val legacyCacheDir = File(appContext.cacheDir, LEGACY_IMAGE_CACHE_DIR)
        if (legacyCacheDir.exists()) {
            legacyCacheDir.deleteRecursively()
        }

        if (clearMemoryCache) {
            try {
                appContext.imageLoader.memoryCache?.clear()
            } catch (_: Exception) {
                // Ignore if ImageLoader is unavailable
            }
        }

        return allDeleted
    }
}