@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
)

package io.github.guimc233.oplusprivacyguard.ui.md3e

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Shapes
import androidx.compose.material3.ShortNavigationBar
import androidx.compose.material3.ShortNavigationBarItem
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.expressiveLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.guimc233.oplusprivacyguard.ui.state.AppUiState
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Blocklist
import top.yukonga.miuix.kmp.icon.extended.Home
import top.yukonga.miuix.kmp.icon.extended.Settings

@Composable
fun Md3ExpressiveScreen(ui: AppUiState) {
    val context = LocalContext.current
    val systemDark = isSystemInDarkTheme()
    val colorScheme = remember(ui.themeMode, systemDark, context) {
        when (ui.themeMode) {
            1 -> expressiveLightColorScheme()
            2 -> darkColorScheme()
            else -> if (systemDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
    }

    val shapes = remember {
        Shapes(
            extraSmall = RoundedCornerShape(8.dp),
            small = RoundedCornerShape(14.dp),
            medium = RoundedCornerShape(20.dp),
            large = RoundedCornerShape(24.dp),
            extraLarge = RoundedCornerShape(28.dp),
        )
    }

    MaterialExpressiveTheme(
        colorScheme = colorScheme,
        motionScheme = MotionScheme.expressive(),
        shapes = shapes,
    ) {
        val coroutineScope = rememberCoroutineScope()
        val snackbarHostState = remember { SnackbarHostState() }
        val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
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
                pagerState.animateScrollToPage(page)
            }
        }

        Scaffold(
            topBar = {
                LargeFlexibleTopAppBar(
                    title = {
                        Text(
                            text = "OplusPrivacyGuard",
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    subtitle = {
                        Text(
                            text = ui.statusTitle,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                    ),
                    scrollBehavior = scrollBehavior,
                )
            },
            bottomBar = {
                ShortNavigationBar {
                    val selectedTab = pagerState.currentPage
                    ShortNavigationBarItem(
                        selected = selectedTab == 0,
                        onClick = { animateToTab(0) },
                        icon = { Icon(MiuixIcons.Home, contentDescription = null) },
                        label = { Text("状态") },
                    )
                    ShortNavigationBarItem(
                        selected = selectedTab == 1,
                        onClick = { animateToTab(1) },
                        icon = { Icon(MiuixIcons.Blocklist, contentDescription = null) },
                        label = { Text("作用域") },
                    )
                    ShortNavigationBarItem(
                        selected = selectedTab == 2,
                        onClick = { animateToTab(2) },
                        icon = { Icon(MiuixIcons.Settings, contentDescription = null) },
                        label = { Text("设置") },
                    )
                }
            },
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        ) { paddingValues ->
            HorizontalPager(
                state = pagerState,
                beyondViewportPageCount = 1,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
            ) { page ->
                when (page) {
                    0 -> Md3StatusTab(
                        ui = ui,
                        scrollBehavior = scrollBehavior,
                        onOpenScopesTab = { animateToTab(1) },
                        onOpenSettingsTab = { animateToTab(2) },
                    )
                    1 -> Md3ScopesTab(
                        ui = ui,
                        scrollBehavior = scrollBehavior,
                    )
                    else -> Md3SettingsTab(
                        ui = ui,
                        scrollBehavior = scrollBehavior,
                    )
                }
            }

            Md3RestartScopesDialog(ui = ui)
            Md3ResetHitsDialog(ui = ui)
        }
    }
}
