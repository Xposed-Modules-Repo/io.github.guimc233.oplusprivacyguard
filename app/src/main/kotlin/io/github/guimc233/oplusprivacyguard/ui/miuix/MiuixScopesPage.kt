package io.github.guimc233.oplusprivacyguard.ui.miuix

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.guimc233.oplusprivacyguard.ui.components.AppIconImage
import io.github.guimc233.oplusprivacyguard.ui.state.AppUiState
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.InputField
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.SearchBar
import top.yukonga.miuix.kmp.basic.Switch
import top.yukonga.miuix.kmp.basic.TabRowWithContour
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType

@Composable
internal fun MiuixScopesTab(
    ui: AppUiState,
    paddingValues: PaddingValues,
    scrollBehavior: ScrollBehavior,
) {
    val isDark = MiuixTheme.colorScheme.background.luminance() < 0.5f
    var searchExpanded by remember { mutableStateOf(false) }

    LazyColumn(
        contentPadding = PaddingValues(
            top = paddingValues.calculateTopPadding() + 6.dp,
            bottom = paddingValues.calculateBottomPadding() + 16.dp,
            start = 12.dp,
            end = 12.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
    ) {
        item {
            SearchBar(
                inputField = {
                    InputField(
                        query = ui.searchQuery,
                        onQueryChange = { ui.searchQuery = it },
                        onSearch = { searchExpanded = false },
                        expanded = searchExpanded,
                        onExpandedChange = { searchExpanded = it },
                        label = "搜索应用或包名",
                    )
                },
                expanded = searchExpanded,
                onExpandedChange = { searchExpanded = it },
            ) {}
        }

        item {
            TabRowWithContour(
                tabs = ui.tabTitles,
                selectedTabIndex = ui.categoryIndex,
                onTabSelected = { ui.categoryIndex = it },
                modifier = Modifier.fillMaxWidth(),
            )
        }

        items(ui.filteredScopes, key = { it.packageName }) { spec ->
            val isApproved = spec.packageName in ui.approvedScopes
            val isRunning = ui.isProcessRunning(spec.packageName)
            val todayPkgHits = ui.hitStats.todayPerPackage[spec.packageName] ?: 0L
            val totalPkgHits = ui.hitStats.perPackage[spec.packageName] ?: 0L
            val checked = ui.scopeSwitchStates[spec.packageName] ?: spec.defaultEnabled

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .animateItem(),
                insideMargin = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                pressFeedbackType = PressFeedbackType.Sink,
                showIndication = true,
                onClick = { ui.toggleOrRequestScope(spec.packageName, isApproved, checked) },
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AppIconImage(
                        packageName = spec.packageName,
                        fallbackLabel = spec.title,
                        size = 42.dp,
                        cornerRadius = 11.dp,
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = spec.title,
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MiuixTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            if (isRunning) {
                                MiuixStatusPill(
                                    text = "运行中",
                                    containerColor = Color(0xFF16A34A).copy(alpha = if (isDark) 0.24f else 0.14f),
                                    contentColor = if (isDark) Color(0xFF4ADE80) else Color(0xFF15803D),
                                )
                            } else if (ui.service != null && !isApproved) {
                                MiuixStatusPill(
                                    text = "未勾选",
                                    containerColor = Color(0xFFF59E0B).copy(alpha = if (isDark) 0.24f else 0.16f),
                                    contentColor = if (isDark) Color(0xFFFBBF24) else Color(0xFFB45309),
                                )
                            }
                            if (spec.optional) {
                                MiuixStatusPill(
                                    text = "可选",
                                    containerColor = MiuixTheme.colorScheme.secondaryContainer,
                                    contentColor = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(top = 2.dp),
                        ) {
                            Text(
                                text = spec.packageName,
                                fontSize = 12.sp,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            if (todayPkgHits > 0L) {
                                MiuixStatusPill(
                                    text = "今日 $todayPkgHits",
                                    containerColor = MiuixTheme.colorScheme.primary.copy(alpha = 0.14f),
                                    contentColor = MiuixTheme.colorScheme.primary,
                                )
                            } else if (totalPkgHits > 0L) {
                                MiuixStatusPill(
                                    text = "累计 $totalPkgHits",
                                    containerColor = MiuixTheme.colorScheme.secondaryContainer,
                                    contentColor = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                )
                            }
                        }

                        Text(
                            text = spec.summary,
                            fontSize = 12.5.sp,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Switch(
                        checked = checked,
                        onCheckedChange = { next ->
                            ui.performToggleHaptic(next)
                            ui.updateScopeEnabled(spec.packageName, next)
                        },
                    )
                }
            }
        }

        if (ui.filteredScopes.isEmpty()) {
            item {
                Card(insideMargin = PaddingValues(20.dp)) {
                    Text(
                        text = "无匹配项",
                        style = MiuixTheme.textStyles.body1,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }
            }
        }
    }
}
