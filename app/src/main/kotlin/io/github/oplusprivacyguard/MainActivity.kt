package io.github.oplusprivacyguard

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
import io.github.oplusprivacyguard.ui.MainScreen
import kotlinx.coroutines.flow.MutableStateFlow
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemeController

/**
 * Launcher activity hosting the Miuix Compose UI.
 */
class MainActivity : ComponentActivity() {

    private val resumeTickFlow = MutableStateFlow(0)
    private var themeModeState = THEME_SYSTEM
    private var lastEdgeToEdgeKey = Int.MIN_VALUE

    override fun onCreate(savedInstanceState: Bundle?) {
        val uiPrefs = getSharedPreferences(PrefsKeys.UI_PREFS, MODE_PRIVATE)
        themeModeState = savedInstanceState?.getInt(KEY_THEME_MODE)
            ?: uiPrefs.getInt(PrefsKeys.KEY_THEME_MODE, THEME_SYSTEM)

        super.onCreate(savedInstanceState)
        updateEdgeToEdge(themeModeState)

        setContent {
            val service by App.serviceFlow.collectAsState()
            val hitStats by HitCountStore.statsFlow.collectAsState()
            val shizukuStatus by ShizukuHelper.statusFlow.collectAsState()
            val resumeTick by resumeTickFlow.collectAsState()
            var themeMode by remember { mutableIntStateOf(themeModeState) }

            val controller = remember(themeMode) {
                ThemeController(colorSchemeMode = mapColorSchemeMode(themeMode))
            }

            LaunchedEffect(themeMode) {
                if (themeModeState != themeMode) {
                    themeModeState = themeMode
                    uiPrefs.edit().putInt(PrefsKeys.KEY_THEME_MODE, themeMode).apply()
                    updateEdgeToEdge(themeMode)
                }
            }

            MiuixTheme(controller = controller) {
                MainScreen(
                    service = service,
                    hitStats = hitStats,
                    shizukuStatus = shizukuStatus,
                    themeMode = themeMode,
                    resumeTick = resumeTick,
                    onThemeModeChange = { themeMode = it },
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        updateEdgeToEdge(themeModeState)
        ShizukuHelper.refreshStatus()
        HitCountStore.reload(this)
        resumeTickFlow.value++
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            updateEdgeToEdge(themeModeState)
        }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        updateEdgeToEdge(themeModeState)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(KEY_THEME_MODE, themeModeState)
    }

    private fun updateEdgeToEdge(mode: Int) {
        val systemDark = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        val isDark = when (mode) {
            THEME_DARK -> true
            THEME_LIGHT -> false
            else -> systemDark
        }
        val key = (mode shl 1) or if (systemDark) 1 else 0
        if (lastEdgeToEdgeKey != key) {
            lastEdgeToEdgeKey = key
            enableEdgeToEdge(
                statusBarStyle = systemBarStyle(mode),
                navigationBarStyle = systemBarStyle(mode),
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

    private fun mapColorSchemeMode(mode: Int): ColorSchemeMode = when (mode) {
        THEME_LIGHT -> ColorSchemeMode.Light
        THEME_DARK -> ColorSchemeMode.Dark
        THEME_MONET -> ColorSchemeMode.MonetSystem
        else -> ColorSchemeMode.System
    }

    companion object {
        private const val KEY_THEME_MODE = "theme_mode"
        const val THEME_SYSTEM = 0
        const val THEME_LIGHT = 1
        const val THEME_DARK = 2
        const val THEME_MONET = 3
    }
}
