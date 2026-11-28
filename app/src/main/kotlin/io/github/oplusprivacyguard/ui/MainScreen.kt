package io.github.oplusprivacyguard.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.libxposed.service.HotReloadResult
import io.github.libxposed.service.XposedService
import io.github.oplusprivacyguard.BuildConfig
import io.github.oplusprivacyguard.PrefsKeys
import io.github.oplusprivacyguard.model.ScopeCatalog
import io.github.oplusprivacyguard.model.ScopeCategory
import io.github.oplusprivacyguard.model.ScopeSpec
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
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SearchBar
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.SnackbarHost
import top.yukonga.miuix.kmp.basic.SnackbarHostState
import top.yukonga.miuix.kmp.basic.TabRowWithContour
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TopAppBar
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
            runCatching { service!!.getRemotePreferences(PrefsKeys.GROUP_CONFIG) }.getOrNull()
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

    val scopeSwitchStates = remember { mutableStateMapOf<String, Boolean>() }
    LaunchedEffect(remotePrefs) {
        ScopeCatalog.ALL.forEach { spec ->
            scopeSwitchStates[spec.packageName] =
                remotePrefs?.getBoolean(PrefsKeys.scopeKey(spec.packageName), spec.defaultEnabled)
                    ?: spec.defaultEnabled
        }
    }

    var approvedScopes by remember(service) {
        mutableStateOf(service?.scope?.toSet().orEmpty())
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

    fun refreshServiceSnapshot() {
        if (service == null) return
        approvedScopes = runCatching { service.scope.toSet() }.getOrDefault(approvedScopes)
        if (service.apiVersion >= XposedService.API_102) {
            runningProcessNames = runCatching {
                service.runningTargets.map { it.processName }.toSet()
            }.getOrDefault(runningProcessNames)
        }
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
                    refreshServiceSnapshot()
                    showMessage("已授权作用域 (${approved.size}): ${approved.joinToString()}")
                }

                override fun onScopeRequestFailed(message: String) {
                    refreshServiceSnapshot()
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
                    refreshServiceSnapshot()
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

    val subtitles = listOf(
        "DexKit 动态解析 · API 102",
        "已覆盖 ${ScopeCatalog.ALL.size} 个 ColorOS / realme 组件",
        "外观、Root 治理与模块信息",
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = "OplusPrivacyGuard",
                subtitle = subtitles[selectedTab],
                scrollBehavior = scrollBehavior,
                actions = {
                    if (service != null) {
                        TextButton(
                            text = "刷新",
                            onClick = {
                                refreshServiceSnapshot()
                                showMessage("已刷新服务状态")
                            },
                            modifier = Modifier.padding(end = 12.dp),
                        )
                    }
                },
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
                onMasterEnabledChange = ::updateMasterEnabled,
                onVerboseLogChange = ::updateVerboseLog,
                onRequestMissingScopes = {
                    val missing = ScopeCatalog.ALL.map { it.packageName }.filter { it !in approvedScopes }
                    requestScopes(missing)
                },
                onHotReload = ::triggerHotReload,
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
    scrollBehavior: top.yukonga.miuix.kmp.basic.ScrollBehavior,
    service: XposedService?,
    supportsRemotePrefs: Boolean,
    approvedScopes: Set<String>,
    runningProcessNames: Set<String>,
    masterEnabled: Boolean,
    verboseLog: Boolean,
    onMasterEnabledChange: (Boolean) -> Unit,
    onVerboseLogChange: (Boolean) -> Unit,
    onRequestMissingScopes: () -> Unit,
    onHotReload: () -> Unit,
) {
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
            val isActive = service != null
            Card(
                colors = CardDefaults.defaultColors(
                    color = if (isActive) {
                        MiuixTheme.colorScheme.primaryContainer
                    } else {
                        MiuixTheme.colorScheme.surfaceContainer
                    },
                ),
                insideMargin = PaddingValues(16.dp),
            ) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    Icon(
                        imageVector = if (isActive) MiuixIcons.Lock else MiuixIcons.Info,
                        contentDescription = null,
                        tint = if (isActive) {
                            MiuixTheme.colorScheme.onPrimaryContainer
                        } else {
                            MiuixTheme.colorScheme.onSurface
                        },
                        modifier = Modifier.padding(end = 12.dp, top = 2.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isActive) "模块已激活 (API ${service!!.apiVersion})" else "等待 Xposed 框架连接",
                            style = MiuixTheme.textStyles.title4,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isActive) {
                                MiuixTheme.colorScheme.onPrimaryContainer
                            } else {
                                MiuixTheme.colorScheme.onSurface
                            },
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        val desc = if (isActive) {
                            val props = buildList {
                                if ((service!!.frameworkProperties and XposedService.PROP_CAP_SYSTEM) != 0L) add("System")
                                if ((service.frameworkProperties and XposedService.PROP_CAP_REMOTE) != 0L) add("RemotePrefs")
                                if ((service.frameworkProperties and XposedService.PROP_RT_API_PROTECTION) != 0L) add("ApiProtect")
                            }.ifEmpty { listOf("Standard") }
                            "${service!!.frameworkName} ${service.frameworkVersion} (${service.frameworkVersionCode})\n" +
                                "特性: ${props.joinToString(" · ")} | 已授权 ${approvedScopes.size}/${ScopeCatalog.ALL.size} | 活跃进程 ${runningProcessNames.size}"
                        } else {
                            "请在 LSPosed 管理器中启用 OplusPrivacyGuard，勾选目标系统组件并重启对应进程或整机。"
                        }
                        Text(
                            text = desc,
                            style = MiuixTheme.textStyles.body2,
                            color = if (isActive) {
                                MiuixTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                            } else {
                                MiuixTheme.colorScheme.onSurfaceVariantSummary
                            },
                        )
                    }
                }
                if (isActive) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        val missingCount = ScopeCatalog.ALL.count { it.packageName !in approvedScopes }
                        TextButton(
                            text = if (missingCount > 0) "补全作用域 ($missingCount)" else "作用域已齐全",
                            enabled = missingCount > 0,
                            onClick = onRequestMissingScopes,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(
                            text = "热重载 (${runningProcessNames.size})",
                            enabled = service!!.apiVersion >= XposedService.API_102 && runningProcessNames.isNotEmpty(),
                            onClick = onHotReload,
                            colors = ButtonDefaults.textButtonColorsPrimary(),
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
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
            SmallTitle(text = "模块能力摘要")
            Card {
                BasicComponent(
                    title = "DexKit 2.3.1 动态字节码定位",
                    summary = "摆脱硬编码混淆类名（ne.o / fe.t / a1.a 等），系统 OTA 升级后仍依据日志与协议特征自动匹配目标方法。",
                )
                HorizontalDivider()
                BasicComponent(
                    title = "libxposed API 102 现代化入口",
                    summary = "使用 META-INF/xposed/* 声明式配置、PROTECTIVE 异常隔离及热重载生命周期管理。",
                )
                HorizontalDivider()
                BasicComponent(
                    title = "AI 剪贴板与加密通道阻断",
                    summary = "同步拦截 com.oplus.metis Epona 剪贴板后台监听与双重 Base64+AES128 剪贴板文本上传，以及小布识屏 screen-report。",
                )
            }
        }
    }
}

@Composable
private fun ScopesTab(
    paddingValues: PaddingValues,
    scrollBehavior: top.yukonga.miuix.kmp.basic.ScrollBehavior,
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
        listOf("全部") + ScopeCategory.entries.map { it.label }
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
    scrollBehavior: top.yukonga.miuix.kmp.basic.ScrollBehavior,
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
