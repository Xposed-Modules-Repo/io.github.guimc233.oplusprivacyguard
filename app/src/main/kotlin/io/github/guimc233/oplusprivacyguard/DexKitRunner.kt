package io.github.guimc233.oplusprivacyguard

import android.util.Log
import io.github.libxposed.api.XposedModule
import io.github.libxposed.api.XposedModuleInterface.PackageReadyParam
import org.luckypray.dexkit.DexKitBridge

/**
 * Runs cache-first DexKit hook resolution with transparent fallback to live scanning.
 */
internal object DexKitRunner {

    @Volatile
    private var dexKitLoaded: Boolean = false

    fun installPackageHooks(
        module: XposedModule,
        param: PackageReadyParam,
        isEnabled: () -> Boolean,
        isVerboseLog: () -> Boolean,
    ): Boolean {
        val pkg = param.packageName
        val sharedHooked = HashSet<String>()
        val fingerprint = DexKitFingerprint.compute(module.moduleApplicationInfo, param.applicationInfo)
        if (tryHookFromCache(module, param, fingerprint, sharedHooked, isEnabled, isVerboseLog)) {
            return true
        }
        if (!ensureDexKitLoaded(module)) {
            return false
        }
        return scanAndCachePackage(module, param, fingerprint, sharedHooked, isEnabled, isVerboseLog)
    }

    private fun tryHookFromCache(
        module: XposedModule,
        param: PackageReadyParam,
        fingerprint: String?,
        sharedHooked: MutableSet<String>,
        isEnabled: () -> Boolean,
        isVerboseLog: () -> Boolean,
    ): Boolean {
        val pkg = param.packageName
        val cached = fingerprint?.let { DexKitCache.load(param.applicationInfo, pkg, it) } ?: return false
        val fastCtx = HookContext(
            module = module,
            packageName = pkg,
            classLoader = param.classLoader,
            isEnabledProvider = isEnabled,
            isVerboseLogProvider = isVerboseLog,
            cachedEntries = cached,
            hookedSignatures = sharedHooked,
        )
        val ok = runCatching { HookDispatcher.dispatchPackage(pkg, fastCtx) }
            .onFailure { module.log(Log.ERROR, HookContext.TAG, "Cached hook setup failed for $pkg", it) }
            .isSuccess
        if (ok && !fastCtx.cacheInvalidated) {
            fastCtx.logInfo("Restored ${fastCtx.cachedRestoredTotal} hook(s) from DexKit cache")
            return true
        }
        fastCtx.logWarn("DexKit cache stale or incomplete, rescanning")
        DexKitCache.invalidate(param.applicationInfo, pkg)
        return false
    }

    private fun scanAndCachePackage(
        module: XposedModule,
        param: PackageReadyParam,
        fingerprint: String?,
        sharedHooked: MutableSet<String>,
        isEnabled: () -> Boolean,
        isVerboseLog: () -> Boolean,
    ): Boolean {
        val pkg = param.packageName
        val apkPath = param.applicationInfo.sourceDir
        return runCatching {
            val bridge = (if (!apkPath.isNullOrEmpty()) DexKitBridge.create(apkPath) else null)
                ?: DexKitBridge.create(param.classLoader, true)
            requireNotNull(bridge) { "Failed to create DexKitBridge for $pkg" }

            bridge.use { dexKit ->
                val recorded = LinkedHashMap<String, List<String>>()
                val scanCtx = HookContext(
                    module = module,
                    packageName = pkg,
                    classLoader = param.classLoader,
                    dexKit = dexKit,
                    isEnabledProvider = isEnabled,
                    isVerboseLogProvider = isVerboseLog,
                    recordedEntries = recorded,
                    hookedSignatures = sharedHooked,
                )
                HookDispatcher.dispatchPackage(pkg, scanCtx)
                if (fingerprint != null &&
                    scanCtx.dexKitQueryErrors == 0 &&
                    scanCtx.dexKitMatchedTotal > 0 &&
                    recorded.isNotEmpty()
                ) {
                    if (DexKitCache.save(param.applicationInfo, pkg, fingerprint, recorded)) {
                        scanCtx.logInfo("Saved ${scanCtx.dexKitMatchedTotal} DexKit descriptor(s) to cache")
                    }
                }
            }
            true
        }.onFailure {
            module.log(Log.ERROR, HookContext.TAG, "DexKit hook setup failed for $pkg", it)
        }.getOrDefault(false)
    }

    private fun ensureDexKitLoaded(module: XposedModule): Boolean {
        if (dexKitLoaded) return true
        return synchronized(this) {
            if (dexKitLoaded) return@synchronized true
            dexKitLoaded = runCatching { System.loadLibrary("dexkit"); true }
                .recoverCatching { System.load("${module.moduleApplicationInfo.nativeLibraryDir}/libdexkit.so"); true }
                .onFailure { module.log(Log.ERROR, HookContext.TAG, "Failed to load libdexkit.so", it) }
                .getOrDefault(false)
            dexKitLoaded
        }
    }
}
