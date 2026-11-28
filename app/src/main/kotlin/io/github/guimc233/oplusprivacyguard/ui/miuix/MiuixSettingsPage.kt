package io.github.guimc233.oplusprivacyguard.ui.miuix

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.dp
import io.github.guimc233.oplusprivacyguard.ui.state.AppUiState
import io.github.guimc233.oplusprivacyguard.ui.state.UiStyle
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Info
import top.yukonga.miuix.kmp.icon.extended.Tune
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.OverlayDropdownPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun MiuixSettingsTab(
    ui: AppUiState,
    paddingValues: PaddingValues,
    scrollBehavior: ScrollBehavior,
) {
    val styleOptions = remember { UiStyle.entries.map { it.label } }

    LazyColumn(
        contentPadding = PaddingValues(
            top = paddingValues.calculateTopPadding() + 8.dp,
            bottom = paddingValues.calculateBottomPadding() + 16.dp,
            start = 12.dp,
            end = 12.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
    ) {
        item {
            MiuixSectionTitle(text = "策略")
            Card {
                SwitchPreference(
                    title = "全局拦截",
                    summary = if (ui.service != null && !ui.supportsRemotePrefs) {
                        "当前框架不支持远程配置"
                    } else {
                        null
                    },
                    checked = ui.masterEnabled,
                    onCheckedChange = {
                        ui.performToggleHaptic(it)
                        ui.updateMasterEnabled(it)
                    },
                    startAction = {
                        Icon(
                            imageVector = MiuixIcons.Tune,
                            contentDescription = null,
                            tint = MiuixTheme.colorScheme.onBackground,
                            modifier = Modifier.padding(end = 14.dp),
                        )
                    },
                )
                HorizontalDivider()
                SwitchPreference(
                    title = "调试日志",
                    summary = "输出拦截记录至 Logcat",
                    checked = ui.verboseLog,
                    onCheckedChange = {
                        ui.performToggleHaptic(it)
                        ui.updateVerboseLog(it)
                    },
                    startAction = {
                        Icon(
                            imageVector = MiuixIcons.Info,
                            contentDescription = null,
                            tint = MiuixTheme.colorScheme.onBackground,
                            modifier = Modifier.padding(end = 14.dp),
                        )
                    },
                )
                HorizontalDivider()
                ArrowPreference(
                    title = "清零统计",
                    summary = "今日 ${ui.hitStats.todayHits} · 累计 ${ui.hitStats.totalHits}",
                    onClick = { ui.showResetHitsDialog = true },
                )
            }
        }

        item {
            MiuixSectionTitle(text = "外观")
            Card {
                OverlayDropdownPreference(
                    title = "界面风格",
                    items = styleOptions,
                    selectedIndex = ui.uiStyle.id,
                    onSelectedIndexChange = { ui.onUiStyleChange(UiStyle.fromId(it)) },
                )
                HorizontalDivider()
                OverlayDropdownPreference(
                    title = "深色模式",
                    items = ui.themeModeOptions,
                    selectedIndex = ui.themeMode.coerceIn(0, ui.themeModeOptions.lastIndex),
                    onSelectedIndexChange = ui.onThemeModeChange,
                )
            }
        }

        item {
            MiuixContributorsSection(ui = ui)
        }
    }
}
