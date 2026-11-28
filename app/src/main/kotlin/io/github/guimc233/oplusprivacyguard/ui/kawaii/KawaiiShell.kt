package io.github.guimc233.oplusprivacyguard.ui.kawaii

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.guimc233.oplusprivacyguard.ui.state.AppUiState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Blocklist
import top.yukonga.miuix.kmp.icon.extended.Home
import top.yukonga.miuix.kmp.icon.extended.Settings

@Composable
fun KawaiiMinimalScreen(ui: AppUiState) {
    val coroutineScope = rememberCoroutineScope()
    val pagerState = rememberPagerState(initialPage = ui.currentPage, pageCount = { 3 })
    var toastText by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(pagerState.currentPage) {
        ui.currentPage = pagerState.currentPage
    }

    LaunchedEffect(ui.pendingMessage) {
        ui.pendingMessage?.let { (_, msg) ->
            toastText = msg
            delay(2300L)
            if (toastText == msg) {
                toastText = null
            }
        }
    }

    fun animateToTab(page: Int) {
        ui.performClickHaptic()
        coroutineScope.launch {
            pagerState.animateScrollToPage(
                page = page,
                animationSpec = spring(dampingRatio = 0.72f, stiffness = 360f),
            )
        }
    }

    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(KawaiiTokens.WarmWhite),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = statusBarTop),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 14.dp),
            ) {
                Text(
                    text = "OplusPrivacyGuard",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = KawaiiTokens.StoneText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                KawaiiPastelChip(
                    text = "可爱极简",
                    containerColor = KawaiiTokens.PinkWash,
                    contentColor = KawaiiTokens.DeepPinkText,
                )
            }

            HorizontalPager(
                state = pagerState,
                beyondViewportPageCount = 1,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) { page ->
                val listBottomPad = navBarBottom + 88.dp
                when (page) {
                    0 -> KawaiiStatusTab(
                        ui = ui,
                        bottomPadding = listBottomPad,
                        onOpenScopesTab = { animateToTab(1) },
                        onOpenSettingsTab = { animateToTab(2) },
                    )
                    1 -> KawaiiScopesTab(
                        ui = ui,
                        bottomPadding = listBottomPad,
                    )
                    else -> KawaiiSettingsTab(
                        ui = ui,
                        bottomPadding = listBottomPad,
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = toastText != null,
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut() + slideOutVertically { it / 2 },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = navBarBottom + 86.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = KawaiiTokens.PureWhite,
                border = BorderStroke(1.dp, KawaiiTokens.PinkBorder),
                shadowElevation = 6.dp,
            ) {
                Text(
                    text = toastText.orEmpty(),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = KawaiiTokens.StoneText,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                )
            }
        }

        Surface(
            shape = CircleShape,
            color = KawaiiTokens.PureWhite,
            border = BorderStroke(1.dp, KawaiiTokens.PinkBorder),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 24.dp, vertical = navBarBottom + 12.dp)
                .shadow(
                    elevation = 10.dp,
                    shape = CircleShape,
                    ambientColor = KawaiiTokens.PinkShadow,
                    spotColor = KawaiiTokens.PinkShadow,
                ),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            ) {
                val items = listOf(
                    Triple(0, "状态", MiuixIcons.Home),
                    Triple(1, "作用域", MiuixIcons.Blocklist),
                    Triple(2, "设置", MiuixIcons.Settings),
                )
                items.forEach { (index, label, icon) ->
                    val selected = pagerState.currentPage == index
                    val bg by animateColorAsState(
                        targetValue = if (selected) KawaiiTokens.Pink else Color.Transparent,
                        animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
                        label = "navPillBg",
                    )
                    val fg by animateColorAsState(
                        targetValue = if (selected) KawaiiTokens.PureWhite else KawaiiTokens.MutedStone,
                        label = "navPillFg",
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(bg)
                            .clickable { animateToTab(index) }
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = label,
                            tint = fg,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = label,
                            fontSize = 13.5.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = fg,
                        )
                    }
                }
            }
        }

        KawaiiRestartScopesDialog(ui = ui)
        KawaiiResetHitsDialog(ui = ui)
    }
}
