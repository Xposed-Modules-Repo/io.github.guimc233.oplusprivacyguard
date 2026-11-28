package io.github.oplusprivacyguard.hooks;

import io.github.oplusprivacyguard.HookUtils;

/**
 * Target: com.oplus.dmp (Data Management Platform / AI Search / OpenClaw sync)
 */
public final class DmpHook {

    private DmpHook() {
    }

    public static void hook(ClassLoader cl) {
        HookUtils.log("Hooking com.oplus.dmp");

        // ClawUploader -> https://u.bot.heytapmobi.com (multipart file upload & parse notify)
        HookUtils.replaceAllWithNull(cl, "com.oplus.oss.claw.update.d", "F", "G");
        HookUtils.replaceAllWithConstant(cl, "com.oplus.oss.claw.update.d", Boolean.FALSE, "w");

        // HeyTap UploadManager (HLog / usetrace.db remote log-salvage uploads)
        HookUtils.replaceAllWithNull(
                cl,
                "com.heytap.log.uploader.UploadManager",
                "doMultiUpload",
                "doReportUpload",
                "doStatusReportForCdn",
                "doMultiUploadCheckerForCdn",
                "uploadMultiFile",
                "reportUploadFile"
        );
    }
}
