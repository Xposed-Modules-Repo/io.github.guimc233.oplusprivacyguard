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
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import top.yukonga.miuix.kmp.basic.Switch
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
        mutableStateOf(
            remotePrefs?.getBoolean(PrefsKeys.KEY_MASTER_ENABLED, PrefsKeys.DEFAULT_MASTER_ENABLED)
                ?: PrefsKeys.DEFAULT_MASTER_ENABLED,
        )
    }
    var verboseLog by remember(remotePrefs) {
        mutableStateOf(
            remotePrefs?.getBoolean(PrefsKeys.KEY_VERBOSE_LOG, PrefsKeys.DEFAULT_VERBOSE_LOG)
                ?: PrefsKeys.DEFAULT_VERBOSE_LOG,
        )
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
            masterEnabled = prefs.getBoolean(
                PrefsKeys.KEY_MASTER_ENABLED,
                PrefsKeys.DEFAULT_MASTER_ENABLED,
            )
            verboseLog = prefs.getBoolean(
                PrefsKeys.KEY_VERBOSE_LOG,
                PrefsKeys.DEFAULT_VERBOSE_LOG,
            )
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
        if (remotePrefs == null) {
            showMessage("未连接远程配置服务，仅本地预览状态已变更")
        }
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
                        approvedScopes = approvedScopes,
                        runningProcessNames = runningProcessNames,
                        masterEnabled = masterEnabled,
                        onRefresh = ::refreshAllState,
                        onRequestMissingScopes = {
                            val missing = ScopeCatalog.ALL.map { it.packageName }
                                .filter { it !in approvedScopes }
                            requestScopes(missing)
                        },
                        onOpenScopesTab = { animateToTab(1) },
                        onOpenSettingsTab = { animateToTab(2) },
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
                        service = service,
                        approvedScopes = approvedScopes,
                        runningProcessNames = runningProcessNames,
                        hitStats = hitStats,
                        scopeSwitchStates = scopeSwitchStates,
                        onScopeToggle = ::updateScopeEnabled,
                        onRequestScope = { pkg -> requestScopes(listOf(pkg)) },
                    )

                    else -> SettingsTab(
                        paddingValues = paddingValues,
                        scrollBehavior = scrollBehavior,
                        supportsRemotePrefs = supportsRemotePrefs,
                        masterEnabled = masterEnabled,
                        verboseLog = verboseLog,
                        todayHits = hitStats.todayHits,
                        totalHits = hitStats.totalHits,
                        themeMode = themeMode,
                        onMasterEnabledChange = ::updateMasterEnabled,
                        onVerboseLogChange = ::updateVerboseLog,
                        onResetHitsRequest = { showResetHitsDialog = true },
                        onThemeModeChange = onThemeModeChange,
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
            summary = "确定清空今日（${hitStats.todayHits} 次）及累计（${hitStats.totalHits} 次）隐私拦截统计记录吗？",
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
    approvedScopes: Set<String>,
    runningProcessNames: Set<String>,
    masterEnabled: Boolean,
    onRefresh: () -> Unit,
    onRequestMissingScopes: () -> Unit,
    onOpenScopesTab: () -> Unit,
    onOpenSettingsTab: () -> Unit,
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
    val todayHitPkgCount = hitStats.todayPerPackage.count { it.value > 0L }
    val hasAnyHits = hitStats.totalHits > 0L || hitStats.todayHits > 0L

    val animatedTodayHits by animateIntAsState(
        targetValue = hitStats.todayHits.coerceAtMost(Int.MAX_VALUE.toLong()).toInt(),
        animationSpec = tween(durationMillis = 450, easing = FastOutSlowInEasing),
        label = "todayHitsAnim",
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
                    masterEnabled = masterEnabled,
                    onRequestMissingScopes = onRequestMissingScopes,
                )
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
                        pressFeedbackType = PressFeedbackType.Sink,
                        showIndication = true,
                        onClick = onOpenSettingsTab,
                    ) {
                        Text(
                            text = "全局隐私拦截已暂停：所有作用域当前放行原始逻辑，点击前往设置恢复。",
                            fontSize = 13.sp,
                            color = MiuixTheme.colorScheme.onSurface,
                        )
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    HeroHitsCard(
                        todayHits = animatedTodayHits,
                        totalHits = hitStats.totalHits,
                        todayHitPkgCount = todayHitPkgCount,
                        runningCount = animatedRunningCount,
                        canReset = hasAnyHits,
                        onClick = onOpenScopesTab,
                        onLongPress = if (hasAnyHits) onResetHitsRequest else null,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    )

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        CompactBentoCard(
                            title = "已授权作用域",
                            value = "$animatedApprovedCount / ${ScopeCatalog.ALL.size}",
                            hint = when {
                                service == null -> "等待连接 Xposed"
                                missingTotalCount > 0 -> "点击补全 $missingTotalCount 项"
                                else -> "全部作用域就绪"
                            },
                            highlightHint = service != null && missingTotalCount > 0,
                            onClick = {
                                if (service != null && missingTotalCount > 0) {
                                    onRequestMissingScopes()
                                } else {
                                    onOpenScopesTab()
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                        )

                        CompactBentoCard(
                            title = "重启作用域",
                            value = when (shizukuStatus) {
                                ShizukuStatus.READY -> "Shizuku 就绪"
                                ShizukuStatus.NO_PERMISSION -> "Shizuku 待授权"
                                ShizukuStatus.NOT_RUNNING -> "Shizuku 未运行"
                            },
                            hint = when (shizukuStatus) {
                                ShizukuStatus.READY -> "强行停止并重载目标应用"
                                ShizukuStatus.NO_PERMISSION -> "点击申请 Shizuku 权限"
                                ShizukuStatus.NOT_RUNNING -> "请先启动 Shizuku 服务"
                            },
                            highlightHint = shizukuStatus != ShizukuStatus.NOT_RUNNING,
                            onClick = onShizukuAction,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                        )
                    }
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
    masterEnabled: Boolean,
    onRequestMissingScopes: () -> Unit,
) {
    val isDark = MiuixTheme.colorScheme.background.luminance() < 0.5f
    val needsScopeFix = service != null && missingRequiredCount > 0

    val targetContainerColor = when {
        service == null -> if (isDark) Color(0xFF341414) else Color(0xFFFFE5E3)
        needsScopeFix || !masterEnabled -> if (isDark) Color(0xFF36290E) else Color(0xFFFFF3D6)
        else -> if (isDark) Color(0xFF17351F) else Color(0xFFDFFAE4)
    }
    val targetIconColor = when {
        service == null -> Color(0xFFFF5A52).copy(alpha = 0.78f)
        needsScopeFix || !masterEnabled -> Color(0xFFF59E0B).copy(alpha = 0.80f)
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
        needsScopeFix || !masterEnabled -> R.drawable.ic_status_warning
        else -> R.drawable.ic_status_active
    }
    val title = when {
        service == null -> "未激活"
        needsScopeFix -> "作用域未齐全"
        !masterEnabled -> "已激活（已暂停）"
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
        !masterEnabled -> "全局拦截开关已关闭 · 前往「设置」恢复"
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
private fun HeroHitsCard(
    todayHits: Int,
    totalHits: Long,
    todayHitPkgCount: Int,
    runningCount: Int,
    canReset: Boolean,
    onClick: () -> Unit,
    onLongPress: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier,
        insideMargin = PaddingValues(16.dp),
        pressFeedbackType = PressFeedbackType.Tilt,
        showIndication = true,
        onClick = onClick,
        onLongPress = onLongPress,
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Text(
                text = "今日拦截请求",
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = todayHits.toString(),
                fontSize = 34.sp,
                fontWeight = FontWeight.Bold,
                color = MiuixTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.weight(1f))
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = if (totalHits > 0L) {
                    "覆盖 $todayHitPkgCount 个组件 · 累计 $totalHits"
                } else {
                    "活跃进程 $runningCount · 实时统计命中"
                },
                fontSize = 12.sp,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = if (canReset) "点击查看明细 · 长按清零" else "点击查看作用域明细",
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = MiuixTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun CompactBentoCard(
    title: String,
    value: String,
    hint: String,
    highlightHint: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier,
        insideMargin = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        pressFeedbackType = PressFeedbackType.Tilt,
        showIndication = true,
        onClick = onClick,
    ) {
        Text(
            text = title,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Medium,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = value,
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
            color = MiuixTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = hint,
            fontSize = 11.5.sp,
            color = MiuixTheme.colorScheme.primary.takeIf { highlightHint }
                ?: MiuixTheme.colorScheme.onSurfaceVariantSummary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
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
                val active = runningProcessNames.any { p ->
                    p == spec.packageName || p.startsWith("${spec.packageName}:")
                }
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
                                StatusPill(
                                    text = "核心",
                                    containerColor = MiuixTheme.colorScheme.secondaryContainer,
                                    contentColor = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                )
                            } else if (active) {
                                StatusPill(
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
        insideMargin = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
    ) {
        InfoRow("模块版本", "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
        HorizontalDivider()
        InfoRow("Xposed 框架", frameworkDesc)
        HorizontalDivider()
        InfoRow("系统版本", "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
        HorizontalDivider()
        InfoRow("系统构建", Build.VERSION.INCREMENTAL.ifBlank { "-" })
        HorizontalDivider()
        InfoRow("设备型号", Build.MODEL.ifBlank { "-" })
    }
}

@Composable
private fun InfoRow(
    title: String,
    content: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = MiuixTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = content,
            fontSize = 13.sp,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ScopesTab(
    paddingValues: PaddingValues,
    scrollBehavior: ScrollBehavior,
    service: XposedService?,
    approvedScopes: Set<String>,
    runningProcessNames: Set<String>,
    hitStats: HitStats,
    scopeSwitchStates: Map<String, Boolean>,
    onScopeToggle: (String, Boolean) -> Unit,
    onRequestScope: (String) -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val isDark = MiuixTheme.colorScheme.background.luminance() < 0.5f
    var categoryIndex by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var searchExpanded by remember { mutableStateOf(false) }

    val tabTitles = remember {
        listOf("全部", "埋点", "广告", "AI", "工具")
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
                        label = "搜索包名或拦截组件 (${ScopeCatalog.ALL.size})",
                    )
                },
                expanded = searchExpanded,
                onExpandedChange = { searchExpanded = it },
            ) {
                // Results are filtered inline below.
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
            val todayPkgHits = hitStats.todayPerPackage[spec.packageName] ?: 0L
            val totalPkgHits = hitStats.perPackage[spec.packageName] ?: 0L
            val checked = scopeSwitchStates[spec.packageName] ?: spec.defaultEnabled

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .animateItem(),
                insideMargin = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                pressFeedbackType = PressFeedbackType.Sink,
                showIndication = true,
                onClick = {
                    if (service != null && !isApproved) {
                        onRequestScope(spec.packageName)
                    } else {
                        val next = !checked
                        haptic.performHapticFeedback(
                            if (next) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff,
                        )
                        onScopeToggle(spec.packageName, next)
                    }
                },
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AppIconImage(
                        packageName = spec.packageName,
                        fallbackLabel = spec.title,
                        size = 42.dp,
                        cornerRadius = 11.dp,
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = spec.title,
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MiuixTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            if (isRunning) {
                                StatusPill(
                                    text = "运行中",
                                    containerColor = Color(0xFF16A34A).copy(alpha = if (isDark) 0.24f else 0.14f),
                                    contentColor = if (isDark) Color(0xFF4ADE80) else Color(0xFF15803D),
                                )
                            } else if (service != null && !isApproved) {
                                StatusPill(
                                    text = "未勾选",
                                    containerColor = Color(0xFFF59E0B).copy(alpha = if (isDark) 0.24f else 0.16f),
                                    contentColor = if (isDark) Color(0xFFFBBF24) else Color(0xFFB45309),
                                )
                            }
                            if (spec.optional) {
                                StatusPill(
                                    text = "可选",
                                    containerColor = MiuixTheme.colorScheme.secondaryContainer,
                                    contentColor = MiuixTheme.colorScheme.onSurfaceVariantSummary,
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
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            if (todayPkgHits > 0L) {
                                StatusPill(
                                    text = "今日 $todayPkgHits",
                                    containerColor = MiuixTheme.colorScheme.primary.copy(alpha = 0.14f),
                                    contentColor = MiuixTheme.colorScheme.primary,
                                )
                            } else if (totalPkgHits > 0L) {
                                StatusPill(
                                    text = "累计 $totalPkgHits",
                                    containerColor = MiuixTheme.colorScheme.secondaryContainer,
                                    contentColor = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                )
                            }
                        }

                        Text(
                            text = spec.summary,
                            fontSize = 12.5.sp,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Switch(
                        checked = checked,
                        onCheckedChange = { next ->
                            haptic.performHapticFeedback(
                                if (next) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff,
                            )
                            onScopeToggle(spec.packageName, next)
                        },
                    )
                }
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
private fun StatusPill(
    text: String,
    containerColor: Color,
    contentColor: Color,
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(containerColor)
            .padding(horizontal = 6.dp, vertical = 2.dp),
    ) {
        Text(
            text = text,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Medium,
            color = contentColor,
            maxLines = 1,
        )
    }
}

@Composable
private fun SettingsTab(
    paddingValues: PaddingValues,
    scrollBehavior: ScrollBehavior,
    supportsRemotePrefs: Boolean,
    masterEnabled: Boolean,
    verboseLog: Boolean,
    todayHits: Long,
    totalHits: Long,
    themeMode: Int,
    onMasterEnabledChange: (Boolean) -> Unit,
    onVerboseLogChange: (Boolean) -> Unit,
    onResetHitsRequest: () -> Unit,
    onThemeModeChange: (Int) -> Unit,
) {
    val haptic = LocalHapticFeedback.current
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
            SmallTitle(text = "拦截策略")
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
                    summary = "默认关闭；开启后输出详情至 logcat (tag: OplusPrivacyGuard)",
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
                HorizontalDivider()
                ArrowPreference(
                    title = "清零拦截统计",
                    summary = "今日拦截 $todayHits 次 · 累计拦截 $totalHits 次",
                    onClick = onResetHitsRequest,
                )
            }
        }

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
                    title = "热重载机制",
                    summary = "模块更新时由 LSPosed 自动触发热重载 (autoHotReload)",
                )
            }
        }
    }
}
