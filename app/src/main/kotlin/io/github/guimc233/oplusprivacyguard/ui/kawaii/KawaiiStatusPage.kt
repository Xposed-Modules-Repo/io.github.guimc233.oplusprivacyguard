@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package io.github.guimc233.oplusprivacyguard.ui.kawaii

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.guimc233.oplusprivacyguard.R
import io.github.guimc233.oplusprivacyguard.ui.state.AppUiState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
internal fun KawaiiStatusTab(
    ui: AppUiState,
    bottomPadding: Dp,
    onOpenScopesTab: () -> Unit,
    onOpenSettingsTab: () -> Unit,
) {
    val coroutineScope = rememberCoroutineScope()
    var isRefreshing by remember { mutableStateOf(false) }
    val pullState = rememberPullToRefreshState()

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = {
            ui.performClickHaptic()
            isRefreshing = true
            coroutineScope.launch {
                ui.refreshAllState()
                delay(400L)
                isRefreshing = false
            }
        },
        state = pullState,
        indicator = {
            PullToRefreshDefaults.Indicator(
                state = pullState,
                isRefreshing = isRefreshing,
                containerColor = KawaiiTokens.PureWhite,
                color = KawaiiTokens.DeepPink,
                modifier = Modifier.align(Alignment.TopCenter),
            )
        },
        modifier = Modifier.fillMaxSize(),
    ) {
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = bottomPadding),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            item {
                val badgeBg = if (ui.needsScopeFix || ui.isPaused) KawaiiTokens.ButterWash else KawaiiTokens.PinkWash
                val badgeFg = if (ui.needsScopeFix || ui.isPaused) KawaiiTokens.ButterText else KawaiiTokens.DeepPinkText
                val iconRes = when {
                    ui.service == null -> R.drawable.ic_status_inactive
                    ui.needsScopeFix || ui.isPaused -> R.drawable.ic_status_warning
                    else -> R.drawable.ic_status_active
                }

                KawaiiSoftCard(
                    onClick = when {
                        ui.needsScopeFix -> ({ ui.requestMissingScopes() })
                        ui.isPaused -> onOpenSettingsTab
                        else -> null
                    },
                    onLongClick = if (ui.hasAnyHits) ({ ui.showResetHitsDialog = true }) else null,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(badgeBg)
                                .border(1.dp, KawaiiTokens.PureWhite.copy(alpha = 0.7f), CircleShape),
                        ) {
                            Icon(
                                painter = painterResource(iconRes),
                                contentDescription = null,
                                tint = badgeFg,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = ui.statusTitle,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = KawaiiTokens.StoneText,
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = ui.statusSubtitle,
                                fontSize = 13.5.sp,
                                color = KawaiiTokens.MutedStone,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    ui.statusFilterCountLine?.let { filterLine ->
                        Spacer(modifier = Modifier.height(12.dp))
                        KawaiiPastelChip(
                            text = filterLine,
                            containerColor = KawaiiTokens.PinkWash,
                            contentColor = KawaiiTokens.DeepPinkText,
                        )
                    }
                }
            }

            item {
                KawaiiSoftCard(padding = PaddingValues(horizontal = 18.dp, vertical = 6.dp)) {
                    KawaiiQuickActionRow(
                        title = "作用域",
                        summary = ui.scopesSummaryLine,
                        onClick = { ui.openScopesOrRequestMissing(onOpenScopesTab) },
                    )
                    KawaiiDivider()
                    KawaiiQuickActionRow(
                        title = "重启作用域",
                        summary = ui.shizukuSummaryLine,
                        onClick = { ui.triggerShizukuAction() },
                    )
                }
            }

            item {
                KawaiiSectionTitle("环境信息")
                val rows = ui.environmentRows
                KawaiiSoftCard(padding = PaddingValues(horizontal = 18.dp, vertical = 6.dp)) {
                    rows.forEachIndexed { idx, (k, v) ->
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 11.dp),
                        ) {
                            Text(
                                text = k,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = KawaiiTokens.StoneText,
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = v,
                                fontSize = 13.sp,
                                color = KawaiiTokens.MutedStone,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (idx != rows.lastIndex) {
                            KawaiiDivider()
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KawaiiQuickActionRow(
    title: String,
    summary: String,
    onClick: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 15.5.sp,
                fontWeight = FontWeight.Bold,
                color = KawaiiTokens.StoneText,
            )
            Text(
                text = summary,
                fontSize = 13.sp,
                color = KawaiiTokens.MutedStone,
            )
        }
        Text("›", fontSize = 18.sp, color = KawaiiTokens.DeepPink)
    }
}
