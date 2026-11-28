package io.github.oplusprivacyguard;

import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.callbacks.XC_LoadPackage;
import io.github.oplusprivacyguard.hooks.AdsHook;
import io.github.oplusprivacyguard.hooks.ColorDirectHook;
import io.github.oplusprivacyguard.hooks.DeepThinkerHook;
import io.github.oplusprivacyguard.hooks.DmpHook;
import io.github.oplusprivacyguard.hooks.MarketHook;
import io.github.oplusprivacyguard.hooks.MetisClipboardHook;
import io.github.oplusprivacyguard.hooks.OlcHook;
import io.github.oplusprivacyguard.hooks.OpenIdHook;
import io.github.oplusprivacyguard.hooks.PackageInstallerHook;
import io.github.oplusprivacyguard.hooks.PantanalUmsHook;
import io.github.oplusprivacyguard.hooks.StatisticsRomHook;

/**
 * Xposed entry point dispatching per target ColorOS / realme system package.
 */
public class MainHook implements IXposedHookLoadPackage {

    @Override
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam lpparam) {
        if (lpparam == null || lpparam.packageName == null || lpparam.classLoader == null) {
            return;
        }
        String pkg = lpparam.packageName;
        ClassLoader cl = lpparam.classLoader;

        try {
            switch (pkg) {
                case "com.oplus.statistics.rom":
                    StatisticsRomHook.hook(cl);
                    break;
                case "com.oplus.pantanal.ums":
                    PantanalUmsHook.hook(cl);
                    break;
                case "com.opos.ads":
                    AdsHook.hook(cl);
                    break;
                case "com.heytap.market":
                    MarketHook.hook(cl);
                    break;
                case "com.heytap.openid":
                    OpenIdHook.hook(cl);
                    break;
                case "com.oplus.deepthinker":
                    DeepThinkerHook.hook(cl);
                    break;
                case "com.oplus.dmp":
                    DmpHook.hook(cl);
                    break;
                case "com.android.packageinstaller":
                    PackageInstallerHook.hook(cl);
                    break;
                case "com.oplus.metis":
                    MetisClipboardHook.hook(cl);
                    break;
                case "com.coloros.colordirectservice":
                    ColorDirectHook.hook(cl);
                    break;
                case "com.oplus.olc":
                    OlcHook.hook(cl);
                    break;
                default:
                    break;
            }
        } catch (Throwable t) {
            HookUtils.log("Error dispatching hooks for " + pkg + ": " + t);
        }
    }
}
