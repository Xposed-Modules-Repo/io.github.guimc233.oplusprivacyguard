package io.github.oplusprivacyguard.hooks;

import org.json.JSONObject;

import java.util.Map;

import io.github.oplusprivacyguard.HookUtils;

/**
 * Target: com.heytap.market (App Market background tracking & Miaozhen ad monitor)
 */
public final class MarketHook {

    private MarketHook() {
    }

    public static void hook(ClassLoader cl) {
        HookUtils.log("Hooking com.heytap.market");

        // MZMonitorImpl (Miaozhen third-party ad monitoring)
        HookUtils.replaceAllWithNull(cl, "com.opos.monitor.third.a.a.b", "a", "b", "c");

        // Nearx TrackApi (match by signature to survive Unicode method-name obfuscation)
        HookUtils.replaceMethodsBySignature(
                cl,
                "com.oplus.nearx.track.TrackApi",
                void.class,
                new Class<?>[]{String.class, String.class, Map.class},
                null,
                "trackMap"
        );
        HookUtils.replaceMethodsBySignature(
                cl,
                "com.oplus.nearx.track.TrackApi",
                void.class,
                new Class<?>[]{String.class, String.class, JSONObject.class},
                null,
                "trackJson"
        );
        HookUtils.replaceMethodsBySignature(
                cl,
                "com.oplus.nearx.track.TrackApi",
                void.class,
                new Class<?>[]{String.class, String.class},
                null,
                "trackEvent"
        );

        // AppUsagePushNotificationUtil tracking error reporter
        HookUtils.replaceMethodsBySignature(
                cl,
                "a.a.a.jn0",
                void.class,
                new Class<?>[]{String.class, String.class},
                null,
                "appUsageTrack"
        );
    }
}
