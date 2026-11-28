package io.github.oplusprivacyguard.hooks;

import io.github.oplusprivacyguard.HookUtils;

/**
 * Target: com.oplus.statistics.rom (DCS Central Telemetry)
 */
public final class StatisticsRomHook {

    private StatisticsRomHook() {
    }

    public static void hook(ClassLoader cl) {
        HookUtils.log("Hooking com.oplus.statistics.rom");

        // UploadThread: neutralize upload dispatch and per-record allowance checks
        HookUtils.replaceAllWithNull(cl, "ne.o", "run", "c");
        HookUtils.replaceAllWithConstant(cl, "ne.o", Boolean.FALSE, "d", "e");

        // DataCheck: block User-Experience-OFF bypass flags
        HookUtils.replaceAllWithConstant(cl, "fe.t", Boolean.FALSE, "z", "U", "W", "Y");

        // AppListUpload, DauUpload, InstallUpload
        HookUtils.replaceAllWithNull(cl, "qe.f", "B");
        HookUtils.replaceAllWithNull(cl, "qe.k", "E");
        HookUtils.replaceAllWithNull(cl, "qe.q", "D");
    }
}
