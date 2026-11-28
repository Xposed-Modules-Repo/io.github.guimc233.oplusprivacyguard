package io.github.guimc233.oplusprivacyguard.ui.kawaii

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.guimc233.oplusprivacyguard.ui.state.AppUiState
import io.github.guimc233.oplusprivacyguard.ui.state.UiStyle

@Composable
internal fun KawaiiSettingsTab(
    ui: AppUiState,
    bottomPadding: Dp,
) {
    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = bottomPadding),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item {
            KawaiiSectionTitle("策略")
            KawaiiSoftCard(padding = PaddingValues(horizontal = 18.dp, vertical = 6.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            val next = !ui.masterEnabled
                            ui.performToggleHaptic(next)
                            ui.updateMasterEnabled(next)
                        }
                        .padding(vertical = 12.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "全局拦截",
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = KawaiiTokens.StoneText,
                        )
                        if (ui.service != null && !ui.supportsRemotePrefs) {
                            Text(
                                text = "当前框架不支持远程配置",
                                fontSize = 12.5.sp,
                                color = KawaiiTokens.MutedStone,
                            )
                        }
                    }
                    KawaiiSwitch(
                        checked = ui.masterEnabled,
                        onCheckedChange = {
                            ui.performToggleHaptic(it)
                            ui.updateMasterEnabled(it)
                        },
                    )
                }

                KawaiiDivider()

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            val next = !ui.verboseLog
                            ui.performToggleHaptic(next)
                            ui.updateVerboseLog(next)
                        }
                        .padding(vertical = 12.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "调试日志",
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = KawaiiTokens.StoneText,
                        )
                        Text(
                            text = "输出拦截记录至 Logcat",
                            fontSize = 12.5.sp,
                            color = KawaiiTokens.MutedStone,
                        )
                    }
                    KawaiiSwitch(
                        checked = ui.verboseLog,
                        onCheckedChange = {
                            ui.performToggleHaptic(it)
                            ui.updateVerboseLog(it)
                        },
                    )
                }

                KawaiiDivider()

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { ui.showResetHitsDialog = true }
                        .padding(vertical = 12.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "清零统计",
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = KawaiiTokens.StoneText,
                        )
                        Text(
                            text = "今日 ${ui.hitStats.todayHits} · 累计 ${ui.hitStats.totalHits}",
                            fontSize = 12.5.sp,
                            color = KawaiiTokens.MutedStone,
                        )
                    }
                    Text("›", fontSize = 18.sp, color = KawaiiTokens.DeepPink)
                }
            }
        }

        item {
            KawaiiSectionTitle("外观")
            KawaiiSoftCard(padding = PaddingValues(18.dp)) {
                Text(
                    text = "界面风格",
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = KawaiiTokens.StoneText,
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                ) {
                    UiStyle.entries.forEach { style ->
                        val selected = ui.uiStyle == style
                        val bg by animateColorAsState(
                            targetValue = if (selected) KawaiiTokens.Pink else KawaiiTokens.PinkWash,
                            label = "kawaiiStyleBg",
                        )
                        val fg by animateColorAsState(
                            targetValue = if (selected) KawaiiTokens.PureWhite else KawaiiTokens.DeepPinkText,
                            label = "kawaiiStyleFg",
                        )
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(bg)
                                .clickable { ui.onUiStyleChange(style) }
                                .padding(horizontal = 14.dp, vertical = 9.dp),
                        ) {
                            Text(
                                text = style.label,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = fg,
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "可爱极简固定使用暖白粉彩浅色配色",
                    fontSize = 12.sp,
                    color = KawaiiTokens.MutedStone,
                )
            }
        }

        item {
            KawaiiContributorsSection(ui = ui)
        }
    }
}
