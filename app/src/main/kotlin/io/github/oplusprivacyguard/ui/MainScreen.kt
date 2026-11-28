package io.github.oplusprivacyguard.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.libxposed.service.HotReloadResult
import io.github.libxposed.service.XposedService
import io.github.oplusprivacyguard.BuildConfig
import io.github.oplusprivacyguard.PrefsKeys
import io.github.oplusprivacyguard.R
import io.github.oplusprivacyguard.model.ScopeCatalog
import io.github.oplusprivacyguard.model.ScopeCategory
import io.github.oplusprivacyguard.model.ScopeSpec
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.InputField
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.NavigationBar
import top.yukonga.miuix.kmp.basic.NavigationBarItem
import top.yukonga.miuix.kmp.basic.PullToRefresh
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.SearchBar
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.SnackbarHost
import top.yukonga.miuix.kmp.basic.SnackbarHostState
import top.yukonga.miuix.kmp.basic.TabRowWithContour
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.basic.rememberPullToRefreshState
import top.yukonga.miuix.kmp.basic.rememberTopAppBarState
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Blocklist
import top.yukonga.miuix.kmp.icon.extended.Copy
import top.yukonga.miuix.kmp.icon.extended.Home
import top.yukonga.miuix.kmp.icon.extended.Info
import top.yukonga.miuix.kmp.icon.extended.Lock
import top.yukonga.miuix.kmp.icon.extended.Refresh
import top.yukonga.miuix.kmp.icon.extended.Settings
import top.yukonga.miuix.kmp.icon.extended.Tune
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.OverlayDropdownPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType
import java.util.concurrent.atomic.AtomicInteger

private const val CMD_LOGCAT = "adb logcat | grep OplusPrivacyGuard"

private val CMD_SYSTEM_SETTINGS = """
    adb shell settings put system oplus_customize_cta_user_experience 0
    adb shell settings put global oplus_customize_system_stable_plan_switch 0
    adb shell settings put system com_opos_ads_user_permission 0
    adb shell settings put global upload_apk_enable 0
    adb shell settings put system is_mcs_upload 0
    adb shell settings put system number_recognition_experience_improvement_switch 0
""".trimIndent()

private val CMD_DISABLE_BLOAT = """
    adb shell pm disable-user --user 0 com.opos.ads
    adb shell pm disable-user --user 0 com.oppo.ctautoregist
    adb shell pm disable-user --user 0 com.coloros.regservice
    adb shell pm disable-user --user 0 com.heytap.pictorial
    adb shell pm disable-user --user 0 com.oplus.games
""".trimIndent()

