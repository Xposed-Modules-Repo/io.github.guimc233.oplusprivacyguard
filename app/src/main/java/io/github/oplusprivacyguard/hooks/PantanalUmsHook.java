package io.github.oplusprivacyguard.hooks;

import io.github.oplusprivacyguard.HookUtils;

/**
 * Target: com.oplus.pantanal.ums (Ubiquitous Service / Breeno Suggestions)
 */
public final class PantanalUmsHook {

    private PantanalUmsHook() {
    }

    public static void hook(ClassLoader cl) {
        HookUtils.log("Hooking com.oplus.pantanal.ums");

        // PhoneStateInfoUploader.c -> https://nearby.dc.oppomobile.com/api/v2/report_position
        // PhoneStateInfoUploader.d -> DCS event 201560302 (lat/lon, address, Wi-Fi SSID/BSSID)
        HookUtils.replaceAllWithNull(
                cl,
                "com.oplus.advice.framework.datacollect.phonestatus.PhoneStateInfoUploader",
                "c", "d"
        );

        // UploadModelService.a -> https://breeno.apps.coloros.com/sms-model/v1/upload
        HookUtils.replaceAllWithNull(
                cl,
                "com.oplus.advice.component.analyzer.upload.b",
                "a"
        );

        // App category uploader -> https://ilighthouse.apps.coloros.com/observer/appInfo/getCategorys
        HookUtils.replaceAllWithNull(
                cl,
                "com.oplus.sdp.xi.b",
                "c"
        );
    }
}
