/**
 * Data structures representing user preferences and configurable security options for Folio.
 * Encapsulates theme selection, timer duration, screenshot blocking, DND shield, and overlay settings.
 */
package com.folio.app.data

enum class ThemePreference {
    DARK,
    LIGHT,
    SYSTEM
}

data class AppSettings(
    val themePreference: ThemePreference = ThemePreference.DARK,
    val sessionDurationMinutes: Int = 10,
    val keepScreenOn: Boolean = true,
    val blockScreenshots: Boolean = true,
    val hideNotifications: Boolean = true,
    val showRemainingTime: Boolean = true,
    val hasCustomPin: Boolean = false
)