package io.github.guimc233.oplusprivacyguard.ui.miuix

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.guimc233.oplusprivacyguard.model.ScopeCatalog
import io.github.guimc233.oplusprivacyguard.ui.components.AppIconImage
import io.github.guimc233.oplusprivacyguard.ui.state.AppUiState
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Checkbox
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun MiuixRestartScopesDialog(ui: AppUiState) {
    val coroutineScope = rememberCoroutineScope()
    val selectableTargets = remember {
        ScopeCatalog.ALL.filterNot { it.packageName == ScopeCatalog.ANDROID_PACKAGE }
    }
    val selected = remember { mutableStateMapOf<String, Boolean>() }
    var isRunningCmd by remember(ui.showRestartDialog) { mutableStateOf(false) }

    LaunchedEffect(ui.showRestartDialog, ui.approvedScopes) {
        if (ui.showRestartDialog) {
            selected.clear()
            selectableTargets.forEach { spec ->
                val defaultChecked = !spec.persistent &&
                    (ui.approvedScopes.isEmpty() || spec.packageName in ui.approvedScopes)
                if (defaultChecked) {
                    selected[spec.packageName] = true
                }
            }
        }
    }

    val chosenCount = selectableTargets.count { selected[it.packageName] == true }

    OverlayDialog(
        show = ui.showRestartDialog,
        title = "重启作用域",
        summary = "强制停止选中的应用以重载规则",
        onDismissRequest = { if (!isRunningCmd) ui.showRestartDialog = false },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TextButton(
                text = "仅运行中",
                onClick = {
                    selected.clear()
                    selectableTargets.forEach { spec ->
                        if (ui.isProcessRunning(spec.packageName) && !spec.persistent) {
                            selected[spec.packageName] = true
                        }
                    }
                },
                modifier = Modifier.weight(1f),
            )
            TextButton(
                text = "全选普通项",
                onClick = {
                    selected.clear()
                    selectableTargets.forEach { spec ->
                        if (!spec.persistent) {
                            selected[spec.packageName] = true
                        }
                    }
                },
                modifier = Modifier.weight(1f),
            )
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 300.dp)
                .padding(bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            items(selectableTargets, key = { it.packageName }) { spec ->
                val checked = selected[spec.packageName] == true
                val active = ui.isProcessRunning(spec.packageName)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(enabled = !isRunningCmd, role = Role.Checkbox) {
                            selected[spec.packageName] = !checked
                        }
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AppIconImage(
                        packageName = spec.packageName,
                        fallbackLabel = spec.title,
                        size = 34.dp,
                        cornerRadius = 9.dp,
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = spec.title,
                                style = MiuixTheme.textStyles.headline2,
                                color = MiuixTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            if (spec.persistent) {
                                MiuixStatusPill(
                                    text = "核心",
                                    containerColor = MiuixTheme.colorScheme.secondaryContainer,
                                    contentColor = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                )
                            } else if (active) {
                                MiuixStatusPill(
                                    text = "运行中",
                                    containerColor = Color(0xFF16A34A).copy(alpha = 0.14f),
                                    contentColor = Color(0xFF16A34A),
                                )
                            }
                        }
                        Text(
                            text = spec.packageName,
                            style = MiuixTheme.textStyles.footnote1,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Checkbox(
                        state = ToggleableState(checked),
                        onClick = { selected[spec.packageName] = !checked },
                        enabled = !isRunningCmd,
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TextButton(
                text = "取消",
                onClick = { if (!isRunningCmd) ui.showRestartDialog = false },
                modifier = Modifier.weight(1f),
            )
            TextButton(
                text = if (isRunningCmd) "执行中" else "重启 ($chosenCount)",
                enabled = !isRunningCmd && chosenCount > 0,
                colors = ButtonDefaults.textButtonColorsPrimary(),
                onClick = {
                    val packages = selectableTargets
                        .filter { selected[it.packageName] == true }
                        .map { it.packageName }
                    isRunningCmd = true
                    ui.performConfirmHaptic()
                    coroutineScope.launch {
                        ui.restartSelectedPackages(packages)
                        isRunningCmd = false
                    }
                },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
internal fun MiuixResetHitsDialog(ui: AppUiState) {
    OverlayDialog(
        show = ui.showResetHitsDialog,
        title = "清零统计",
        summary = "确定清空所有拦截计数吗？",
        onDismissRequest = { ui.showResetHitsDialog = false },
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TextButton(
                text = "取消",
                onClick = { ui.showResetHitsDialog = false },
                modifier = Modifier.weight(1f),
            )
            TextButton(
                text = "清空",
                onClick = { ui.resetHits() },
                colors = ButtonDefaults.textButtonColorsPrimary(),
                modifier = Modifier.weight(1f),
            )
        }
    }
}
