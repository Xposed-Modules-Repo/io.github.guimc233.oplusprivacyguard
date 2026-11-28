package io.github.guimc233.oplusprivacyguard

/**
 * Shared preference keys used across both XposedService remote preferences and hooked targets.
 */
object PrefsKeys {
    const val GROUP_CONFIG = "config"
    const val KEY_MASTER_ENABLED = "master_enabled"
    const val KEY_VERBOSE_LOG = "verbose_log"

    const val DEFAULT_MASTER_ENABLED = true
    const val DEFAULT_VERBOSE_LOG = false

    const val UI_PREFS = "ui_prefs"
    const val KEY_THEME_MODE = "theme_mode"
    const val KEY_UI_STYLE = "ui_style"

    fun scopeKey(packageName: String): String = "scope_$packageName"
}
