package io.github.guimc233.oplusprivacyguard

import android.content.pm.PackageManager
import io.github.guimc233.oplusprivacyguard.model.ScopeCatalog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import rikka.shizuku.Shizuku
import rikka.shizuku.ShizukuRemoteProcess
import java.lang.reflect.Method
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Connection and authorization state of Shizuku / Sui service.
 */
enum class ShizukuStatus {
    NOT_RUNNING,
    NO_PERMISSION,
    READY,
}

/**
 * Shizuku SDK integration for restarting target scope processes cleanly without ADB shell commands.
 */
object ShizukuHelper {

    private val packageNameRegex = Regex("^[a-zA-Z0-9._]+$")
    private val initialized = AtomicBoolean(false)

    private val _statusFlow = MutableStateFlow(ShizukuStatus.NOT_RUNNING)
    val statusFlow: StateFlow<ShizukuStatus> = _statusFlow.asStateFlow()

    private val newProcessMethod: Method? by lazy {
        runCatching {
            Shizuku::class.java.getDeclaredMethod(
                "newProcess",
                Array<String>::class.java,
                Array<String>::class.java,
                String::class.java,
            ).apply {
                isAccessible = true
            }
        }.getOrNull()
    }

    private val binderReceivedListener = Shizuku.OnBinderReceivedListener {
        refreshStatus()
    }

    private val binderDeadListener = Shizuku.OnBinderDeadListener {
        _statusFlow.value = ShizukuStatus.NOT_RUNNING
    }

    private val permissionResultListener =
        Shizuku.OnRequestPermissionResultListener { _, grantResult ->
            _statusFlow.value = if (grantResult == PackageManager.PERMISSION_GRANTED) {
                ShizukuStatus.READY
            } else {
                refreshStatusNow()
            }
        }

    fun init() {
        if (!initialized.compareAndSet(false, true)) {
            return
        }
        Shizuku.addBinderReceivedListenerSticky(binderReceivedListener)
        Shizuku.addBinderDeadListener(binderDeadListener)
        Shizuku.addRequestPermissionResultListener(permissionResultListener)
        refreshStatus()
    }

    fun refreshStatus() {
        _statusFlow.value = refreshStatusNow()
    }

    fun requestPermission(requestCode: Int = 1001) {
        runCatching {
            if (Shizuku.pingBinder()) {
                Shizuku.requestPermission(requestCode)
            } else {
                _statusFlow.value = ShizukuStatus.NOT_RUNNING
            }
        }
    }

    suspend fun forceStopPackages(packages: List<String>): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val validPackages = packages.map { it.trim() }
                .filter {
                    it.isNotEmpty() &&
                        it != ScopeCatalog.ANDROID_PACKAGE &&
                        packageNameRegex.matches(it)
                }
                .distinct()
            require(validPackages.isNotEmpty()) { "未选择有效的可重启应用（系统框架需重启设备）" }

            if (!Shizuku.pingBinder()) {
                _statusFlow.value = ShizukuStatus.NOT_RUNNING
                error("Shizuku 服务未运行")
            }
            if (Shizuku.isPreV11()) {
                error("请更新 Shizuku 至 v11 及以上版本")
            }
            if (Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) {
                _statusFlow.value = ShizukuStatus.NO_PERMISSION
                error("未获得 Shizuku 授权")
            }

            val method = requireNotNull(newProcessMethod) { "Shizuku newProcess 不可用" }
            val isRoot = runCatching { Shizuku.getUid() == 0 }.getOrDefault(false)
            val script = validPackages.joinToString("; ") { pkg ->
                if (isRoot) {
                    "am force-stop $pkg; killall $pkg >/dev/null 2>&1 || true"
                } else {
                    "am force-stop $pkg"
                }
            }

            val proc = method.invoke(null, arrayOf("sh", "-c", script), null, null) as ShizukuRemoteProcess
            try {
                val errText = proc.errorStream.bufferedReader().use { it.readText().trim() }
                proc.inputStream.bufferedReader().use { it.readText() }
                val exit = proc.waitFor()
                if (exit != 0) {
                    error(errText.ifEmpty { "退出码 $exit" })
                }
            } finally {
                runCatching { proc.destroy() }
            }
            validPackages.size
        }
    }

    private fun refreshStatusNow(): ShizukuStatus = runCatching {
        if (!Shizuku.pingBinder()) {
            ShizukuStatus.NOT_RUNNING
        } else if (Shizuku.isPreV11()) {
            ShizukuStatus.NO_PERMISSION
        } else if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) {
            ShizukuStatus.READY
        } else {
            ShizukuStatus.NO_PERMISSION
        }
    }.getOrDefault(ShizukuStatus.NOT_RUNNING)
}
