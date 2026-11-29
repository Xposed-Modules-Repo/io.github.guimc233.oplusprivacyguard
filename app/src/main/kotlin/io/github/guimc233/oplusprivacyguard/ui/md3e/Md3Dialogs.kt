package io.github.guimc233.oplusprivacyguard.ui.md3e

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.guimc233.oplusprivacyguard.model.ScopeCatalog
import io.github.guimc233.oplusprivacyguard.ui.components.AppIconImage
import io.github.guimc233.oplusprivacyguard.ui.state.AppUiState
import kotlinx.coroutines.launch

@Composable
internal fun Md3RestartScopesDialog(ui: AppUiState) {
    if (!ui.showRestartDialog) return

    val coroutineScope = rememberCoroutineScope()
    val selectableTargets = remember {
        ScopeCatalog.ALL.filterNot { it.packageName == ScopeCatalog.ANDROID_PACKAGE }
    }
    val selected = remember { mutableStateMapOf<String, Boolean>() }
    var isRunningCmd by remember(ui.showRestartDialog) { mutableStateOf(false) }

    LaunchedEffect(ui.showRestartDialog, ui.approvedScopes) {
        selected.clear()
        selectableTargets.forEach { spec ->
            val defaultChecked = !spec.persistent &&
                (ui.approvedScopes.isEmpty() || spec.packageName in ui.approvedScopes)
            if (defaultChecked) {
                selected[spec.packageName] = true
            }
        }
    }

    val chosenCount = selectableTargets.count { selected[it.packageName] == true }

    AlertDialog(
        onDismissRequest = { if (!isRunningCmd) ui.showRestartDialog = false },
        title = { Text("重启作用域") },
        text = {
            Column {
                Text(
                    text = "强制停止选中的应用以重载规则",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    FilterChip(
                        selected = false,
                        onClick = {
                            selected.clear()
                            selectableTargets.forEach { spec ->
                                if (ui.isProcessRunning(spec.packageName) && !spec.persistent) {
                                    selected[spec.packageName] = true
                                }
                            }
                        },
                        label = { Text("仅运行中") },
                        shape = CircleShape,
                    )
                    FilterChip(
                        selected = false,
                        onClick = {
                            selected.clear()
                            selectableTargets.forEach { spec ->
                                if (!spec.persistent) {
                                    selected[spec.packageName] = true
                                }
                            }
                        },
                        label = { Text("全选普通项") },
                        shape = CircleShape,
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 280.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    itemsIndexed(selectableTargets, key = { _, it -> it.packageName }) { _, spec ->
                        val checked = selected[spec.packageName] == true
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(enabled = !isRunningCmd, role = Role.Checkbox) {
                                    selected[spec.packageName] = !checked
                                }
                                .padding(horizontal = 6.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AppIconImage(
                                packageName = spec.packageName,
                                fallbackLabel = spec.title,
                                size = 32.dp,
                                cornerRadius = 8.dp,
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = spec.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = spec.packageName,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { selected[spec.packageName] = it },
                                enabled = !isRunningCmd,
                            )
                        }
                    }
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = { if (!isRunningCmd) ui.showRestartDialog = false },
                enabled = !isRunningCmd,
            ) {
                Text("取消")
            }
        },
        confirmButton = {
            FilledTonalButton(
                enabled = !isRunningCmd && chosenCount > 0,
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
            ) {
                Text(if (isRunningCmd) "执行中" else "重启 ($chosenCount)")
            }
        },
    )
}

@Composable
internal fun Md3ResetHitsDialog(ui: AppUiState) {
    if (!ui.showResetHitsDialog) return
    AlertDialog(
        onDismissRequest = { ui.showResetHitsDialog = false },
        title = { Text("清零统计") },
        text = { Text("确定清空所有拦截计数吗？") },
        confirmButton = {
            FilledTonalButton(onClick = { ui.resetHits() }) { Text("清空") }
        },
        dismissButton = {
            TextButton(onClick = { ui.showResetHitsDialog = false }) { Text("取消") }
        },
    )
}
