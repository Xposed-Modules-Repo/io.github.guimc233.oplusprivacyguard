package io.github.guimc233.oplusprivacyguard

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
import io.github.guimc233.oplusprivacyguard.hooks.systemserver.SystemServerHook

/**
 * Routes hooked target processes to their per-package Settings/DexKit or `system_server` hooks.
 */
internal object HookDispatcher {

    fun dispatchPackage(pkg: String, ctx: HookContext) {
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

    fun dispatchSystemServer(ctx: HookContext) {
        SystemServerHook.hook(ctx)
    }
}
