package io.github.oplusprivacyguard.ui

import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.libxposed.service.HotReloadResult
import io.github.libxposed.service.XposedService
import io.github.oplusprivacyguard.BuildConfig
import io.github.oplusprivacyguard.HitCountStore
import io.github.oplusprivacyguard.HitStats
import io.github.oplusprivacyguard.PrefsKeys
import io.github.oplusprivacyguard.R
import io.github.oplusprivacyguard.ShizukuHelper
import io.github.oplusprivacyguard.ShizukuStatus
import io.github.oplusprivacyguard.model.ScopeCatalog
import io.github.oplusprivacyguard.model.ScopeCategory
import io.github.oplusprivacyguard.model.ScopeSpec
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Checkbox
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.InputField
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.NavigationBar
import top.yukonga.miuix.kmp.basic.NavigationBarItem
import top.yukonga.miuix.kmp.basic.PullToRefresh
import top.yukonga.miuix.kmp.basic.RefreshState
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
import top.yukonga.miuix.kmp.icon.extended.Home
import top.yukonga.miuix.kmp.icon.extended.Info
import top.yukonga.miuix.kmp.icon.extended.Settings
import top.yukonga.miuix.kmp.icon.extended.Tune
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.OverlayDropdownPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.absoluteValue

@Composable
fun MainScreen(
    service: XposedService?,
    hitStats: HitStats,
    shizukuStatus: ShizukuStatus,
    themeMode: Int,
    resumeTick: Int,
    onThemeModeChange: (Int) -> Unit,
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val scrollBehavior = MiuixScrollBehavior(rememberTopAppBarState())

    val pagerState = rememberPagerState(pageCount = { 3 })
    var selectedSpec by remember { mutableStateOf<ScopeSpec?>(null) }
    var showRestartDialog by remember { mutableStateOf(false) }
    var showResetHitsDialog by remember { mutableStateOf(false) }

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
        HitCountStore.reload(context)
        ShizukuHelper.refreshStatus()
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

    fun animateToTab(page: Int) {
        haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
        coroutineScope.launch {
            pagerState.animateScrollToPage(
                page = page,
                animationSpec = spring(
                    dampingRatio = 0.85f,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            )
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
                    refreshAllState()
                    showMessage("已授权作用域 (${approved.size})")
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
            showMessage("当前框架 API ${service.apiVersion} 不支持热重载，可使用 Shizuku 重启作用域")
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
                val selectedTab = pagerState.currentPage
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { animateToTab(0) },
                    icon = MiuixIcons.Home,
                    label = "状态",
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { animateToTab(1) },
                    icon = MiuixIcons.Blocklist,
                    label = "作用域",
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { animateToTab(2) },
                    icon = MiuixIcons.Settings,
                    label = "设置",
                )
            }
        },
        snackbarHost = { SnackbarHost(state = snackbarHostState) },
    ) { paddingValues ->
        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = 1,
            modifier = Modifier.fillMaxSize(),
        ) { page ->
            val pageModifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val pageOffset = (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
                    val absOffset = pageOffset.absoluteValue.coerceIn(0f, 1f)
                    alpha = 1f - absOffset * 0.22f
                    val scale = 1f - absOffset * 0.03f
                    scaleX = scale
                    scaleY = scale
                }

            Box(modifier = pageModifier) {
                when (page) {
                    0 -> StatusTab(
                        paddingValues = paddingValues,
                        scrollBehavior = scrollBehavior,
                        service = service,
                        hitStats = hitStats,
                        shizukuStatus = shizukuStatus,
                        supportsRemotePrefs = supportsRemotePrefs,
                        approvedScopes = approvedScopes,
                        runningProcessNames = runningProcessNames,
                        masterEnabled = masterEnabled,
                        verboseLog = verboseLog,
                        onRefresh = ::refreshAllState,
                        onMasterEnabledChange = ::updateMasterEnabled,
                        onVerboseLogChange = ::updateVerboseLog,
                        onRequestMissingScopes = {
                            val missing = ScopeCatalog.ALL.map { it.packageName }
                                .filter { it !in approvedScopes }
                            requestScopes(missing)
                        },
                        onHotReload = ::triggerHotReload,
                        onOpenScopesTab = { animateToTab(1) },
                        onResetHitsRequest = { showResetHitsDialog = true },
                        onShizukuAction = {
                            when (shizukuStatus) {
                                ShizukuStatus.NOT_RUNNING -> showMessage("请先启动 Shizuku 服务后再一键重启作用域")
                                ShizukuStatus.NO_PERMISSION -> ShizukuHelper.requestPermission()
                                ShizukuStatus.READY -> showRestartDialog = true
                            }
                        },
                    )

                    1 -> ScopesTab(
                        paddingValues = paddingValues,
                        scrollBehavior = scrollBehavior,
                        approvedScopes = approvedScopes,
                        runningProcessNames = runningProcessNames,
                        hitStats = hitStats,
                        scopeSwitchStates = scopeSwitchStates,
                        onScopeToggle = ::updateScopeEnabled,
                        onOpenDetails = { selectedSpec = it },
                    )

                    else -> SettingsTab(
                        paddingValues = paddingValues,
                        scrollBehavior = scrollBehavior,
                        themeMode = themeMode,
                        onThemeModeChange = onThemeModeChange,
                    )
                }
            }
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

        RestartScopesDialog(
            show = showRestartDialog,
            approvedScopes = approvedScopes,
            runningProcessNames = runningProcessNames,
            onDismiss = { showRestartDialog = false },
            onRestarted = { count, errorMsg ->
                showRestartDialog = false
                if (errorMsg == null) {
                    showMessage("已通过 Shizuku 强行停止 $count 个目标应用")
                    refreshAllState()
                } else {
                    showMessage("Shizuku 重启失败: $errorMsg")
                }
            },
        )

        OverlayDialog(
            show = showResetHitsDialog,
            title = "清零拦截统计",
            summary = "确定清空累计的 ${hitStats.totalHits} 次隐私拦截计数记录吗？",
            onDismissRequest = { showResetHitsDialog = false },
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                TextButton(
                    text = "取消",
                    onClick = { showResetHitsDialog = false },
                    modifier = Modifier.weight(1f),
                )
                TextButton(
                    text = "清空",
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                        HitCountStore.reset(context)
                        showResetHitsDialog = false
                        showMessage("已清零拦截计数")
                    },
                    colors = ButtonDefaults.textButtonColorsPrimary(),
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun StatusTab(
    paddingValues: PaddingValues,
    scrollBehavior: ScrollBehavior,
    service: XposedService?,
    hitStats: HitStats,
    shizukuStatus: ShizukuStatus,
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
    onResetHitsRequest: () -> Unit,
    onShizukuAction: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()
    var isRefreshing by remember { mutableStateOf(false) }
    val pullToRefreshState = rememberPullToRefreshState()

    LaunchedEffect(pullToRefreshState.refreshState) {
        if (pullToRefreshState.refreshState == RefreshState.ThresholdReached) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    val approvedModuleCount = ScopeCatalog.ALL.count { it.packageName in approvedScopes }
    val missingRequiredCount = ScopeCatalog.ALL.count { !it.optional && it.packageName !in approvedScopes }
    val missingTotalCount = ScopeCatalog.ALL.size - approvedModuleCount
    val activeHitPkgCount = hitStats.perPackage.count { it.value > 0L }

    val animatedTotalHits by animateIntAsState(
        targetValue = hitStats.totalHits.coerceAtMost(Int.MAX_VALUE.toLong()).toInt(),
        animationSpec = tween(durationMillis = 450, easing = FastOutSlowInEasing),
        label = "totalHitsAnim",
    )
    val animatedApprovedCount by animateIntAsState(
        targetValue = approvedModuleCount,
        animationSpec = tween(durationMillis = 350, easing = FastOutSlowInEasing),
        label = "approvedCountAnim",
    )
    val animatedRunningCount by animateIntAsState(
        targetValue = runningProcessNames.size,
        animationSpec = tween(durationMillis = 350, easing = FastOutSlowInEasing),
        label = "runningCountAnim",
    )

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
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        StatCard(
                            title = "已拦截请求",
                            value = animatedTotalHits.toString(),
                            hint = if (activeHitPkgCount > 0) {
                                "覆盖 $activeHitPkgCount 个组件 · 长按清零"
                            } else {
                                "实时统计命中拦截"
                            },
                            enabled = true,
                            modifier = Modifier.weight(1f),
                            onClick = onOpenScopesTab,
                            onLongPress = if (hitStats.totalHits > 0L) onResetHitsRequest else null,
                        )
                        StatCard(
                            title = "已授权作用域",
                            value = "$animatedApprovedCount / ${ScopeCatalog.ALL.size}",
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
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        StatCard(
                            title = "活跃目标进程",
                            value = animatedRunningCount.toString(),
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
                        StatCard(
                            title = "一键重启作用域",
                            value = when (shizukuStatus) {
                                ShizukuStatus.READY -> "Shizuku"
                                ShizukuStatus.NO_PERMISSION -> "待授权"
                                ShizukuStatus.NOT_RUNNING -> "未运行"
                            },
                            hint = when (shizukuStatus) {
                                ShizukuStatus.READY -> "强行停止并重载目标应用"
                                ShizukuStatus.NO_PERMISSION -> "点击申请 Shizuku 权限"
                                ShizukuStatus.NOT_RUNNING -> "请先启动 Shizuku 服务"
                            },
                            enabled = true,
                            modifier = Modifier.weight(1f),
                            onClick = onShizukuAction,
                        )
                    }
                }
            }

            item {
                AnimatedVisibility(
                    visible = !masterEnabled,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically(),
                ) {
                    val isDark = MiuixTheme.colorScheme.background.luminance() < 0.5f
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        insideMargin = PaddingValues(14.dp),
                        colors = CardDefaults.defaultColors(
                            color = if (isDark) Color(0xFF36290E) else Color(0xFFFFF3D6),
                        ),
                    ) {
                        Text(
                            text = "全局隐私拦截已暂停：所有已注入作用域将放行原始逻辑，可随时在下方恢复。",
                            fontSize = 13.sp,
                            color = MiuixTheme.colorScheme.onSurface,
                        )
                    }
                }
            }

            item {
                SmallTitle(text = "实时策略控制")
                Card {
                    SwitchPreference(
                        title = "全局启用隐私拦截",
                        summary = if (supportsRemotePrefs) {
                            "通过 Xposed RemotePreferences 与 SettingsHook 实时生效"
                        } else {
                            "需要框架支持 PROP_CAP_REMOTE（未绑定时按默认开启拦截）"
                        },
                        checked = masterEnabled,
                        onCheckedChange = {
                            haptic.performHapticFeedback(
                                if (it) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff,
                            )
                            onMasterEnabledChange(it)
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
                        title = "输出拦截命中日志",
                        summary = "记录前 3 次及每 50 次拦截详情到 logcat (tag: OplusPrivacyGuard)",
                        checked = verboseLog,
                        onCheckedChange = {
                            haptic.performHapticFeedback(
                                if (it) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff,
                            )
                            onVerboseLogChange(it)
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

    val targetContainerColor = when {
        service == null -> if (isDark) Color(0xFF341414) else Color(0xFFFFE5E3)
        needsScopeFix -> if (isDark) Color(0xFF36290E) else Color(0xFFFFF3D6)
        else -> if (isDark) Color(0xFF17351F) else Color(0xFFDFFAE4)
    }
    val targetIconColor = when {
        service == null -> Color(0xFFFF5A52).copy(alpha = 0.78f)
        needsScopeFix -> Color(0xFFF59E0B).copy(alpha = 0.80f)
        else -> Color(0xFF36D167).copy(alpha = 0.78f)
    }
    val containerColor by animateColorAsState(
        targetValue = targetContainerColor,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "activationBg",
    )
    val iconColor by animateColorAsState(
        targetValue = targetIconColor,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "activationIcon",
    )
    val textColor = MiuixTheme.colorScheme.onSurface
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
        else -> "API ${service.apiVersion} · Settings 与字节码防护运行中"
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
    onLongPress: (() -> Unit)? = null,
) {
    Card(
        modifier = modifier,
        insideMargin = PaddingValues(16.dp),
        pressFeedbackType = if (enabled) PressFeedbackType.Tilt else PressFeedbackType.None,
        showIndication = enabled,
        onClick = onClick.takeIf { enabled },
        onLongPress = onLongPress,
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
private fun RestartScopesDialog(
    show: Boolean,
    approvedScopes: Set<String>,
    runningProcessNames: Set<String>,
    onDismiss: () -> Unit,
    onRestarted: (Int, String?) -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()
    val selectableTargets = remember { ScopeCatalog.ALL }
    val selected = remember { mutableStateMapOf<String, Boolean>() }
    var isRunningCmd by remember(show) { mutableStateOf(false) }

    LaunchedEffect(show, approvedScopes) {
        if (show) {
            selected.clear()
            selectableTargets.forEach { spec ->
                val defaultChecked = !spec.persistent &&
                    (approvedScopes.isEmpty() || spec.packageName in approvedScopes)
                if (defaultChecked) {
                    selected[spec.packageName] = true
                }
            }
        }
    }

    val chosenCount = selectableTargets.count { selected[it.packageName] == true }

    OverlayDialog(
        show = show,
        title = "通过 Shizuku 重启作用域",
        summary = "强制停止选中的系统应用，使其在下次拉起时重新加载最新 Hook 策略（持久化进程建议按需勾选）",
        onDismissRequest = { if (!isRunningCmd) onDismiss() },
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TextButton(
                text = "仅运行中",
                onClick = {
                    selected.clear()
                    selectableTargets.forEach { spec ->
                        val active = runningProcessNames.any { p ->
                            p == spec.packageName || p.startsWith("${spec.packageName}:")
                        }
                        if (active && !spec.persistent) {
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
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(enabled = !isRunningCmd, role = Role.Checkbox) {
                            selected[spec.packageName] = !checked
                        }
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (spec.persistent) "${spec.title} (核心)" else spec.title,
                            style = MiuixTheme.textStyles.headline2,
                            color = MiuixTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = spec.packageName,
                            style = MiuixTheme.textStyles.footnote1,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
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
                onClick = { if (!isRunningCmd) onDismiss() },
                modifier = Modifier.weight(1f),
            )
            TextButton(
                text = if (isRunningCmd) "执行中..." else "立即重启 ($chosenCount)",
                enabled = !isRunningCmd && chosenCount > 0,
                colors = ButtonDefaults.textButtonColorsPrimary(),
                onClick = {
                    val packages = selectableTargets
                        .filter { selected[it.packageName] == true }
                        .map { it.packageName }
                    isRunningCmd = true
                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                    coroutineScope.launch {
                        val result = ShizukuHelper.forceStopPackages(packages)
                        isRunningCmd = false
                        result
                            .onSuccess { count -> onRestarted(count, null) }
                            .onFailure { tr -> onRestarted(0, tr.message ?: "未知错误") }
                    }
                },
                modifier = Modifier.weight(1f),
            )
        }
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
    hitStats: HitStats,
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
            val pkgHits = hitStats.perPackage[spec.packageName] ?: 0L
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
                if (pkgHits > 0L) {
                    append(" · 已拦截 $pkgHits 次")
                }
            }
            val checked = scopeSwitchStates[spec.packageName] ?: spec.defaultEnabled

            Card(modifier = Modifier.animateItem()) {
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
            SmallTitle(text = "关于模块")
            Card {
                BasicComponent(
                    title = "版本",
                    summary = "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                )
                HorizontalDivider()
                BasicComponent(
                    title = "技术栈",
                    summary = "Kotlin · libxposed API 102 · DexKit 2.3.1 · Shizuku · Miuix 0.9.4",
                )
                HorizontalDivider()
                BasicComponent(
                    title = "作用域覆盖",
                    summary = "共 ${ScopeCatalog.ALL.size} 个 ColorOS / realme UI 系统组件（含 Settings 开关虚拟化）",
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
