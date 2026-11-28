package io.github.oplusprivacyguard.hooks;

import io.github.oplusprivacyguard.HookUtils;

/**
 * Target: com.opos.ads (System Ad Engine)
 */
public final class AdsHook {

    private AdsHook() {
    }

    public static void hook(ClassLoader cl) {
        HookUtils.log("Hooking com.opos.ads");

        // UserPermissionSwitchController: override default-1 permission when unset
        HookUtils.replaceAllWithConstant(cl, "p5.d", Boolean.FALSE, "e");
        HookUtils.replaceAllWithConstant(cl, "y4.a", Boolean.FALSE, "a");

        // JSCommonEngine: strip device identifiers exposed to ad WebViews
        HookUtils.replaceAllWithConstant(cl, "q7.b", "{}", "getAndroidInfo");
        HookUtils.replaceAllWithConstant(
                cl,
                "q7.b",
                "",
                "getImei", "getDevId", "getOuId", "getDuId", "getGuId", "getLocalId"
        );
        HookUtils.replaceAllWithConstant(cl, "q7.b", Boolean.FALSE, "getOUIDStatus");
    }
}
