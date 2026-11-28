package io.github.guimc233.oplusprivacyguard

import android.content.SharedPreferences
import android.util.Log
import io.github.libxposed.api.XposedInterface
import io.github.libxposed.api.XposedModule
import io.github.libxposed.api.XposedModuleInterface.HotReloadedParam
import io.github.libxposed.api.XposedModuleInterface.HotReloadingParam
import io.github.libxposed.api.XposedModuleInterface.ModuleLoadedParam
import io.github.libxposed.api.XposedModuleInterface.PackageReadyParam
import io.github.guimc233.oplusprivacyguard.hooks.AdsHook
import io.github.guimc233.oplusprivacyguard.hooks.AppDetailHook
import io.github.guimc233.oplusprivacyguard.hooks.AssistantScreenHook
import io.github.guimc233.oplusprivacyguard.hooks.ColorDirectHook
import io.github.guimc233.oplusprivacyguard.hooks.CtAutoRegistHook
import io.github.guimc233.oplusprivacyguard.hooks.DeepThinkerHook
import io.github.guimc233.oplusprivacyguard.hooks.DmpHook
import io.github.guimc233.oplusprivacyguard.hooks.GamesHook
import io.github.guimc233.oplusprivacyguard.hooks.MarketHook
import io.github.guimc233.oplusprivacyguard.hooks.McsHook
import io.github.guimc233.oplusprivacyguard.hooks.MetisClipboardHook
import io.github.guimc233.oplusprivacyguard.hooks.OlcHook
import io.github.guimc233.oplusprivacyguard.hooks.OpenIdHook
import io.github.guimc233.oplusprivacyguard.hooks.PackageInstallerHook
import io.github.guimc233.oplusprivacyguard.hooks.PantanalUmsHook
import io.github.guimc233.oplusprivacyguard.hooks.PhoneManagerHook
import io.github.guimc233.oplusprivacyguard.hooks.PictorialHook
import io.github.guimc233.oplusprivacyguard.hooks.QuickSearchBoxHook
import io.github.guimc233.oplusprivacyguard.hooks.RegServiceHook
import io.github.guimc233.oplusprivacyguard.hooks.SauHook
import io.github.guimc233.oplusprivacyguard.hooks.SettingsPrivacyHook
import io.github.guimc233.oplusprivacyguard.hooks.StatisticsRomHook
import io.github.guimc233.oplusprivacyguard.hooks.SystemHelperHook
import io.github.guimc233.oplusprivacyguard.model.ScopeCatalog
import org.luckypray.dexkit.DexKitBridge
import java.util.concurrent.ConcurrentHashMap

/**
 * Modern libxposed API 102 entry point dispatching Settings + DexKit hooks across all 22 scopes.
 */
class MainHook : XposedModule() {

    private val hookedPackages = ConcurrentHashMap.newKeySet<String>()

    @Volatile
    private var remotePrefs: SharedPreferences? = null

    @Volatile
    private var dexKitLoaded: Boolean = false

    override fun onModuleLoaded(param: ModuleLoadedParam) {
        log(
            Log.INFO,
            HookContext.TAG,
            "Loaded in ${param.processName} | $frameworkName ($frameworkVersionCode) API $apiVersion",
        )
        if ((frameworkProperties and XposedInterface.PROP_CAP_REMOTE) != 0L) {
            runCatching {
                remotePrefs = getRemotePreferences(PrefsKeys.GROUP_CONFIG)
            }.onFailure {
                log(Log.WARN, HookContext.TAG, "Failed to bind remote preferences", it)
            }
        }
    }

    override fun onHotReloading(param: HotReloadingParam): Boolean {
        log(Log.INFO, HookContext.TAG, "Preparing hot reload in ${moduleApplicationInfo.packageName}")
        return true
    }

    override fun onHotReloaded(param: HotReloadedParam) {
        log(
            Log.INFO,
            HookContext.TAG,
            "Hot reloaded in ${param.processName}, unhooking ${param.oldHookHandles.size} old hook(s)",
        )
        param.oldHookHandles.forEach { it.unhook() }
        hookedPackages.clear()
    }

