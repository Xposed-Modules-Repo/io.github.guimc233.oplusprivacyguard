package io.github.guimc233.oplusprivacyguard

import android.util.Log
import io.github.libxposed.api.XposedInterface
import io.github.libxposed.api.XposedModule
import org.luckypray.dexkit.DexKitBridge
import org.luckypray.dexkit.query.FindClass
import org.luckypray.dexkit.query.FindMethod
import org.luckypray.dexkit.result.ClassDataList
import org.luckypray.dexkit.result.MethodData
import java.lang.reflect.Method
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

/**
 * Per-package DexKit discovery and libxposed API 102 interception helper.
 */
class HookContext(
    private val module: XposedModule,
    val packageName: String,
    val classLoader: ClassLoader,
    val dexKit: DexKitBridge,
    private val isEnabledProvider: () -> Boolean,
    private val isVerboseLogProvider: () -> Boolean,
) {
    private val hitCounts = ConcurrentHashMap<String, AtomicInteger>()
    private val hookedSignatures = HashSet<String>()

    fun logInfo(message: String) {
        module.log(Log.INFO, TAG, "[$packageName] $message")
    }

    fun logWarn(message: String, tr: Throwable? = null) {
        if (tr != null) {
            module.log(Log.WARN, TAG, "[$packageName] $message", tr)
        } else {
            module.log(Log.WARN, TAG, "[$packageName] $message")
        }
    }

    fun findClasses(block: FindClass.() -> Unit): ClassDataList = dexKit.findClass(block)

    fun hookMethodsReturnNull(label: String, block: FindMethod.() -> Unit) {
        hookMethodsWithConstant(label, null, block)
    }

    fun hookMethodsWithConstant(
        label: String,
        constant: Any?,
        block: FindMethod.() -> Unit,
    ) {
        val matches = runCatching { dexKit.findMethod(block) }
            .onFailure { logWarn("DexKit findMethod failed [$label]", it) }
            .getOrNull() ?: return

        if (matches.isEmpty()) {
            logWarn("No methods matched [$label]")
            return
        }

        var count = 0
        for (methodData in matches) {
            if (hookMethodData(label, methodData, constant)) {
                count++
            }
        }
        logInfo("Hooked $count/${matches.size} method(s) [$label]")
    }

    fun hookMethodDirect(
        label: String,
        method: Method,
        handle: (XposedInterface.Chain) -> Any?,
    ): Boolean {
        val signature = method.toGenericString()
        if (!hookedSignatures.add(signature)) {
            return false
        }

        return runCatching {
            module.hook(method)
                .setExceptionMode(XposedInterface.ExceptionMode.PROTECTIVE)
                .intercept { chain ->
                    if (!isEnabledProvider()) {
                        chain.proceed()
                    } else {
                        handle(chain)
                    }
                }
            true
        }.onFailure {
            logWarn("Direct hook failed [$label] $signature", it)
        }.getOrDefault(false)
    }

    fun notifyBlocked(label: String, detail: String, args: List<Any?>) {
        HitCounterClient.onBlocked(packageName, args)
        recordHit(label, detail)
    }

    private fun hookMethodData(label: String, methodData: MethodData, constant: Any?): Boolean {
        val method: Method = runCatching { methodData.getMethodInstance(classLoader) }
            .onFailure { logWarn("Resolve failed [$label] ${methodData.descriptor}", it) }
            .getOrNull() ?: return false

        val declaringClass = method.declaringClass
        if (declaringClass.isSynthetic || declaringClass.name.contains("ExternalSynthetic")) {
            logWarn("Skipped synthetic class method [$label] ${declaringClass.name}#${method.name}")
            return false
        }
        if (method.parameterTypes.lastOrNull()?.name == "kotlin.coroutines.Continuation") {
            logWarn("Skipped suspend method [$label] ${declaringClass.name}#${method.name}")
            return false
        }
        if (constant != null && method.returnType == Any::class.java) {
            logWarn("Skipped raw Object-returning method [$label] ${declaringClass.name}#${method.name}")
            return false
        }

        val signature = method.toGenericString()
        if (!hookedSignatures.add(signature)) {
            return false
        }

        return runCatching {
            val hitKey = "$packageName#$label:${method.declaringClass.name}#${method.name}"
            module.hook(method)
                .setExceptionMode(XposedInterface.ExceptionMode.PROTECTIVE)
                .intercept { chain ->
                    if (!isEnabledProvider()) {
                        return@intercept chain.proceed()
                    }
                    notifyBlocked(
                        hitKey,
                        "${method.declaringClass.simpleName}#${method.name} [$label] -> $constant",
                        chain.args,
                    )
                    constant
                }
            true
        }.onFailure {
            logWarn("Hook failed [$label] $signature", it)
        }.getOrDefault(false)
    }

    private fun recordHit(key: String, detail: String) {
        if (!isVerboseLogProvider()) {
            return
        }
        val counter = hitCounts.getOrPut(key) { AtomicInteger(0) }
        val count = counter.incrementAndGet()
        if (count <= 3 || count % 50 == 0) {
            module.log(Log.INFO, TAG, "Blocked ($count) [$packageName] $detail")
        }
    }

    companion object {
        const val TAG = "OplusPrivacyGuard"
    }
}
