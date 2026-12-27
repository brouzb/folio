/**
 * Translucent entry point receiving shared photos via ACTION_SEND or ACTION_SEND_MULTIPLE.
 * Extracts validated content:// URIs with zero disk copies and forwards read grants to GalleryActivity.
 */
package com.folio.app

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import com.folio.app.core.session.SessionManager
import com.folio.app.core.storage.ImageImporter

class ShareReceiverActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val uris = ImageImporter.extractUrisFromIntent(intent)
        if (uris.isEmpty()) {
            Toast.makeText(this, R.string.no_photos_received, Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        SessionManager.setSessionUris(uris)

        val galleryIntent = Intent(this, GalleryActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
            clipData = ImageImporter.buildShareClipData(uris)
        }

        try {
            startActivity(galleryIntent)
        } catch (_: Exception) {
            // Fallback without ClipData if Binder transaction limit is exceeded on very large shares
            try {
                val fallbackIntent = Intent(this, GalleryActivity::class.java).apply {
                    addFlags(
                        Intent.FLAG_ACTIVITY_NEW_TASK or
                            Intent.FLAG_ACTIVITY_CLEAR_TOP or
                            Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                }
                startActivity(fallbackIntent)
            } catch (_: Exception) {
                SessionManager.clearSession(this)
                Toast.makeText(this, R.string.no_photos_received, Toast.LENGTH_SHORT).show()
            }
        }

        finish()
    }
}