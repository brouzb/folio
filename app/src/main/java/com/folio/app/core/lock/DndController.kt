/**
 * Controls Android Do Not Disturb during guest sessions to suppress heads-up notification banners.
 * Persists prior DND filter and policy so the device is always restored safely, even after crashes.
 */
package com.folio.app.core.lock

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings

class DndController(context: Context) {

    private val appContext = context.applicationContext
    private val notificationManager =
        appContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
    private val prefs =
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun hasDndAccess(): Boolean {
        return try {
            notificationManager?.isNotificationPolicyAccessGranted == true
        } catch (_: Exception) {
            false
        }
    }

    fun createDndAccessIntent(fromActivity: Boolean = true): Intent {
        return Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS).apply {
            if (!fromActivity) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
    }

    fun enableGuestDnd(): Boolean {
        val nm = notificationManager ?: return false
        if (!hasDndAccess()) return false

        return try {
            val alreadyApplied = prefs.getBoolean(KEY_ACTIVE, false)
            if (!alreadyApplied) {
                val prevFilter = nm.currentInterruptionFilter
                val prevPolicy = nm.notificationPolicy
                val editor = prefs.edit()
                    .putBoolean(KEY_ACTIVE, true)
                    .putInt(KEY_PREV_FILTER, prevFilter)

                if (prevPolicy != null) {
                    editor
                        .putBoolean(KEY_HAS_PREV_POLICY, true)
                        .putInt(KEY_PREV_CATEGORIES, prevPolicy.priorityCategories)
                        .putInt(KEY_PREV_CALL_SENDERS, prevPolicy.priorityCallSenders)
                        .putInt(KEY_PREV_MSG_SENDERS, prevPolicy.priorityMessageSenders)
                        .putInt(KEY_PREV_VISUAL_EFFECTS, prevPolicy.suppressedVisualEffects)
                } else {
                    editor.putBoolean(KEY_HAS_PREV_POLICY, false)
                }
                editor.commit()
            }

            val currentPolicy = nm.notificationPolicy
            if (currentPolicy != null) {
                val extraSuppress = buildVisualSuppressionFlags()
                val strictPolicy = NotificationManager.Policy(
                    currentPolicy.priorityCategories,
                    currentPolicy.priorityCallSenders,
                    currentPolicy.priorityMessageSenders,
                    currentPolicy.suppressedVisualEffects or extraSuppress
                )
                try {
                    nm.setNotificationPolicy(strictPolicy)
                } catch (_: Exception) {
                    // Proceed with interruption filter even if OEM restricts policy edits
                }
            }

            nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_ALARMS)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun restoreIfApplied() {
        if (!prefs.getBoolean(KEY_ACTIVE, false)) return

        val prevFilter = prefs.getInt(KEY_PREV_FILTER, NotificationManager.INTERRUPTION_FILTER_ALL)
        val hasPrevPolicy = prefs.getBoolean(KEY_HAS_PREV_POLICY, false)
        val prevCategories = prefs.getInt(KEY_PREV_CATEGORIES, 0)
        val prevCallSenders = prefs.getInt(KEY_PREV_CALL_SENDERS, 0)
        val prevMsgSenders = prefs.getInt(KEY_PREV_MSG_SENDERS, 0)
        val prevVisualEffects = prefs.getInt(KEY_PREV_VISUAL_EFFECTS, 0)

        prefs.edit().clear().apply()

        val nm = notificationManager ?: return
        if (!hasDndAccess()) return

        try {
            if (hasPrevPolicy) {
                val restoredPolicy = NotificationManager.Policy(
                    prevCategories,
                    prevCallSenders,
                    prevMsgSenders,
                    prevVisualEffects
                )
                try {
                    nm.setNotificationPolicy(restoredPolicy)
                } catch (_: Exception) {
                    // Continue to restore interruption filter
                }
            }
            val safeFilter = if (prevFilter == NotificationManager.INTERRUPTION_FILTER_UNKNOWN) {
                NotificationManager.INTERRUPTION_FILTER_ALL
            } else {
                prevFilter
            }
            nm.setInterruptionFilter(safeFilter)
        } catch (_: Exception) {
            // Best-effort restore
        }
    }

    private fun buildVisualSuppressionFlags(): Int {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            NotificationManager.Policy.SUPPRESSED_EFFECT_PEEK or
                NotificationManager.Policy.SUPPRESSED_EFFECT_STATUS_BAR or
                NotificationManager.Policy.SUPPRESSED_EFFECT_FULL_SCREEN_INTENT
        } else {
            @Suppress("DEPRECATION")
            NotificationManager.Policy.SUPPRESSED_EFFECT_SCREEN_ON
        }
    }

    companion object {
        private const val PREFS_NAME = "folio_dnd_state"
        private const val KEY_ACTIVE = "dnd_active_by_folio"
        private const val KEY_PREV_FILTER = "prev_filter"
        private const val KEY_HAS_PREV_POLICY = "has_prev_policy"
        private const val KEY_PREV_CATEGORIES = "prev_categories"
        private const val KEY_PREV_CALL_SENDERS = "prev_call_senders"
        private const val KEY_PREV_MSG_SENDERS = "prev_msg_senders"
        private const val KEY_PREV_VISUAL_EFFECTS = "prev_visual_effects"
    }
}