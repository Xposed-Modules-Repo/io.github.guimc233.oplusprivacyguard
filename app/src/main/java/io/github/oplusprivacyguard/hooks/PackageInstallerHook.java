package io.github.oplusprivacyguard.hooks;

import io.github.oplusprivacyguard.HookUtils;

/**
 * Target: com.android.packageinstaller (OppoPackageInstaller)
 * Neutralizes cloud APK risk/existence/recommend lookups and OUID encryption helper
 * while leaving normal local APK installation intact.
 */
public final class PackageInstallerHook {

    private PackageInstallerHook() {
    }

    public static void hook(ClassLoader cl) {
        HookUtils.log("Hooking com.android.packageinstaller");

        // AppRiskStoreAysncTask (a1.a), AppStoreAysncTask (a1.b), AppSuggestAysncTask (a1.c)
        HookUtils.replaceAllWithNull(cl, "a1.a", "doInBackground", "c");
        HookUtils.replaceAllWithNull(cl, "a1.b", "doInBackground", "c");
        HookUtils.replaceAllWithNull(cl, "a1.c", "doInBackground", "c");

        // OPlusPackageUtil.u -> HeytapIDSDK.getOUID(context) fallback zeros
        HookUtils.replaceAllWithConstant(cl, "e1.k", "000000000000000", "u");
    }
}
