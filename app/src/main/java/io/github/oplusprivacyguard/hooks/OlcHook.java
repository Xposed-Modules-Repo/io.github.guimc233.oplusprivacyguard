package io.github.oplusprivacyguard.hooks;

import io.github.oplusprivacyguard.HookUtils;

/**
 * Target: com.oplus.olc (Oplus Log Core - optional scope)
 */
public final class OlcHook {

    private OlcHook() {
    }

    public static void hook(ClassLoader cl) {
        HookUtils.log("Hooking com.oplus.olc");

        // Block remote MCS push log-collection triggers
        HookUtils.replaceAllWithNull(
                cl,
                "com.oplus.olc.push.service.OlcPushMessageService",
                "processMessage"
        );

        // Block DCS retry log upload checks and form submission
        HookUtils.replaceAllWithConstant(
                cl,
                "com.oplus.olc.dcs.upload.RetryLogUploadTaskManager",
                Boolean.FALSE,
                "c"
        );
        HookUtils.replaceAllWithNull(
                cl,
                "com.oplus.olc.dcs.upload.RetryLogUploadTaskManager",
                "m"
        );

        // Block OLC uploader retry gate
        HookUtils.replaceAllWithConstant(
                cl,
                "com.oplus.olc.uploader.upload.RetryUploadTaskManager",
                Boolean.FALSE,
                "b"
        );
    }
}
