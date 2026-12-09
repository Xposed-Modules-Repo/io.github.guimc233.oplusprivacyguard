package io.github.guimc233.oplusprivacyguard.ui.state

import android.content.Context
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import io.github.libxposed.service.XposedService
import io.github.guimc233.oplusprivacyguard.BuildConfig
import io.github.guimc233.oplusprivacyguard.HitCountStore
import io.github.guimc233.oplusprivacyguard.HitStats
import io.github.guimc233.oplusprivacyguard.PrefsKeys
import io.github.guimc233.oplusprivacyguard.ShizukuHelper
import io.github.guimc233.oplusprivacyguard.ShizukuStatus
import io.github.guimc233.oplusprivacyguard.model.ScopeCatalog
import io.github.guimc233.oplusprivacyguard.model.ScopeCategory
import io.github.guimc233.oplusprivacyguard.model.ScopeSpec
import kotlinx.coroutines.CoroutineScope

@Stable
class AppUiState(
    private val context: Context,
    private val haptic: HapticFeedback,
    @Suppress("unused") val coroutineScope: CoroutineScope,
) {
    var service by mutableStateOf<XposedService?>(null)
    var hitStats by mutableStateOf(HitStats())
    var shizukuStatus by mutableStateOf(ShizukuStatus.NOT_RUNNING)
    var uiStyle by mutableStateOf(UiStyle.MIUIX)
    var themeMode by mutableIntStateOf(0)
    var onUiStyleChange: (UiStyle) -> Unit = {}
    var onThemeModeChange: (Int) -> Unit = {}

    var pendingMessage by mutableStateOf<Pair<Int, String>?>(null)
    private var messageSeq = 0

    var supportsRemotePrefs by mutableStateOf(false)
    private var remotePrefs: SharedPreferences? = null

    var masterEnabled by mutableStateOf(PrefsKeys.DEFAULT_MASTER_ENABLED)
    var verboseLog by mutableStateOf(PrefsKeys.DEFAULT_VERBOSE_LOG)
    val scopeSwitchStates: SnapshotStateMap<String, Boolean> = mutableStateMapOf<String, Boolean>().apply {
        ScopeCatalog.ALL.forEach { spec ->
            put(spec.packageName, spec.defaultEnabled)
        }
    }

    var approvedScopes by mutableStateOf<Set<String>>(emptySet())
    var installedScopePackages by mutableStateOf<Set<String>>(ScopeCatalog.PACKAGE_NAMES)
    var runningProcessNames by mutableStateOf<Set<String>>(emptySet())

    init {
        refreshInstalledPackages()
    }

    var currentPage by mutableIntStateOf(0)
    var showRestartDialog by mutableStateOf(false)
    var showResetHitsDialog by mutableStateOf(false)
    var categoryIndex by mutableIntStateOf(0)
    var searchQuery by mutableStateOf("")

    val tabTitles: List<String> = listOf("全部", "埋点", "广告", "AI", "工具")
    val themeModeOptions: List<String> = listOf("跟随系统", "浅色", "深色", "动态配色")

    val installedModuleCount: Int
        get() = installedScopePackages.size

    val approvedModuleCount: Int
        get() = ScopeCatalog.ALL.count {
            it.packageName in installedScopePackages && it.packageName in approvedScopes
        }

    val missingRequiredCount: Int
        get() = ScopeCatalog.ALL.count {
            !it.optional &&
                it.packageName in installedScopePackages &&
                it.packageName !in approvedScopes
        }

    val missingTotalCount: Int
        get() = installedModuleCount - approvedModuleCount

    val needsScopeFix: Boolean
        get() = service != null && missingRequiredCount > 0

    val isPaused: Boolean
        get() = service != null && !needsScopeFix && !masterEnabled

    val hasAnyHits: Boolean
        get() = hitStats.totalHits > 0L || hitStats.todayHits > 0L

    val statusTitle: String
        get() = when {
            service == null -> "未激活"
            needsScopeFix -> "作用域未齐全"
            isPaused -> "已暂停"
            else -> "已激活"
        }

    val statusSubtitle: String
        get() {
            val s = service
            return when {
                s == null -> "请在管理器中启用模块"
                needsScopeFix -> "缺少 $missingRequiredCount 项必选作用域 · 点击补全"
                isPaused -> "全局拦截已关闭 · 点击开启"
                else -> "${s.frameworkName} ${s.frameworkVersion} (API ${s.apiVersion})"
            }
        }

    val statusFilterCountLine: String?
        get() = if (service == null) {
            null
        } else if (hitStats.totalHits > hitStats.todayHits) {
            "今日已执行 ${hitStats.todayHits} 次拦截 · 累计 ${hitStats.totalHits} 次"
        } else {
            "今日已执行 ${hitStats.todayHits} 次拦截"
        }

    val scopesSummaryLine: String
        get() = if (service != null && missingTotalCount > 0) {
            "$approvedModuleCount/$installedModuleCount 已授权 · 点击补全"
        } else {
            "$approvedModuleCount/$installedModuleCount 已授权 · 活跃进程 ${runningProcessNames.size}"
        }

    val shizukuSummaryLine: String
        get() = when (shizukuStatus) {
            ShizukuStatus.READY -> "Shizuku 已就绪"
            ShizukuStatus.NO_PERMISSION -> "Shizuku 未授权 · 点击申请"
            ShizukuStatus.NOT_RUNNING -> "Shizuku 未运行"
        }

    val environmentRows: List<Pair<String, String>>
        get() {
            val s = service
            val frameworkDesc = if (s != null) {
                "${s.frameworkName} ${s.frameworkVersion} (${s.frameworkVersionCode})"
            } else {
                "未连接"
            }
            return listOf(
                "版本" to "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                "框架" to frameworkDesc,
                "Android" to "${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
                "系统版本" to Build.VERSION.INCREMENTAL.ifBlank { "-" },
                "机型" to Build.MODEL.ifBlank { "-" },
            )
        }

    val filteredScopes: List<ScopeSpec>
        get() {
            val selectedCategory = if (categoryIndex == 0) null else ScopeCategory.entries[categoryIndex - 1]
            val q = searchQuery.trim().lowercase()
            return ScopeCatalog.ALL.filter { spec ->
                val catOk = selectedCategory == null || spec.category == selectedCategory
                val queryOk = q.isEmpty() ||
                    spec.packageName.lowercase().contains(q) ||
                    spec.title.lowercase().contains(q) ||
                    spec.summary.lowercase().contains(q)
                catOk && queryOk
            }
        }

    fun bindRemote(newService: XposedService?) {
        service = newService
        val remoteCap = newService != null &&
            (newService.frameworkProperties and XposedService.PROP_CAP_REMOTE) != 0L
        supportsRemotePrefs = remoteCap
        remotePrefs = if (remoteCap) {
            runCatching { newService.getRemotePreferences(PrefsKeys.GROUP_CONFIG) }.getOrNull()
        } else {
            null
        }
        refreshAllState()
    }

    fun showMessage(msg: String) {
        messageSeq++
        pendingMessage = messageSeq to msg
    }

    fun performToggleHaptic(enabled: Boolean) {
        haptic.performHapticFeedback(
            if (enabled) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff,
        )
    }

    fun performClickHaptic() {
        haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
    }

    fun performConfirmHaptic() {
        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
    }

    fun refreshAllState() {
        HitCountStore.reload(context)
        ShizukuHelper.refreshStatus()
        refreshInstalledPackages()
        val currentService = service
        approvedScopes = currentService?.let { s ->
            runCatching { s.scope.toSet() }.getOrDefault(approvedScopes)
        }.orEmpty()
        runningProcessNames = if (currentService != null && currentService.apiVersion >= XposedService.API_102) {
            runCatching { currentService.runningTargets.map { it.processName }.toSet() }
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

    private fun isPackageInstalled(packageName: String): Boolean {
        if (packageName == ScopeCatalog.ANDROID_PACKAGE) return true
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(
                    packageName,
                    PackageManager.PackageInfoFlags.of(0L),
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(packageName, 0)
            }
            true
        }.getOrDefault(false)
    }

    private fun refreshInstalledPackages(): Set<String> {
        val installed = ScopeCatalog.ALL
            .asSequence()
            .map { it.packageName }
            .filter { isPackageInstalled(it) }
            .toSet()
        installedScopePackages = installed
        return installed
    }

    fun requestMissingScopes() {
        val installed = refreshInstalledPackages()
        val missing = ScopeCatalog.ALL
            .map { it.packageName }
            .filter { it in installed && it !in approvedScopes }
        requestScopes(missing)
    }

    fun requestScope(packageName: String) {
        requestScopes(listOf(packageName))
    }

    fun requestScopes(packages: List<String>) {
        val s = service
        if (s == null) {
            showMessage("未连接 Xposed 服务")
            return
        }
        if (packages.isEmpty()) {
            showMessage("作用域均已授权")
            return
        }
        val installed = refreshInstalledPackages()
        val available = packages.filter { it in installed }
        if (available.isEmpty()) {
            showMessage(
                if (packages.size == 1) {
                    "设备未安装该应用，已跳过申请"
                } else {
                    "设备上未安装待申请的应用"
                },
            )
            return
        }
        s.requestScope(
            available,
            object : XposedService.OnScopeEventListener {
                override fun onScopeRequestApproved(approved: List<String>) {
                    refreshAllState()
                    showMessage("已授权 ${approved.size} 项")
                }

                override fun onScopeRequestFailed(message: String) {
                    refreshAllState()
                    showMessage("授权失败: $message")
                }
            },
        )
    }

    fun updateMasterEnabled(enabled: Boolean) {
        masterEnabled = enabled
        remotePrefs?.edit()?.putBoolean(PrefsKeys.KEY_MASTER_ENABLED, enabled)?.apply()
        if (remotePrefs == null) {
            showMessage("模块未激活，启用后生效")
        }
    }

    fun updateVerboseLog(enabled: Boolean) {
        verboseLog = enabled
        remotePrefs?.edit()?.putBoolean(PrefsKeys.KEY_VERBOSE_LOG, enabled)?.apply()
        if (remotePrefs == null) {
            showMessage("模块未激活，启用后生效")
        }
    }

    fun updateScopeEnabled(packageName: String, enabled: Boolean) {
        scopeSwitchStates[packageName] = enabled
        remotePrefs?.edit()?.putBoolean(PrefsKeys.scopeKey(packageName), enabled)?.apply()
        if (remotePrefs == null) {
            showMessage("模块未激活，启用后生效")
        }
    }

    fun toggleOrRequestScope(packageName: String, currentlyApproved: Boolean, currentChecked: Boolean) {
        if (service != null && !currentlyApproved) {
            requestScope(packageName)
        } else {
            val next = !currentChecked
            performToggleHaptic(next)
            updateScopeEnabled(packageName, next)
        }
    }

    fun openScopesOrRequestMissing(onOpenScopesTab: () -> Unit) {
        if (service != null && missingTotalCount > 0) {
            requestMissingScopes()
        } else {
            onOpenScopesTab()
        }
    }

    fun triggerShizukuAction() {
        when (shizukuStatus) {
            ShizukuStatus.NOT_RUNNING -> showMessage("Shizuku 未运行")
            ShizukuStatus.NO_PERMISSION -> ShizukuHelper.requestPermission()
            ShizukuStatus.READY -> showRestartDialog = true
        }
    }

    suspend fun restartSelectedPackages(packages: List<String>) {
        val result = ShizukuHelper.forceStopPackages(packages)
        showRestartDialog = false
        result
            .onSuccess { count ->
                showMessage("已停止 $count 个应用")
                refreshAllState()
            }
            .onFailure { tr ->
                showMessage("重启失败: ${tr.message ?: "未知错误"}")
            }
    }

    fun resetHits() {
        performConfirmHaptic()
        HitCountStore.reset(context)
        showResetHitsDialog = false
        showMessage("已清零")
    }

    fun isProcessRunning(packageName: String): Boolean = if (packageName == ScopeCatalog.ANDROID_PACKAGE) {
        runningProcessNames.any { proc ->
            proc == ScopeCatalog.ANDROID_PACKAGE || proc == "system" || proc == "system_server"
        }
    } else {
        runningProcessNames.any { proc ->
            proc == packageName || proc.startsWith("$packageName:")
        }
    }

    fun openExternalUrl(url: String?) {
        if (url.isNullOrBlank()) return
        runCatching {
            val intent = android.content.Intent(
                android.content.Intent.ACTION_VIEW,
                android.net.Uri.parse(url),
            ).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }.onFailure {
            showMessage("无法打开链接")
        }
    }
}

@Composable
fun rememberAppUiState(
    service: XposedService?,
    hitStats: HitStats,
    shizukuStatus: ShizukuStatus,
    uiStyle: UiStyle,
    themeMode: Int,
    resumeTick: Int,
    onUiStyleChange: (UiStyle) -> Unit,
    onThemeModeChange: (Int) -> Unit,
): AppUiState {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()

    val state = remember(context, haptic, coroutineScope) {
        AppUiState(
            context = context,
            haptic = haptic,
            coroutineScope = coroutineScope,
        )
    }

    state.hitStats = hitStats
    state.shizukuStatus = shizukuStatus
    state.uiStyle = uiStyle
    state.themeMode = themeMode
    state.onUiStyleChange = onUiStyleChange
    state.onThemeModeChange = onThemeModeChange

    LaunchedEffect(service, resumeTick) {
        state.bindRemote(service)
    }

    return state
}