@Composable
fun MainScreen(
    service: XposedService?,
    themeMode: Int,
    resumeTick: Int,
    onThemeModeChange: (Int) -> Unit,
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val scrollBehavior = MiuixScrollBehavior(rememberTopAppBarState())

    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedSpec by remember { mutableStateOf<ScopeSpec?>(null) }

    val supportsRemotePrefs = service != null &&
        (service.frameworkProperties and XposedService.PROP_CAP_REMOTE) != 0L
    val remotePrefs = remember(service, supportsRemotePrefs) {
        if (supportsRemotePrefs) {
            runCatching { service.getRemotePreferences(PrefsKeys.GROUP_CONFIG) }.getOrNull()
        } else {
            null
        }
    }

    var masterEnabled by remember(remotePrefs) {
        mutableStateOf(remotePrefs?.getBoolean(PrefsKeys.KEY_MASTER_ENABLED, true) ?: true)
    }
    var verboseLog by remember(remotePrefs) {
        mutableStateOf(remotePrefs?.getBoolean(PrefsKeys.KEY_VERBOSE_LOG, true) ?: true)
    }

    val scopeSwitchStates = remember {
        mutableStateMapOf<String, Boolean>().apply {
            ScopeCatalog.ALL.forEach { spec ->
                put(spec.packageName, spec.defaultEnabled)
            }
        }
    }

    var approvedScopes by remember(service) {
        mutableStateOf(service?.let { runCatching { it.scope.toSet() }.getOrNull() }.orEmpty())
    }
    var runningProcessNames by remember(service) {
        mutableStateOf(
            if (service != null && service.apiVersion >= XposedService.API_102) {
                runCatching { service.runningTargets.map { it.processName }.toSet() }.getOrDefault(emptySet())
            } else {
                emptySet()
            },
        )
    }

    fun showMessage(msg: String) {
        coroutineScope.launch {
            snackbarHostState.showSnackbar(msg)
        }
    }

    fun refreshAllState() {
        approvedScopes = service?.let { s ->
            runCatching { s.scope.toSet() }.getOrDefault(approvedScopes)
        }.orEmpty()
        runningProcessNames = if (service != null && service.apiVersion >= XposedService.API_102) {
            runCatching { service.runningTargets.map { it.processName }.toSet() }
                .getOrDefault(runningProcessNames)
        } else {
            emptySet()
        }
        remotePrefs?.let { prefs ->
            masterEnabled = prefs.getBoolean(PrefsKeys.KEY_MASTER_ENABLED, true)
            verboseLog = prefs.getBoolean(PrefsKeys.KEY_VERBOSE_LOG, true)
            ScopeCatalog.ALL.forEach { spec ->
                scopeSwitchStates[spec.packageName] =
                    prefs.getBoolean(PrefsKeys.scopeKey(spec.packageName), spec.defaultEnabled)
            }
        }
    }

    LaunchedEffect(service, remotePrefs, resumeTick) {
        refreshAllState()
    }

    fun requestScopes(packages: List<String>) {
        if (service == null) {
            showMessage("未连接 Xposed 服务，请在 LSPosed 管理器中启用模块")
            return
        }
        if (packages.isEmpty()) {
            showMessage("全部作用域均已授权")
            return
        }
        service.requestScope(
            packages,
            object : XposedService.OnScopeEventListener {
                override fun onScopeRequestApproved(approved: List<String>) {
                    refreshAllState()
                    showMessage("已授权作用域 (${approved.size}): ${approved.joinToString()}")
                }

                override fun onScopeRequestFailed(message: String) {
                    refreshAllState()
                    showMessage("作用域申请未通过: $message")
                }
            },
        )
    }

    fun triggerHotReload() {
        if (service == null) {
            showMessage("未连接 Xposed 服务")
            return
        }
        if (service.apiVersion < XposedService.API_102) {
            showMessage("当前框架 API ${service.apiVersion} 不支持热重载，请重启目标进程")
            return
        }
        val targets = runCatching { service.runningTargets }.getOrDefault(emptyList())
        if (targets.isEmpty()) {
            showMessage("当前没有正在运行的目标作用域进程")
            return
        }
        val total = targets.size
        val done = AtomicInteger(0)
        val ok = AtomicInteger(0)
        val failMessages = mutableListOf<String>()
        for (target in targets) {
            service.hotReloadModule(target, null) { hookedTarget, result ->
                if (result.status() == HotReloadResult.Status.SUCCEEDED) {
                    ok.incrementAndGet()
                } else {
                    synchronized(failMessages) {
                        failMessages += "${hookedTarget.processName}: ${result.status()}"
                    }
                }
                if (done.incrementAndGet() == total) {
                    refreshAllState()
                    val summary = if (failMessages.isEmpty()) {
                        "热重载完成：成功 $ok/$total 个进程"
                    } else {
                        "热重载完成：$ok/$total 成功 (${failMessages.first()})"
                    }
                    showMessage(summary)
                }
            }
        }
    }

    fun updateMasterEnabled(enabled: Boolean) {
        masterEnabled = enabled
        remotePrefs?.edit()?.putBoolean(PrefsKeys.KEY_MASTER_ENABLED, enabled)?.apply()
        if (remotePrefs == null) {
            showMessage("未连接远程配置服务，仅本地预览状态已变更")
        }
    }

    fun updateVerboseLog(enabled: Boolean) {
        verboseLog = enabled
        remotePrefs?.edit()?.putBoolean(PrefsKeys.KEY_VERBOSE_LOG, enabled)?.apply()
    }

    fun updateScopeEnabled(packageName: String, enabled: Boolean) {
        scopeSwitchStates[packageName] = enabled
        remotePrefs?.edit()?.putBoolean(PrefsKeys.scopeKey(packageName), enabled)?.apply()
        if (remotePrefs == null) {
            showMessage("未连接远程配置服务，启用模块后即可实时同步")
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = "OplusPrivacyGuard",
                scrollBehavior = scrollBehavior,
            )
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = MiuixIcons.Home,
                    label = "状态",
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = MiuixIcons.Blocklist,
                    label = "作用域",
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = MiuixIcons.Settings,
                    label = "设置",
                )
            }
        },
        snackbarHost = { SnackbarHost(state = snackbarHostState) },
    ) { paddingValues ->
        when (selectedTab) {
            0 -> StatusTab(
                paddingValues = paddingValues,
                scrollBehavior = scrollBehavior,
                service = service,
                supportsRemotePrefs = supportsRemotePrefs,
                approvedScopes = approvedScopes,
                runningProcessNames = runningProcessNames,
                masterEnabled = masterEnabled,
                verboseLog = verboseLog,
                onRefresh = ::refreshAllState,
                onMasterEnabledChange = ::updateMasterEnabled,
                onVerboseLogChange = ::updateVerboseLog,
                onRequestMissingScopes = {
                    val missing = ScopeCatalog.ALL.map { it.packageName }.filter { it !in approvedScopes }
                    requestScopes(missing)
                },
                onHotReload = ::triggerHotReload,
                onOpenScopesTab = { selectedTab = 1 },
            )

            1 -> ScopesTab(
                paddingValues = paddingValues,
                scrollBehavior = scrollBehavior,
                approvedScopes = approvedScopes,
                runningProcessNames = runningProcessNames,
                scopeSwitchStates = scopeSwitchStates,
                onScopeToggle = ::updateScopeEnabled,
                onOpenDetails = { selectedSpec = it },
            )

            2 -> SettingsTab(
                paddingValues = paddingValues,
                scrollBehavior = scrollBehavior,
                themeMode = themeMode,
                onThemeModeChange = onThemeModeChange,
                onCopyText = { label, text ->
                    copyToClipboard(context, label, text)
                    showMessage("已复制 $label")
                },
            )
        }

        val detail = selectedSpec
        OverlayDialog(
            title = detail?.title,
            summary = detail?.packageName,
            show = detail != null,
            onDismissRequest = { selectedSpec = null },
        ) {
            if (detail != null) {
                Text(
                    text = detail.summary,
                    style = MiuixTheme.textStyles.body2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
                Spacer(modifier = Modifier.height(12.dp))
                Card(
                    colors = CardDefaults.defaultColors(
                        color = MiuixTheme.colorScheme.secondaryContainer,
                    ),
                    insideMargin = PaddingValues(14.dp),
                ) {
                    Text(
                        text = "DexKit 动态字节码匹配规则",
                        style = MiuixTheme.textStyles.headline2,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    detail.dexKitRules.forEachIndexed { index, rule ->
                        Text(
                            text = "${index + 1}. $rule",
                            style = MiuixTheme.textStyles.body2,
                            modifier = Modifier.padding(vertical = 3.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (service != null && detail.packageName !in approvedScopes) {
                        TextButton(
                            text = "申请作用域",
                            onClick = {
                                requestScopes(listOf(detail.packageName))
                                selectedSpec = null
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    TextButton(
                        text = "关闭",
                        onClick = { selectedSpec = null },
                        colors = ButtonDefaults.textButtonColorsPrimary(),
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun StatusTab(
    paddingValues: PaddingValues,
    scrollBehavior: ScrollBehavior,
    service: XposedService?,
    supportsRemotePrefs: Boolean,
    approvedScopes: Set<String>,
    runningProcessNames: Set<String>,
    masterEnabled: Boolean,
    verboseLog: Boolean,
    onRefresh: () -> Unit,
    onMasterEnabledChange: (Boolean) -> Unit,
    onVerboseLogChange: (Boolean) -> Unit,
    onRequestMissingScopes: () -> Unit,
    onHotReload: () -> Unit,
    onOpenScopesTab: () -> Unit,
) {
    val coroutineScope = rememberCoroutineScope()
    var isRefreshing by remember { mutableStateOf(false) }
    val pullToRefreshState = rememberPullToRefreshState()

    val approvedModuleCount = ScopeCatalog.ALL.count { it.packageName in approvedScopes }
    val missingRequiredCount = ScopeCatalog.ALL.count { !it.optional && it.packageName !in approvedScopes }
    val missingTotalCount = ScopeCatalog.ALL.size - approvedModuleCount

    PullToRefresh(
        isRefreshing = isRefreshing,
        onRefresh = {
            isRefreshing = true
            coroutineScope.launch {
                onRefresh()
                delay(400L)
                isRefreshing = false
            }
        },
        pullToRefreshState = pullToRefreshState,
        topAppBarScrollBehavior = scrollBehavior,
        contentPadding = paddingValues,
        refreshTexts = listOf("下拉刷新", "松开刷新", "正在刷新...", "刷新完成"),
    ) {
        LazyColumn(
            contentPadding = PaddingValues(
                top = paddingValues.calculateTopPadding() + 8.dp,
                bottom = paddingValues.calculateBottomPadding() + 16.dp,
                start = 12.dp,
                end = 12.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            item {
                ActivationCard(
                    service = service,
                    missingRequiredCount = missingRequiredCount,
                    onRequestMissingScopes = onRequestMissingScopes,
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    StatCard(
                        title = "已授权作用域",
                        value = "$approvedModuleCount / ${ScopeCatalog.ALL.size}",
                        hint = when {
                            service == null -> "等待连接"
                            missingTotalCount > 0 -> "点击补全 $missingTotalCount 项"
                            else -> "查看全部作用域"
                        },
                        enabled = true,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            if (service != null && missingTotalCount > 0) {
                                onRequestMissingScopes()
                            } else {
                                onOpenScopesTab()
                            }
                        },
                    )
                    StatCard(
                        title = "活跃目标进程",
                        value = "${runningProcessNames.size}",
                        hint = when {
                            service != null && service.apiVersion >= XposedService.API_102 && runningProcessNames.isNotEmpty() ->
                                "点击热重载模块"
                            service != null -> "随目标进程启动"
                            else -> "未连接"
                        },
                        enabled = service != null,
                        modifier = Modifier.weight(1f),
                        onClick = onHotReload,
                    )
                }
            }

            item {
                SmallTitle(text = "实时策略控制")
                Card {
                    SwitchPreference(
                        title = "全局启用隐私拦截",
                        summary = if (supportsRemotePrefs) {
                            "通过 Xposed RemotePreferences 实时生效，无需重启目标进程"
                        } else {
                            "需要框架支持 PROP_CAP_REMOTE（未绑定时按默认开启拦截）"
                        },
                        checked = masterEnabled,
                        onCheckedChange = onMasterEnabledChange,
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
                        title = "输出拦截命中日志",
                        summary = "记录前 3 次及每 50 次拦截详情到 logcat (tag: OplusPrivacyGuard)",
                        checked = verboseLog,
                        onCheckedChange = onVerboseLogChange,
                        startAction = {
                            Icon(
                                imageVector = MiuixIcons.Info,
                                contentDescription = null,
                                tint = MiuixTheme.colorScheme.onBackground,
                                modifier = Modifier.padding(end = 14.dp),
                            )
                        },
                    )
                }
            }

            item {
                SmallTitle(text = "设备与环境信息")
                EnvironmentInfoCard(service = service)
            }
        }
    }
}

@Composable
private fun ActivationCard(
    service: XposedService?,
    missingRequiredCount: Int,
    onRequestMissingScopes: () -> Unit,
) {
    val isDark = MiuixTheme.colorScheme.background.luminance() < 0.5f
    val needsScopeFix = service != null && missingRequiredCount > 0

    val containerColor = when {
        service == null -> if (isDark) Color(0xFF341414) else Color(0xFFFFE5E3)
        needsScopeFix -> if (isDark) Color(0xFF36290E) else Color(0xFFFFF3D6)
        else -> if (isDark) Color(0xFF17351F) else Color(0xFFDFFAE4)
    }
    val textColor = MiuixTheme.colorScheme.onSurface
    val iconColor = when {
        service == null -> Color(0xFFFF5A52).copy(alpha = 0.78f)
        needsScopeFix -> Color(0xFFF59E0B).copy(alpha = 0.80f)
        else -> Color(0xFF36D167).copy(alpha = 0.78f)
    }
    val iconRes = when {
        service == null -> R.drawable.ic_status_inactive
        needsScopeFix -> R.drawable.ic_status_warning
        else -> R.drawable.ic_status_active
    }
    val title = when {
        service == null -> "未激活"
        needsScopeFix -> "作用域未齐全"
        else -> "已激活"
    }
    val line1 = when {
        service == null -> "Xposed 服务未连接"
        needsScopeFix -> "${service.frameworkName} ${service.frameworkVersion} (API ${service.apiVersion})"
        else -> "${service.frameworkName} ${service.frameworkVersion} (${service.frameworkVersionCode})"
    }
    val line2 = when {
        service == null -> "请在管理器中启用模块并勾选作用域"
        needsScopeFix -> "缺少 $missingRequiredCount 个必选作用域 · 点击一键补全"
        else -> "API ${service.apiVersion} · 隐私拦截运行中"
    }

    val cardContent: @Composable () -> Unit = {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(112.dp)
                .clipToBounds(),
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = iconColor,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 28.dp, y = 24.dp)
                    .size(116.dp),
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(18.dp),
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = title,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = textColor,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = line1,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = textColor.copy(alpha = 0.88f),
                )
                Text(
                    text = line2,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = textColor.copy(alpha = 0.72f),
                )
            }
        }
    }

    if (needsScopeFix) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            insideMargin = PaddingValues(0.dp),
            colors = CardDefaults.defaultColors(
                color = containerColor,
                contentColor = textColor,
            ),
            pressFeedbackType = PressFeedbackType.Sink,
            showIndication = true,
            onClick = onRequestMissingScopes,
        ) {
            cardContent()
        }
    } else {
        Card(
            modifier = Modifier.fillMaxWidth(),
            insideMargin = PaddingValues(0.dp),
            colors = CardDefaults.defaultColors(
                color = containerColor,
                contentColor = textColor,
            ),
        ) {
            cardContent()
        }
    }
}

@Composable
private fun StatCard(
    title: String,
    value: String,
    hint: String,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Card(
        modifier = modifier,
        insideMargin = PaddingValues(16.dp),
        pressFeedbackType = if (enabled) PressFeedbackType.Tilt else PressFeedbackType.None,
        showIndication = enabled,
        enabled = enabled,
        onClick = onClick,
    ) {
        Text(
            text = title,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            fontSize = 24.sp,
            fontWeight = FontWeight.SemiBold,
            color = MiuixTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = hint,
            fontSize = 12.sp,
            color = MiuixTheme.colorScheme.primary.takeIf { enabled }
                ?: MiuixTheme.colorScheme.onSurfaceVariantSummary,
        )
    }
}

@Composable
private fun EnvironmentInfoCard(service: XposedService?) {
    val frameworkDesc = if (service != null) {
        "${service.frameworkName} ${service.frameworkVersion} (${service.frameworkVersionCode}) · API ${service.apiVersion}"
    } else {
        "未连接"
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        insideMargin = PaddingValues(16.dp),
    ) {
        InfoRow("模块版本", "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
        InfoRow("Xposed 框架", frameworkDesc)
        InfoRow("系统版本", "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
        InfoRow("系统版本号", Build.VERSION.INCREMENTAL.ifBlank { "-" })
        InfoRow("设备型号", Build.MODEL.ifBlank { "-" }, bottomPadding = 0.dp)
    }
}

@Composable
private fun InfoRow(
    title: String,
    content: String,
    bottomPadding: Dp = 16.dp,
) {
    Text(
        text = title,
        fontSize = 15.sp,
        fontWeight = FontWeight.Medium,
        color = MiuixTheme.colorScheme.onSurface,
    )
    Text(
        text = content,
        fontSize = 13.sp,
        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        modifier = Modifier.padding(top = 2.dp, bottom = bottomPadding),
    )
}

@Composable
private fun ScopesTab(
    paddingValues: PaddingValues,
    scrollBehavior: ScrollBehavior,
    approvedScopes: Set<String>,
    runningProcessNames: Set<String>,
    scopeSwitchStates: Map<String, Boolean>,
    onScopeToggle: (String, Boolean) -> Unit,
    onOpenDetails: (ScopeSpec) -> Unit,
) {
    var categoryIndex by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var searchExpanded by remember { mutableStateOf(false) }

    val tabTitles = remember {
        listOf("全部", "埋点", "广告", "AI", "诊断")
    }

    val filteredScopes = remember(categoryIndex, searchQuery) {
        val selectedCategory = if (categoryIndex == 0) null else ScopeCategory.entries[categoryIndex - 1]
        val q = searchQuery.trim().lowercase()
        ScopeCatalog.ALL.filter { spec ->
            val catOk = selectedCategory == null || spec.category == selectedCategory
            val queryOk = q.isEmpty() ||
                spec.packageName.lowercase().contains(q) ||
                spec.title.lowercase().contains(q) ||
                spec.summary.lowercase().contains(q)
            catOk && queryOk
        }
    }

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
                        query = searchQuery,
                        onQueryChange = { searchQuery = it },
                        onSearch = { searchExpanded = false },
                        expanded = searchExpanded,
                        onExpandedChange = { searchExpanded = it },
                        label = "搜索包名或拦截项",
                    )
                },
                expanded = searchExpanded,
                onExpandedChange = { searchExpanded = it },
            ) {
                // Results are dynamically filtered in the main list below.
            }
        }

        item {
            TabRowWithContour(
                tabs = tabTitles,
                selectedTabIndex = categoryIndex,
                onTabSelected = { categoryIndex = it },
                modifier = Modifier.fillMaxWidth(),
            )
        }

        items(filteredScopes, key = { it.packageName }) { spec ->
            val isApproved = spec.packageName in approvedScopes
            val isRunning = runningProcessNames.any { proc ->
                proc == spec.packageName || proc.startsWith("${spec.packageName}:")
            }
            val statusBadge = buildString {
                append(spec.packageName)
                if (spec.optional) append(" · 可选")
                if (isRunning) {
                    append(" · 运行中")
                } else if (isApproved) {
                    append(" · 已授权")
                } else if (approvedScopes.isNotEmpty()) {
                    append(" · 未勾选")
                }
            }
            val checked = scopeSwitchStates[spec.packageName] ?: spec.defaultEnabled

            Card {
                SwitchPreference(
                    title = spec.title,
                    summary = "$statusBadge\n${spec.summary}",
                    checked = checked,
                    onCheckedChange = { onScopeToggle(spec.packageName, it) },
                )
                HorizontalDivider()
                ArrowPreference(
                    title = "查看 DexKit 动态匹配规则 (${spec.dexKitRules.size})",
                    onClick = { onOpenDetails(spec) },
                )
            }
        }

        if (filteredScopes.isEmpty()) {
            item {
                Card(insideMargin = PaddingValues(20.dp)) {
                    Text(
                        text = "没有匹配的作用域组件",
                        style = MiuixTheme.textStyles.body1,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsTab(
    paddingValues: PaddingValues,
    scrollBehavior: ScrollBehavior,
    themeMode: Int,
    onThemeModeChange: (Int) -> Unit,
    onCopyText: (String, String) -> Unit,
) {
    val themeOptions = remember {
        listOf("跟随系统", "浅色模式", "深色模式", "Monet 动态配色")
    }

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
            SmallTitle(text = "外观与主题")
            Card {
                OverlayDropdownPreference(
                    title = "配色模式",
                    summary = "基于 Miuix 0.9.4 ThemeController 实时切换",
                    items = themeOptions,
                    selectedIndex = themeMode.coerceIn(0, themeOptions.lastIndex),
                    onSelectedIndexChange = onThemeModeChange,
                )
            }
        }

        item {
            SmallTitle(text = "ADB / Root 协同治理")
            Card {
                ArrowPreference(
                    title = "复制 Logcat 拦截日志命令",
                    summary = CMD_LOGCAT,
                    startAction = {
                        Icon(
                            imageVector = MiuixIcons.Copy,
                            contentDescription = null,
                            tint = MiuixTheme.colorScheme.onBackground,
                            modifier = Modifier.padding(end = 14.dp),
                        )
                    },
                    onClick = { onCopyText("Logcat 过滤命令", CMD_LOGCAT) },
                )
                HorizontalDivider()
                ArrowPreference(
                    title = "复制系统隐私开关收敛命令",
                    summary = "关闭系统 Settings 中用户体验、广告授权、未知安装包上传等开关",
                    startAction = {
                        Icon(
                            imageVector = MiuixIcons.Lock,
                            contentDescription = null,
                            tint = MiuixTheme.colorScheme.onBackground,
                            modifier = Modifier.padding(end = 14.dp),
                        )
                    },
                    onClick = { onCopyText("系统隐私开关命令", CMD_SYSTEM_SETTINGS) },
                )
                HorizontalDivider()
                ArrowPreference(
                    title = "复制安全冻结组件命令",
                    summary = "停用系统广告、自注册、锁屏杂志与游戏中心",
                    startAction = {
                        Icon(
                            imageVector = MiuixIcons.Refresh,
                            contentDescription = null,
                            tint = MiuixTheme.colorScheme.onBackground,
                            modifier = Modifier.padding(end = 14.dp),
                        )
                    },
                    onClick = { onCopyText("安全冻结命令", CMD_DISABLE_BLOAT) },
                )
            }
        }

        item {
            SmallTitle(text = "关于模块")
            Card {
                BasicComponent(
                    title = "版本",
                    summary = "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                )
                HorizontalDivider()
                BasicComponent(
                    title = "技术栈",
                    summary = "Kotlin · libxposed API 102 · DexKit 2.3.1 · Miuix 0.9.4",
                )
                HorizontalDivider()
                BasicComponent(
                    title = "逆向基准机型",
                    summary = "realme RMX8899 / RMX8899_16.0.9.410(CN01)",
                )
            }
        }
    }
}

private fun copyToClipboard(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    cm.setPrimaryClip(ClipData.newPlainText(label, text))
}
