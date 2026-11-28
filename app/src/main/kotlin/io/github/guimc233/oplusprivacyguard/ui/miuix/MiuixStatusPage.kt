package io.github.guimc233.oplusprivacyguard.ui.miuix

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.guimc233.oplusprivacyguard.R
import io.github.guimc233.oplusprivacyguard.ui.state.AppUiState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.PullToRefresh
import top.yukonga.miuix.kmp.basic.RefreshState
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.rememberPullToRefreshState
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType

@Composable
internal fun MiuixStatusTab(
    ui: AppUiState,
    paddingValues: PaddingValues,
    scrollBehavior: ScrollBehavior,
    onOpenScopesTab: () -> Unit,
    onOpenSettingsTab: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()
    var isRefreshing by remember { mutableStateOf(false) }
    val pullToRefreshState = rememberPullToRefreshState()

    LaunchedEffect(pullToRefreshState.refreshState) {
        if (pullToRefreshState.refreshState == RefreshState.ThresholdReached) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    PullToRefresh(
        isRefreshing = isRefreshing,
        onRefresh = {
            isRefreshing = true
            coroutineScope.launch {
                ui.refreshAllState()
                delay(400L)
                isRefreshing = false
            }
        },
        pullToRefreshState = pullToRefreshState,
        topAppBarScrollBehavior = scrollBehavior,
        contentPadding = paddingValues,
        refreshTexts = listOf("下拉刷新", "松开刷新", "正在刷新", "已刷新"),
    ) {
        LazyColumn(
            contentPadding = PaddingValues(
                top = paddingValues.calculateTopPadding() + 8.dp,
                bottom = paddingValues.calculateBottomPadding() + 16.dp,
                start = 12.dp,
                end = 12.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            item {
                MiuixActivationCard(
                    ui = ui,
                    onOpenSettingsTab = onOpenSettingsTab,
                )
            }

            item {
                Card {
                    ArrowPreference(
                        title = "作用域",
                        summary = ui.scopesSummaryLine,
                        onClick = { ui.openScopesOrRequestMissing(onOpenScopesTab) },
                    )
                    HorizontalDivider()
                    ArrowPreference(
                        title = "重启作用域",
                        summary = ui.shizukuSummaryLine,
                        onClick = { ui.triggerShizukuAction() },
                    )
                }
            }

            item {
                MiuixSectionTitle(text = "环境信息")
                MiuixEnvironmentInfoCard(ui = ui)
            }
        }
    }
}

@Composable
private fun MiuixActivationCard(
    ui: AppUiState,
    onOpenSettingsTab: () -> Unit,
) {
    val isDark = MiuixTheme.colorScheme.background.luminance() < 0.5f
    val targetContainerColor = when {
        ui.service == null -> if (isDark) Color(0xFF341414) else Color(0xFFFFE5E3)
        ui.needsScopeFix || ui.isPaused -> if (isDark) Color(0xFF36290E) else Color(0xFFFFF3D6)
        else -> if (isDark) Color(0xFF17351F) else Color(0xFFDFFAE4)
    }
    val targetIconColor = when {
        ui.service == null -> Color(0xFFFF5A52).copy(alpha = 0.78f)
        ui.needsScopeFix || ui.isPaused -> Color(0xFFF59E0B).copy(alpha = 0.80f)
        else -> Color(0xFF36D167).copy(alpha = 0.78f)
    }
    val containerColor by animateColorAsState(
        targetValue = targetContainerColor,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "miuixActivationBg",
    )
    val iconColor by animateColorAsState(
        targetValue = targetIconColor,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "miuixActivationIcon",
    )
    val textColor = MiuixTheme.colorScheme.onSurface
    val iconRes = when {
        ui.service == null -> R.drawable.ic_status_inactive
        ui.needsScopeFix || ui.isPaused -> R.drawable.ic_status_warning
        else -> R.drawable.ic_status_active
    }
    val clickAction: (() -> Unit)? = when {
        ui.needsScopeFix -> ({ ui.requestMissingScopes() })
        ui.isPaused -> onOpenSettingsTab
        else -> null
    }
    val filterLine = ui.statusFilterCountLine
    val cardHeight = if (filterLine != null) 112.dp else 92.dp

    Card(
        modifier = Modifier.fillMaxWidth(),
        insideMargin = PaddingValues(0.dp),
        colors = CardDefaults.defaultColors(
            color = containerColor,
            contentColor = textColor,
        ),
        pressFeedbackType = if (clickAction != null) PressFeedbackType.Sink else PressFeedbackType.None,
        showIndication = clickAction != null,
        onClick = clickAction,
        onLongPress = if (ui.hasAnyHits) ({ ui.showResetHitsDialog = true }) else null,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(cardHeight)
                .clipToBounds(),
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = iconColor,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 24.dp, y = 20.dp)
                    .size(108.dp),
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = ui.statusTitle,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = textColor,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = ui.statusSubtitle,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = textColor.copy(alpha = 0.80f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (filterLine != null) {
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = filterLine,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = textColor.copy(alpha = 0.72f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun MiuixEnvironmentInfoCard(ui: AppUiState) {
    val rows = ui.environmentRows
    Card(
        modifier = Modifier.fillMaxWidth(),
        insideMargin = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
    ) {
        rows.forEachIndexed { idx, (k, v) ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = k,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = MiuixTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = v,
                    fontSize = 13.sp,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (idx != rows.lastIndex) {
                HorizontalDivider()
            }
        }
    }
}
