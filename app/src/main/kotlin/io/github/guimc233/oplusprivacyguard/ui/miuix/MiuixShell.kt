package io.github.guimc233.oplusprivacyguard.ui.miuix

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import io.github.guimc233.oplusprivacyguard.ui.state.AppUiState
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.NavigationBar
import top.yukonga.miuix.kmp.basic.NavigationBarItem
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SnackbarHost
import top.yukonga.miuix.kmp.basic.SnackbarHostState
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.basic.rememberTopAppBarState
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Blocklist
import top.yukonga.miuix.kmp.icon.extended.Home
import top.yukonga.miuix.kmp.icon.extended.Settings
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemeController
import kotlin.math.absoluteValue

@Composable
fun MiuixScreen(ui: AppUiState) {
    val controller = remember(ui.themeMode) {
        val mode = when (ui.themeMode) {
            1 -> ColorSchemeMode.Light
            2 -> ColorSchemeMode.Dark
            3 -> ColorSchemeMode.MonetSystem
            else -> ColorSchemeMode.System
        }
        ThemeController(colorSchemeMode = mode)
    }

    MiuixTheme(controller = controller) {
        val coroutineScope = rememberCoroutineScope()
        val snackbarHostState = remember { SnackbarHostState() }
        val scrollBehavior = MiuixScrollBehavior(rememberTopAppBarState())
        val pagerState = rememberPagerState(initialPage = ui.currentPage, pageCount = { 3 })

        LaunchedEffect(pagerState.currentPage) {
            ui.currentPage = pagerState.currentPage
        }

        LaunchedEffect(ui.pendingMessage) {
            ui.pendingMessage?.let { (_, msg) ->
                snackbarHostState.showSnackbar(msg)
            }
        }

        fun animateToTab(page: Int) {
            ui.performClickHaptic()
            coroutineScope.launch {
                pagerState.animateScrollToPage(
                    page = page,
                    animationSpec = spring(
                        dampingRatio = 0.85f,
                        stiffness = Spring.StiffnessMediumLow,
                    ),
                )
            }
        }

        Scaffold(
            topBar = {
                TopAppBar(
                    title = "OplusPrivacyGuard",
                    scrollBehavior = scrollBehavior,
                )
            },
            bottomBar = {
                NavigationBar {
                    val selectedTab = pagerState.currentPage
                    NavigationBarItem(
                        selected = selectedTab == 0,
                        onClick = { animateToTab(0) },
                        icon = MiuixIcons.Home,
                        label = "状态",
                    )
                    NavigationBarItem(
                        selected = selectedTab == 1,
                        onClick = { animateToTab(1) },
                        icon = MiuixIcons.Blocklist,
                        label = "作用域",
                    )
                    NavigationBarItem(
                        selected = selectedTab == 2,
                        onClick = { animateToTab(2) },
                        icon = MiuixIcons.Settings,
                        label = "设置",
                    )
                }
            },
            snackbarHost = { SnackbarHost(state = snackbarHostState) },
        ) { paddingValues ->
            HorizontalPager(
                state = pagerState,
                beyondViewportPageCount = 1,
                modifier = Modifier.fillMaxSize(),
            ) { page ->
                val pageModifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val pageOffset = (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
                        val absOffset = pageOffset.absoluteValue.coerceIn(0f, 1f)
                        alpha = 1f - absOffset * 0.22f
                        val scale = 1f - absOffset * 0.03f
                        scaleX = scale
                        scaleY = scale
                    }

                Box(modifier = pageModifier) {
                    when (page) {
                        0 -> MiuixStatusTab(
                            ui = ui,
                            paddingValues = paddingValues,
                            scrollBehavior = scrollBehavior,
                            onOpenScopesTab = { animateToTab(1) },
                            onOpenSettingsTab = { animateToTab(2) },
                        )
                        1 -> MiuixScopesTab(
                            ui = ui,
                            paddingValues = paddingValues,
                            scrollBehavior = scrollBehavior,
                        )
                        else -> MiuixSettingsTab(
                            ui = ui,
                            paddingValues = paddingValues,
                            scrollBehavior = scrollBehavior,
                        )
                    }
                }
            }

            MiuixRestartScopesDialog(ui = ui)
            MiuixResetHitsDialog(ui = ui)
        }
    }
}
