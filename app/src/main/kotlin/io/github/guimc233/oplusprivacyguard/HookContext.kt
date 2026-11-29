package io.github.guimc233.oplusprivacyguard

import android.util.Log
import io.github.libxposed.api.XposedInterface
import io.github.libxposed.api.XposedModule
import org.luckypray.dexkit.DexKitBridge
import org.luckypray.dexkit.query.FindClass
import org.luckypray.dexkit.query.FindMethod
import org.luckypray.dexkit.result.ClassDataList
import org.luckypray.dexkit.result.MethodData
import org.luckypray.dexkit.wrap.DexMethod
import java.lang.reflect.Method
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

/**
 * Per-target discovery, descriptor-cache replay, and libxposed API 102 interception helper.
 */
class HookContext(
    private val module: XposedModule,
    val packageName: String,
    val classLoader: ClassLoader,
    val dexKit: DexKitBridge? = null,
    private val isEnabledProvider: () -> Boolean,
    private val isVerboseLogProvider: () -> Boolean,
    private val cachedEntries: Map<String, List<String>>? = null,
    private val recordedEntries: MutableMap<String, List<String>>? = null,
    private val hookedSignatures: MutableSet<String> = HashSet(),
) {
    private val hitCounts = ConcurrentHashMap<String, AtomicInteger>()

    var cacheInvalidated: Boolean = false
        private set
    var dexKitQueryErrors: Int = 0
        private set
    var dexKitMatchedTotal: Int = 0
        private set
    var cachedRestoredTotal: Int = 0
        private set

    fun logInfo(message: String) = module.log(Log.INFO, TAG, "[$packageName] $message")

    fun logWarn(message: String, tr: Throwable? = null) {
        if (tr != null) module.log(Log.WARN, TAG, "[$packageName] $message", tr)
        else module.log(Log.WARN, TAG, "[$packageName] $message")
    }

    fun findClasses(block: FindClass.() -> Unit): ClassDataList =
        dexKit?.findClass(block) ?: ClassDataList()

    fun hookMethodsReturnNull(label: String, block: FindMethod.() -> Unit) =
        hookMethodsWithConstant(label, null, block)

    fun hookMethodsWithConstant(label: String, constant: Any?, block: FindMethod.() -> Unit) {
        if (cachedEntries != null) {
            hookFromCache(label, constant, cachedEntries)
            return
        }
        val bridge = dexKit ?: return
        val matches = runCatching { bridge.findMethod(block) }
            .onFailure { dexKitQueryErrors++; logWarn("DexKit findMethod failed [$label]", it) }
            .getOrNull() ?: return

        val resolved = ArrayList<String>(matches.size)
        var count = 0
        for (methodData in matches) {
            val method = resolveSafeMethod(label, methodData, constant) ?: continue
            resolved.add(DexMethod(method).serialize())
            dexKitMatchedTotal++
            if (hookConstantMethod(label, method, constant)) count++
        }
        recordedEntries?.put(label, resolved)
        if (matches.isEmpty()) logWarn("No methods matched [$label]")
        else logInfo("Hooked $count/${matches.size} method(s) [$label]")
    }

    fun hookMethodDirect(label: String, method: Method, handle: (XposedInterface.Chain) -> Any?): Boolean {
        val signature = method.toGenericString()
        if (!hookedSignatures.add(signature)) return false
        return runCatching {
            module.hook(method)
                .setExceptionMode(XposedInterface.ExceptionMode.PROTECTIVE)
                .intercept { chain -> if (!isEnabledProvider()) chain.proceed() else handle(chain) }
            true
        }.onFailure {
            hookedSignatures.remove(signature)
            logWarn("Direct hook failed [$label] $signature", it)
        }.getOrDefault(false)
    }

    fun notifyBlocked(label: String, detail: String, args: List<Any?>) {
        HitCounterClient.onBlocked(packageName, args)
        if (!isVerboseLogProvider()) return
        val count = hitCounts.getOrPut(label) { AtomicInteger(0) }.incrementAndGet()
        if (count <= 3 || count % 50 == 0) {
            module.log(Log.INFO, TAG, "Blocked ($count) [$packageName] $detail")
        }
    }

    private fun hookFromCache(label: String, constant: Any?, cache: Map<String, List<String>>) {
        val descriptors = cache[label] ?: run {
            cacheInvalidated = true
            logWarn("DexKit cache missing label [$label]")
            return
        }
        for (desc in descriptors) {
            val method = runCatching { DexMethod(desc).getMethodInstance(classLoader) }
                .onFailure { cacheInvalidated = true; logWarn("DexKit cache invalid [$label] $desc", it) }
                .getOrNull() ?: return
            if (hookConstantMethod(label, method, constant)) cachedRestoredTotal++
        }
    }

    private fun resolveSafeMethod(label: String, methodData: MethodData, constant: Any?): Method? {
        val method = runCatching { methodData.getMethodInstance(classLoader) }
            .onFailure { dexKitQueryErrors++; logWarn("Resolve failed [$label] ${methodData.descriptor}", it) }
            .getOrNull() ?: return null
        val owner = method.declaringClass
        if (owner.isSynthetic || owner.name.contains("ExternalSynthetic")) {
            logWarn("Skipped synthetic class method [$label] ${owner.name}#${method.name}")
            return null
        }
        if (method.parameterTypes.lastOrNull()?.name == "kotlin.coroutines.Continuation") {
            logWarn("Skipped suspend method [$label] ${owner.name}#${method.name}")
            return null
        }
        if (constant != null && method.returnType == Any::class.java) {
            logWarn("Skipped raw Object-returning method [$label] ${owner.name}#${method.name}")
            return null
        }
        return method
    }

    private fun hookConstantMethod(label: String, method: Method, constant: Any?): Boolean {
        val hitKey = "$packageName#$label:${method.declaringClass.name}#${method.name}"
        val detail = "${method.declaringClass.simpleName}#${method.name} [$label] -> $constant"
        return hookMethodDirect(label, method) { chain -> notifyBlocked(hitKey, detail, chain.args); constant }
    }

    companion object {
        const val TAG = "OplusPrivacyGuard"
    }
}
