package io.github.guimc233.oplusprivacyguard

import android.content.SharedPreferences
import android.util.Log
import io.github.guimc233.oplusprivacyguard.model.ScopeCatalog
import io.github.libxposed.api.XposedInterface
import io.github.libxposed.api.XposedModule
import io.github.libxposed.api.XposedModuleInterface.HotReloadedParam
import io.github.libxposed.api.XposedModuleInterface.HotReloadingParam
import io.github.libxposed.api.XposedModuleInterface.ModuleLoadedParam
import io.github.libxposed.api.XposedModuleInterface.PackageReadyParam
import io.github.libxposed.api.XposedModuleInterface.SystemServerStartingParam
import java.util.concurrent.ConcurrentHashMap

/**
 * Modern libxposed API 102 lifecycle entry point for cached package hooks and `system_server` hooks.
 */
class MainHook : XposedModule() {

    private val hookedPackages = ConcurrentHashMap.newKeySet<String>()

    @Volatile private var remotePrefs: SharedPreferences? = null
    @Volatile private var systemServerClassLoader: ClassLoader? = null

    override fun onModuleLoaded(param: ModuleLoadedParam) {
        log(Log.INFO, HookContext.TAG, "Loaded in ${param.processName} | $frameworkName ($frameworkVersionCode) API $apiVersion")
        initRemotePreferences()
    }

    override fun onHotReloading(param: HotReloadingParam): Boolean {
        log(Log.INFO, HookContext.TAG, "Preparing hot reload in ${moduleApplicationInfo.packageName}")
        param.setSavedInstanceState(systemServerClassLoader)
        return true
    }

    override fun onHotReloaded(param: HotReloadedParam) {
        log(Log.INFO, HookContext.TAG, "Hot reloaded in ${param.processName}, unhooking ${param.oldHookHandles.size} old hook(s)")
        param.oldHookHandles.forEach { it.unhook() }
        hookedPackages.clear()
        initRemotePreferences()
        if (param.isSystemServer) {
            (param.savedInstanceState as? ClassLoader)?.let { cl ->
                systemServerClassLoader = cl
                hookSystemServer(cl)
            }
        }
    }

    override fun onSystemServerStarting(param: SystemServerStartingParam) {
        systemServerClassLoader = param.classLoader
        hookSystemServer(param.classLoader)
    }

    override fun onPackageReady(param: PackageReadyParam) {
        val pkg = param.packageName
        if (pkg == ScopeCatalog.ANDROID_PACKAGE || pkg !in ScopeCatalog.PACKAGE_NAMES) return
        if (!hookedPackages.add(pkg)) return

        val ok = DexKitRunner.installPackageHooks(
            module = this,
            param = param,
            isEnabled = { isScopeActive(pkg) },
            isVerboseLog = { isVerboseLogging() },
        )
        if (!ok) {
            hookedPackages.remove(pkg)
        }
    }

    private fun hookSystemServer(classLoader: ClassLoader) {
        val pkg = ScopeCatalog.ANDROID_PACKAGE
        if (!hookedPackages.add(pkg)) return
        val ctx = HookContext(
            module = this,
            packageName = pkg,
            classLoader = classLoader,
            isEnabledProvider = { isScopeActive(pkg) },
            isVerboseLogProvider = { isVerboseLogging() },
        )
        runCatching { HookDispatcher.dispatchSystemServer(ctx) }
            .onFailure {
                hookedPackages.remove(pkg)
                log(Log.ERROR, HookContext.TAG, "system_server hook setup failed", it)
            }
    }

    private fun initRemotePreferences() {
        if ((frameworkProperties and XposedInterface.PROP_CAP_REMOTE) == 0L) return
        runCatching { remotePrefs = getRemotePreferences(PrefsKeys.GROUP_CONFIG) }
            .onFailure { log(Log.WARN, HookContext.TAG, "Failed to bind remote preferences", it) }
    }

    private fun isScopeActive(packageName: String): Boolean {
        val prefs = remotePrefs ?: return PrefsKeys.DEFAULT_MASTER_ENABLED
        if (!prefs.getBoolean(PrefsKeys.KEY_MASTER_ENABLED, PrefsKeys.DEFAULT_MASTER_ENABLED)) return false
        val defaultScope = ScopeCatalog.findByPackage(packageName)?.defaultEnabled ?: true
        return prefs.getBoolean(PrefsKeys.scopeKey(packageName), defaultScope)
    }

    private fun isVerboseLogging(): Boolean =
        remotePrefs?.getBoolean(PrefsKeys.KEY_VERBOSE_LOG, PrefsKeys.DEFAULT_VERBOSE_LOG)
            ?: PrefsKeys.DEFAULT_VERBOSE_LOG
}
