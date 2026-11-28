package io.github.guimc233.oplusprivacyguard

import android.content.res.Configuration
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.view.WindowInsetsControllerCompat
import io.github.guimc233.oplusprivacyguard.ui.MainScreen
import io.github.guimc233.oplusprivacyguard.ui.state.UiStyle
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * Launcher activity hosting the multi-theme Compose UI.
 */
class MainActivity : ComponentActivity() {

    private val resumeTickFlow = MutableStateFlow(0)
    private var themeModeState = THEME_SYSTEM
    private var uiStyleState = UiStyle.MIUIX.id
    private var lastEdgeToEdgeKey = Int.MIN_VALUE

    override fun onCreate(savedInstanceState: Bundle?) {
        val uiPrefs = getSharedPreferences(PrefsKeys.UI_PREFS, MODE_PRIVATE)
        themeModeState = savedInstanceState?.getInt(KEY_THEME_MODE)
            ?: uiPrefs.getInt(PrefsKeys.KEY_THEME_MODE, THEME_SYSTEM)
        uiStyleState = savedInstanceState?.getInt(KEY_UI_STYLE)
            ?: uiPrefs.getInt(PrefsKeys.KEY_UI_STYLE, UiStyle.MIUIX.id)

        super.onCreate(savedInstanceState)
        updateEdgeToEdge(themeModeState, uiStyleState)

        setContent {
            val service by App.serviceFlow.collectAsState()
            val hitStats by HitCountStore.statsFlow.collectAsState()
            val shizukuStatus by ShizukuHelper.statusFlow.collectAsState()
            val resumeTick by resumeTickFlow.collectAsState()
            var themeMode by remember { mutableIntStateOf(themeModeState) }
            var uiStyleId by remember { mutableIntStateOf(uiStyleState) }

            LaunchedEffect(themeMode, uiStyleId) {
                if (themeModeState != themeMode) {
                    themeModeState = themeMode
                    uiPrefs.edit().putInt(PrefsKeys.KEY_THEME_MODE, themeMode).apply()
                }
                if (uiStyleState != uiStyleId) {
                    uiStyleState = uiStyleId
                    uiPrefs.edit().putInt(PrefsKeys.KEY_UI_STYLE, uiStyleId).apply()
                }
                updateEdgeToEdge(themeMode, uiStyleId)
            }

            MainScreen(
                service = service,
                hitStats = hitStats,
                shizukuStatus = shizukuStatus,
                uiStyle = UiStyle.fromId(uiStyleId),
                themeMode = themeMode,
                resumeTick = resumeTick,
                onUiStyleChange = { uiStyleId = it.id },
                onThemeModeChange = { themeMode = it },
            )
        }
    }

    override fun onResume() {
        super.onResume()
        updateEdgeToEdge(themeModeState, uiStyleState)
        ShizukuHelper.refreshStatus()
        HitCountStore.reload(this)
        resumeTickFlow.value++
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            updateEdgeToEdge(themeModeState, uiStyleState)
        }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        updateEdgeToEdge(themeModeState, uiStyleState)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(KEY_THEME_MODE, themeModeState)
        outState.putInt(KEY_UI_STYLE, uiStyleState)
    }

    private fun updateEdgeToEdge(mode: Int, uiStyleId: Int) {
        val forceLight = uiStyleId == UiStyle.KAWAII_MINIMAL.id
        val systemDark = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        val isDark = if (forceLight) {
            false
        } else {
            when (mode) {
                THEME_DARK -> true
                THEME_LIGHT -> false
                else -> systemDark
            }
        }
        val effectiveMode = if (forceLight) THEME_LIGHT else mode
        val key = (effectiveMode shl 1) or if (systemDark) 1 else 0
        if (lastEdgeToEdgeKey != key) {
            lastEdgeToEdgeKey = key
            enableEdgeToEdge(
                statusBarStyle = systemBarStyle(effectiveMode),
                navigationBarStyle = systemBarStyle(effectiveMode),
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                window.isNavigationBarContrastEnforced = false
            }
        }
        enforceSystemBarsAppearance(isDark)
        window.decorView.post { enforceSystemBarsAppearance(isDark) }
    }

    private fun systemBarStyle(mode: Int): SystemBarStyle = when (mode) {
        THEME_LIGHT -> SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        THEME_DARK -> SystemBarStyle.dark(Color.TRANSPARENT)
        else -> SystemBarStyle.auto(
            lightScrim = Color.TRANSPARENT,
            darkScrim = Color.TRANSPARENT,
            detectDarkMode = { res ->
                (res.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
                    Configuration.UI_MODE_NIGHT_YES
            },
        )
    }

    private fun enforceSystemBarsAppearance(isDark: Boolean) {
        WindowInsetsControllerCompat(window, window.decorView).apply {
            isAppearanceLightStatusBars = !isDark
            isAppearanceLightNavigationBars = !isDark
        }
    }

    companion object {
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_UI_STYLE = "ui_style"
        const val THEME_SYSTEM = 0
        const val THEME_LIGHT = 1
        const val THEME_DARK = 2
        const val THEME_MONET = 3
    }
}