    override fun onPackageReady(param: PackageReadyParam) {
        val pkg = param.packageName
        if (pkg !in ScopeCatalog.PACKAGE_NAMES) {
            return
        }
        if (!hookedPackages.add(pkg)) {
            return
        }

        if (!ensureDexKitLoaded()) {
            return
        }

        val apkPath = param.applicationInfo.sourceDir
        runCatching {
            val bridge = (if (!apkPath.isNullOrEmpty()) DexKitBridge.create(apkPath) else null)
                ?: DexKitBridge.create(param.classLoader, true)
            requireNotNull(bridge) { "Failed to create DexKitBridge for $pkg" }

            bridge.use { dexKit ->
                val ctx = HookContext(
                    module = this,
                    packageName = pkg,
                    classLoader = param.classLoader,
                    dexKit = dexKit,
                    isEnabledProvider = { isScopeActive(pkg) },
                    isVerboseLogProvider = { isVerboseLogging() },
                )
                dispatchHooks(pkg, ctx)
            }
        }.onFailure {
            hookedPackages.remove(pkg)
            log(Log.ERROR, HookContext.TAG, "DexKit hook setup failed for $pkg", it)
        }
    }

    private fun dispatchHooks(pkg: String, ctx: HookContext) {
        SettingsPrivacyHook.hook(ctx)
        when (pkg) {
            "com.oplus.statistics.rom" -> StatisticsRomHook.hook(ctx)
            "com.oplus.pantanal.ums" -> PantanalUmsHook.hook(ctx)
            "com.opos.ads" -> AdsHook.hook(ctx)
            "com.heytap.market" -> MarketHook.hook(ctx)
            "com.heytap.openid" -> OpenIdHook.hook(ctx)
            "com.oplus.deepthinker" -> DeepThinkerHook.hook(ctx)
            "com.oplus.dmp" -> DmpHook.hook(ctx)
            "com.android.packageinstaller" -> PackageInstallerHook.hook(ctx)
            "com.oplus.metis" -> MetisClipboardHook.hook(ctx)
            "com.coloros.colordirectservice" -> ColorDirectHook.hook(ctx)
            "com.coloros.phonemanager" -> PhoneManagerHook.hook(ctx)
            "com.oplus.sau" -> SauHook.hook(ctx)
            "com.oplus.appdetail" -> AppDetailHook.hook(ctx)
            "com.heytap.mcs" -> McsHook.hook(ctx)
            "com.oppo.ctautoregist" -> CtAutoRegistHook.hook(ctx)
            "com.coloros.regservice" -> RegServiceHook.hook(ctx)
            "com.mobiletools.systemhelper" -> SystemHelperHook.hook(ctx)
            "com.heytap.pictorial" -> PictorialHook.hook(ctx)
            "com.oplus.games" -> GamesHook.hook(ctx)
            "com.coloros.assistantscreen" -> AssistantScreenHook.hook(ctx)
            "com.heytap.quicksearchbox" -> QuickSearchBoxHook.hook(ctx)
            "com.oplus.olc" -> OlcHook.hook(ctx)
        }
    }

    private fun ensureDexKitLoaded(): Boolean {
        if (dexKitLoaded) {
            return true
        }
        return synchronized(this) {
            if (dexKitLoaded) {
                true
            } else {
                val loaded = runCatching {
                    System.loadLibrary("dexkit")
                    true
                }.recoverCatching {
                    val nativeDir = moduleApplicationInfo.nativeLibraryDir
                    System.load("$nativeDir/libdexkit.so")
                    true
                }.onFailure {
                    log(Log.ERROR, HookContext.TAG, "Failed to load libdexkit.so", it)
                }.getOrDefault(false)
                dexKitLoaded = loaded
                loaded
            }
        }
    }

    private fun isScopeActive(packageName: String): Boolean {
        val prefs = remotePrefs ?: return PrefsKeys.DEFAULT_MASTER_ENABLED
        val master = prefs.getBoolean(PrefsKeys.KEY_MASTER_ENABLED, PrefsKeys.DEFAULT_MASTER_ENABLED)
        if (!master) {
            return false
        }
        val defaultScope = ScopeCatalog.findByPackage(packageName)?.defaultEnabled ?: true
        return prefs.getBoolean(PrefsKeys.scopeKey(packageName), defaultScope)
    }

    private fun isVerboseLogging(): Boolean {
        val prefs = remotePrefs ?: return PrefsKeys.DEFAULT_VERBOSE_LOG
        return prefs.getBoolean(PrefsKeys.KEY_VERBOSE_LOG, PrefsKeys.DEFAULT_VERBOSE_LOG)
    }
}
