package io.github.guimc233.oplusprivacyguard.ui.kawaii

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.guimc233.oplusprivacyguard.ui.components.AppIconImage
import io.github.guimc233.oplusprivacyguard.ui.state.AppUiState

@Composable
internal fun KawaiiScopesTab(
    ui: AppUiState,
    bottomPadding: Dp,
) {
    var searchFocused by remember { mutableStateOf(false) }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = bottomPadding),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item {
            val borderColor by animateColorAsState(
                targetValue = if (searchFocused) KawaiiTokens.DeepPink else KawaiiTokens.PinkBorder,
                label = "kawaiiSearchBorder",
            )
            Box(
                contentAlignment = Alignment.CenterStart,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(CircleShape)
                    .background(KawaiiTokens.PureWhite)
                    .border(if (searchFocused) 2.dp else 1.dp, borderColor, CircleShape)
                    .padding(horizontal = 20.dp, vertical = 13.dp),
            ) {
                if (ui.searchQuery.isEmpty()) {
                    Text(
                        text = "搜索应用或包名",
                        fontSize = 14.5.sp,
                        color = KawaiiTokens.Pink.copy(alpha = 0.75f),
                    )
                }
                BasicTextField(
                    value = ui.searchQuery,
                    onValueChange = { ui.searchQuery = it },
                    singleLine = true,
                    textStyle = TextStyle(
                        fontSize = 14.5.sp,
                        color = KawaiiTokens.StoneText,
                    ),
                    cursorBrush = SolidColor(KawaiiTokens.DeepPink),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { searchFocused = it.isFocused },
                )
            }
        }

        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
            ) {
                ui.tabTitles.forEachIndexed { index, title ->
                    val selected = ui.categoryIndex == index
                    val bg by animateColorAsState(
                        targetValue = if (selected) KawaiiTokens.Pink else KawaiiTokens.LavenderWash,
                        label = "chipBg",
                    )
                    val fg by animateColorAsState(
                        targetValue = if (selected) KawaiiTokens.PureWhite else KawaiiTokens.StoneText,
                        label = "chipFg",
                    )
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(bg)
                            .clickable { ui.categoryIndex = index }
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                    ) {
                        Text(
                            text = title,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = fg,
                        )
                    }
                }
            }
        }

        items(ui.filteredScopes, key = { it.packageName }) { spec ->
            val isApproved = spec.packageName in ui.approvedScopes
            val isRunning = ui.isProcessRunning(spec.packageName)
            val todayPkgHits = ui.hitStats.todayPerPackage[spec.packageName] ?: 0L
            val totalPkgHits = ui.hitStats.perPackage[spec.packageName] ?: 0L
            val checked = ui.scopeSwitchStates[spec.packageName] ?: spec.defaultEnabled

            KawaiiSoftCard(
                padding = PaddingValues(15.dp),
                onClick = { ui.toggleOrRequestScope(spec.packageName, isApproved, checked) },
                modifier = Modifier.animateItem(),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(KawaiiTokens.PinkWash)
                            .border(1.dp, KawaiiTokens.PinkBorder, CircleShape),
                    ) {
                        AppIconImage(
                            packageName = spec.packageName,
                            fallbackLabel = spec.title,
                            size = 42.dp,
                            shape = CircleShape,
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = spec.title,
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = KawaiiTokens.StoneText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            if (isRunning) {
                                KawaiiPastelChip(
                                    text = "运行中",
                                    containerColor = KawaiiTokens.SkyWash,
                                    contentColor = KawaiiTokens.SkyText,
                                )
                            } else if (ui.service != null && !isApproved) {
                                KawaiiPastelChip(
                                    text = "未勾选",
                                    containerColor = KawaiiTokens.ButterWash,
                                    contentColor = KawaiiTokens.ButterText,
                                )
                            }
                            if (spec.optional) {
                                KawaiiPastelChip(
                                    text = "可选",
                                    containerColor = KawaiiTokens.LavenderWash,
                                    contentColor = KawaiiTokens.LavenderText,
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
                                color = KawaiiTokens.MutedStone,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            if (todayPkgHits > 0L) {
                                KawaiiPastelChip(
                                    text = "今日 $todayPkgHits",
                                    containerColor = KawaiiTokens.PinkWash,
                                    contentColor = KawaiiTokens.DeepPinkText,
                                )
                            } else if (totalPkgHits > 0L) {
                                KawaiiPastelChip(
                                    text = "累计 $totalPkgHits",
                                    containerColor = KawaiiTokens.LavenderWash,
                                    contentColor = KawaiiTokens.LavenderText,
                                )
                            }
                        }

                        Text(
                            text = spec.summary,
                            fontSize = 12.5.sp,
                            color = KawaiiTokens.MutedStone,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    KawaiiSwitch(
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
                KawaiiSoftCard {
                    Text(
                        text = "无匹配项",
                        fontSize = 14.sp,
                        color = KawaiiTokens.MutedStone,
                    )
                }
            }
        }
    }
}
