package io.github.guimc233.oplusprivacyguard.ui

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import io.github.libxposed.service.XposedService
import io.github.guimc233.oplusprivacyguard.HitStats
import io.github.guimc233.oplusprivacyguard.ShizukuStatus
import io.github.guimc233.oplusprivacyguard.ui.kawaii.KawaiiMinimalScreen
import io.github.guimc233.oplusprivacyguard.ui.md3e.Md3ExpressiveScreen
import io.github.guimc233.oplusprivacyguard.ui.miuix.MiuixScreen
import io.github.guimc233.oplusprivacyguard.ui.state.UiStyle
import io.github.guimc233.oplusprivacyguard.ui.state.rememberAppUiState

@Composable
fun MainScreen(
    service: XposedService?,
    hitStats: HitStats,
    shizukuStatus: ShizukuStatus,
    uiStyle: UiStyle,
    themeMode: Int,
    resumeTick: Int,
    onUiStyleChange: (UiStyle) -> Unit,
    onThemeModeChange: (Int) -> Unit,
) {
    val ui = rememberAppUiState(
        service = service,
        hitStats = hitStats,
        shizukuStatus = shizukuStatus,
        uiStyle = uiStyle,
        themeMode = themeMode,
        resumeTick = resumeTick,
        onUiStyleChange = onUiStyleChange,
        onThemeModeChange = onThemeModeChange,
    )

    Crossfade(
        targetState = uiStyle,
        animationSpec = tween(durationMillis = 220),
        label = "uiStyleCrossfade",
    ) { style ->
        when (style) {
            UiStyle.MIUIX -> MiuixScreen(ui = ui)
            UiStyle.MD3_EXPRESSIVE -> Md3ExpressiveScreen(ui = ui)
            UiStyle.KAWAII_MINIMAL -> KawaiiMinimalScreen(ui = ui)
        }
    }
}
