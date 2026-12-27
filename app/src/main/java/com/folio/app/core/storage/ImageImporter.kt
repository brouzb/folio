/**
 * Zero-copy URI extractor for shared images arriving via ACTION_SEND / ACTION_SEND_MULTIPLE.
 * Validates content:// URIs and builds ClipData to forward temporary read grants without copying files.
 */
package com.folio.app.core.storage

import android.content.ClipData
import android.content.ClipDescription
import android.content.ContentResolver
import android.content.Intent
import android.net.Uri
import android.os.Build

object ImageImporter {

    fun extractUrisFromIntent(intent: Intent): List<Uri> {
        val action = intent.action
        if (action != null &&
            action != Intent.ACTION_SEND &&
            action != Intent.ACTION_SEND_MULTIPLE
        ) {
            return emptyList()
        }

        val uris = LinkedHashSet<Uri>()

        // 1. ClipData (modern Android share sheets & internal forwarding)
        val clipData = intent.clipData
        if (clipData != null) {
            for (i in 0 until clipData.itemCount) {
                clipData.getItemAt(i)?.uri?.takeIf(::isAllowedUri)?.let { uris.add(it) }
            }
        }

        // 2. EXTRA_STREAM (multiple or single)
        if (uris.isEmpty()) {
            when (action) {
                Intent.ACTION_SEND_MULTIPLE -> {
                    val streamList = try {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM, Uri::class.java)
                        } else {
                            @Suppress("DEPRECATION")
                            intent.getParcelableArrayListExtra<Uri>(Intent.EXTRA_STREAM)
                        }
                    } catch (_: Exception) {
                        null
                    }
                    streamList?.forEach { uri ->
                        if (isAllowedUri(uri)) uris.add(uri)
                    }
                }
                Intent.ACTION_SEND -> {
                    val singleUri = try {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
                        } else {
                            @Suppress("DEPRECATION")
                            intent.getParcelableExtra<Uri>(Intent.EXTRA_STREAM)
                        }
                    } catch (_: Exception) {
                        null
                    }
                    singleUri?.takeIf(::isAllowedUri)?.let { uris.add(it) }
                }
            }
        }

        // 3. Fallback to intent.data
        if (uris.isEmpty()) {
            intent.data?.takeIf(::isAllowedUri)?.let { uris.add(it) }
        }

        return uris.toList()
    }

    /**
     * Builds a ClipData containing all shared URIs so FLAG_GRANT_READ_URI_PERMISSION
     * propagates cleanly from ShareReceiverActivity to GalleryActivity with zero disk copies.
     */
    fun buildShareClipData(uris: List<Uri>): ClipData? {
        if (uris.isEmpty()) return null
        val description = ClipDescription("shared_photos", arrayOf("image/*"))
        val clipData = ClipData(description, ClipData.Item(uris.first()))
        for (i in 1 until uris.size) {
            clipData.addItem(ClipData.Item(uris[i]))
        }
        return clipData
    }

    private fun isAllowedUri(uri: Uri): Boolean {
        return uri.scheme.equals(ContentResolver.SCHEME_CONTENT, ignoreCase = true)
    }
}