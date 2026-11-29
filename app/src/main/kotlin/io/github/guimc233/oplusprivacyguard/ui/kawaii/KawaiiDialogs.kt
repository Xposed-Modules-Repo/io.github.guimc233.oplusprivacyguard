package io.github.guimc233.oplusprivacyguard.ui.kawaii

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.guimc233.oplusprivacyguard.model.ScopeCatalog
import io.github.guimc233.oplusprivacyguard.ui.components.AppIconImage
import io.github.guimc233.oplusprivacyguard.ui.state.AppUiState
import kotlinx.coroutines.launch

@Composable
internal fun KawaiiRestartScopesDialog(ui: AppUiState) {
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

    KawaiiDialogShell(
        title = "重启作用域",
        summary = "强制停止选中的应用以重载规则",
        onDismiss = { if (!isRunningCmd) ui.showRestartDialog = false },
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 10.dp),
        ) {
            KawaiiSecondaryButton(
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
            KawaiiSecondaryButton(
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
                .heightIn(max = 260.dp)
                .padding(bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            items(selectableTargets, key = { it.packageName }) { spec ->
                val checked = selected[spec.packageName] == true
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(enabled = !isRunningCmd, role = Role.Checkbox) {
                            selected[spec.packageName] = !checked
                        }
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                ) {
                    AppIconImage(
                        packageName = spec.packageName,
                        fallbackLabel = spec.title,
                        size = 34.dp,
                        shape = CircleShape,
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = spec.title,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = KawaiiTokens.StoneText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = spec.packageName,
                            fontSize = 11.5.sp,
                            color = KawaiiTokens.MutedStone,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Checkbox(
                        checked = checked,
                        onCheckedChange = { selected[spec.packageName] = it },
                        enabled = !isRunningCmd,
                        colors = CheckboxDefaults.colors(
                            checkedColor = KawaiiTokens.Pink,
                            uncheckedColor = KawaiiTokens.PinkBorder,
                            checkmarkColor = KawaiiTokens.PureWhite,
                        ),
                    )
                }
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            KawaiiSecondaryButton(
                text = "取消",
                enabled = !isRunningCmd,
                onClick = { if (!isRunningCmd) ui.showRestartDialog = false },
                modifier = Modifier.weight(1f),
            )
            KawaiiBouncyButton(
                text = if (isRunningCmd) "执行中" else "重启 ($chosenCount)",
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
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
internal fun KawaiiResetHitsDialog(ui: AppUiState) {
    if (!ui.showResetHitsDialog) return
    KawaiiDialogShell(
        title = "清零统计",
        summary = "确定清空所有拦截计数吗？",
        onDismiss = { ui.showResetHitsDialog = false },
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            KawaiiSecondaryButton(
                text = "取消",
                onClick = { ui.showResetHitsDialog = false },
                modifier = Modifier.weight(1f),
            )
            KawaiiBouncyButton(
                text = "清空",
                onClick = { ui.resetHits() },
                modifier = Modifier.weight(1f),
            )
        }
    }
}
