/**
 * Coordinates in-memory guest session photo URIs without duplicating image files on disk.
 * Ensures all URI references and image memory caches are purged when a session ends.
 */
package com.folio.app.core.session

import android.content.Context
import android.net.Uri
import com.folio.app.core.storage.SessionStorage

class SessionManager(context: Context) {

    private val appContext = context.applicationContext

    fun setSessionUris(uris: List<Uri>) {
        SessionManager.setSessionUris(uris)
    }

    fun getSessionUris(): List<Uri> {
        return SessionManager.getSessionUris()
    }

    fun hasSessionImages(): Boolean {
        return activeUris.isNotEmpty()
    }

    fun cleanStaleSession() {
        clearSession(appContext)
    }

    companion object {
        @Volatile
        private var activeUris: List<Uri> = emptyList()

        fun setSessionUris(uris: List<Uri>) {
            activeUris = uris.toList()
        }

        fun getSessionUris(): List<Uri> {
            return activeUris
        }

        fun clearSession(context: Context) {
            activeUris = emptyList()
            SessionStorage.wipeSession(context.applicationContext, clearMemoryCache = true)
        }
    }
}