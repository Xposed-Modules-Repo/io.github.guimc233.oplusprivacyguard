@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package io.github.guimc233.oplusprivacyguard.ui.md3e

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.guimc233.oplusprivacyguard.ui.state.AppUiState
import io.github.guimc233.oplusprivacyguard.ui.state.UiStyle
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Info
import top.yukonga.miuix.kmp.icon.extended.Settings
import top.yukonga.miuix.kmp.icon.extended.Tune

@Composable
internal fun Md3SettingsTab(
    ui: AppUiState,
    scrollBehavior: TopAppBarScrollBehavior,
) {
    var showStyleDialog by remember { mutableStateOf(false) }
    var showThemeModeDialog by remember { mutableStateOf(false) }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
    ) {
        item {
            Md3SectionTitle("策略")
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Surface(
                    shape = expressiveSegmentShape(0, 3),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    onClick = {
                        val next = !ui.masterEnabled
                        ui.performToggleHaptic(next)
                        ui.updateMasterEnabled(next)
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Md3LeadingIconBadge(
                            icon = MiuixIcons.Tune,
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "全局拦截",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            if (ui.service != null && !ui.supportsRemotePrefs) {
                                Text(
                                    text = "当前框架不支持远程配置",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Switch(
                            checked = ui.masterEnabled,
                            onCheckedChange = {
                                ui.performToggleHaptic(it)
                                ui.updateMasterEnabled(it)
                            },
                        )
                    }
                }

                Surface(
                    shape = expressiveSegmentShape(1, 3),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    onClick = {
                        val next = !ui.verboseLog
                        ui.performToggleHaptic(next)
                        ui.updateVerboseLog(next)
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Md3LeadingIconBadge(icon = MiuixIcons.Info)
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "调试日志",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = "输出拦截记录至 Logcat",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = ui.verboseLog,
                            onCheckedChange = {
                                ui.performToggleHaptic(it)
                                ui.updateVerboseLog(it)
                            },
                        )
                    }
                }

                Md3ActionRow(
                    title = "清零统计",
                    summary = "今日 ${ui.hitStats.todayHits} · 累计 ${ui.hitStats.totalHits}",
                    shape = expressiveSegmentShape(2, 3),
                    leadingIcon = MiuixIcons.Tune,
                    onClick = { ui.showResetHitsDialog = true },
                )
            }
        }

        item {
            Md3SectionTitle("外观")
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Md3ActionRow(
                    title = "界面风格",
                    summary = ui.uiStyle.label,
                    shape = expressiveSegmentShape(0, 2),
                    leadingIcon = MiuixIcons.Settings,
                    onClick = { showStyleDialog = true },
                )
                Md3ActionRow(
                    title = "深色模式",
                    summary = ui.themeModeOptions.getOrElse(ui.themeMode) { "跟随系统" },
                    shape = expressiveSegmentShape(1, 2),
                    leadingIcon = MiuixIcons.Settings,
                    onClick = { showThemeModeDialog = true },
                )
            }
        }

        item {
            Md3ContributorsSection(ui = ui)
        }
    }

    if (showStyleDialog) {
        Md3RadioChoiceDialog(
            title = "界面风格",
            options = UiStyle.entries.map { it.label },
            selectedIndex = ui.uiStyle.id,
            onDismiss = { showStyleDialog = false },
            onSelect = {
                showStyleDialog = false
                ui.onUiStyleChange(UiStyle.fromId(it))
            },
        )
    }

    if (showThemeModeDialog) {
        Md3RadioChoiceDialog(
            title = "深色模式",
            options = ui.themeModeOptions,
            selectedIndex = ui.themeMode,
            onDismiss = { showThemeModeDialog = false },
            onSelect = {
                showThemeModeDialog = false
                ui.onThemeModeChange(it)
            },
        )
    }
}

@Composable
private fun Md3RadioChoiceDialog(
    title: String,
    options: List<String>,
    selectedIndex: Int,
    onDismiss: () -> Unit,
    onSelect: (Int) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = title,
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                options.forEachIndexed { index, label ->
                    val selected = selectedIndex == index
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                if (selected) {
                                    MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                                } else {
                                    Color.Transparent
                                },
                            )
                            .clickable { onSelect(index) }
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                    ) {
                        RadioButton(
                            selected = selected,
                            onClick = { onSelect(index) },
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        )
                    }
                }
            }
        },
        confirmButton = {
            FilledTonalButton(onClick = onDismiss) { Text("关闭") }
        },
    )
}
