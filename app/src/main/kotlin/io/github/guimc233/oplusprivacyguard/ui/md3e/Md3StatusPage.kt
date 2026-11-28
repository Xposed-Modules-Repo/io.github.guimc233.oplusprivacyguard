@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
)

package io.github.guimc233.oplusprivacyguard.ui.md3e

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarScrollBehavior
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
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.guimc233.oplusprivacyguard.R
import io.github.guimc233.oplusprivacyguard.ui.state.AppUiState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
internal fun Md3StatusTab(
    ui: AppUiState,
    scrollBehavior: TopAppBarScrollBehavior,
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
            PullToRefreshDefaults.LoadingIndicator(
                state = pullState,
                isRefreshing = isRefreshing,
                modifier = Modifier.align(Alignment.TopCenter),
            )
        },
        modifier = Modifier.fillMaxSize(),
    ) {
        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(scrollBehavior.nestedScrollConnection),
        ) {
            item {
                Md3ActivationCard(ui = ui, onOpenSettingsTab = onOpenSettingsTab)
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Md3ActionRow(
                        title = "作用域",
                        summary = ui.scopesSummaryLine,
                        shape = expressiveSegmentShape(0, 2),
                        onClick = { ui.openScopesOrRequestMissing(onOpenScopesTab) },
                    )
                    Md3ActionRow(
                        title = "重启作用域",
                        summary = ui.shizukuSummaryLine,
                        shape = expressiveSegmentShape(1, 2),
                        onClick = { ui.triggerShizukuAction() },
                    )
                }
            }

            item {
                Md3SectionTitle("环境信息")
                val envRows = ui.environmentRows
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    envRows.forEachIndexed { index, (k, v) ->
                        Surface(
                            shape = expressiveSegmentShape(index, envRows.size),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = k,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = v,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Md3ActivationCard(
    ui: AppUiState,
    onOpenSettingsTab: () -> Unit,
) {
    val targetBg = when {
        ui.service == null -> MaterialTheme.colorScheme.errorContainer
        ui.needsScopeFix || ui.isPaused -> MaterialTheme.colorScheme.tertiaryContainer
        else -> MaterialTheme.colorScheme.primaryContainer
    }
    val targetFg = when {
        ui.service == null -> MaterialTheme.colorScheme.onErrorContainer
        ui.needsScopeFix || ui.isPaused -> MaterialTheme.colorScheme.onTertiaryContainer
        else -> MaterialTheme.colorScheme.onPrimaryContainer
    }
    val bgColor by animateColorAsState(targetBg, animationSpec = spring(), label = "md3StatusBg")
    val fgColor by animateColorAsState(targetFg, animationSpec = spring(), label = "md3StatusFg")

    val iconRes = when {
        ui.service == null -> R.drawable.ic_status_inactive
        ui.needsScopeFix || ui.isPaused -> R.drawable.ic_status_warning
        else -> R.drawable.ic_status_active
    }

    Surface(
        shape = RoundedCornerShape(28.dp),
        color = bgColor,
        contentColor = fgColor,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .combinedClickable(
                onClick = {
                    when {
                        ui.needsScopeFix -> ui.requestMissingScopes()
                        ui.isPaused -> onOpenSettingsTab()
                    }
                },
                onLongClick = if (ui.hasAnyHits) ({ ui.showResetHitsDialog = true }) else null,
            ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(fgColor.copy(alpha = 0.14f)),
                ) {
                    Icon(
                        painter = painterResource(iconRes),
                        contentDescription = null,
                        tint = fgColor,
                        modifier = Modifier.size(26.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = ui.statusTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = fgColor,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = ui.statusSubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = fgColor.copy(alpha = 0.86f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            ui.statusFilterCountLine?.let { filterLine ->
                Spacer(modifier = Modifier.height(14.dp))
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(fgColor.copy(alpha = 0.12f))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = filterLine,
                        style = MaterialTheme.typography.labelLarge,
                        color = fgColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
