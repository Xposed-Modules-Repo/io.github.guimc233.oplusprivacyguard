package io.github.oplusprivacyguard

/**
 * Shared preference keys used across both XposedService remote preferences and hooked targets.
 */
object PrefsKeys {
    const val GROUP_CONFIG = "config"
    const val KEY_MASTER_ENABLED = "master_enabled"
    const val KEY_VERBOSE_LOG = "verbose_log"

    const val UI_PREFS = "ui_prefs"
    const val KEY_THEME_MODE = "theme_mode"

    fun scopeKey(packageName: String): String = "scope_$packageName"
}
