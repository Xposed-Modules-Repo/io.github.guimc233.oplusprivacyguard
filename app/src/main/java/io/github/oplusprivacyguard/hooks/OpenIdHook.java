package io.github.oplusprivacyguard.hooks;

import io.github.oplusprivacyguard.HookUtils;

/**
 * Target: com.heytap.openid (OAID / OUID / DUID / GUID Service)
 */
public final class OpenIdHook {

    private OpenIdHook() {
    }

    public static void hook(ClassLoader cl) {
        HookUtils.log("Hooking com.heytap.openid");

        // DcsHelper: block multi-user installed-app OAID scan & telemetry uploads
        HookUtils.replaceAllWithNull(
                cl,
                "com.heytap.openid.util.DcsHelper",
                "oaidType",
                "trackOaidType",
                "tryUploadTrack",
                "batchUpload",
                "netRequireAndResponseSubmit",
                "netRequireAndResponseSubmitStatic",
                "trackDialog",
                "trackDialogType",
                "trackECM",
                "trackECMType",
                "trackException",
                "trackExceptionStatic",
                "trackGetIDFail",
                "trackGetIDFailStatic",
                "trackGetIDResult",
                "trackInterfaceRecord",
                "trackInterfaceRecordStatic",
                "track",
                "trackColdStartIfNeeded"
        );
        HookUtils.replaceAllWithConstant(
                cl,
                "com.heytap.openid.util.DcsHelper",
                Boolean.FALSE,
                "onCommonBatch"
        );

        // KMS DcsHelper
        HookUtils.replaceAllWithNull(
                cl,
                "com.heytap.osec.kms.utils.DcsHelper",
                "logSubmit",
                "netCallInfoSubmit"
        );

        // IdentifyManager: block network fetch to omes-sec.heytapmobi.com
        HookUtils.replaceAllWithConstant(
                cl,
                "com.heytap.openid.manager.IdentifyManager",
                Boolean.FALSE,
                "canFetchFromNet"
        );
        HookUtils.replaceAllWithConstant(
                cl,
                "com.heytap.openid.manager.IdentifyManager",
                "",
                "queryDUIDFromNet"
        );
    }
}
