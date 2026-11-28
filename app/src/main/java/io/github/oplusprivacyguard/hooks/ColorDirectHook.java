package io.github.oplusprivacyguard.hooks;

import io.github.oplusprivacyguard.HookUtils;

/**
 * Target: com.coloros.colordirectservice (Breeno Touch / TextIntent)
 */
public final class ColorDirectHook {

    private ColorDirectHook() {
    }

    public static void hook(ClassLoader cl) {
        HookUtils.log("Hooking com.coloros.colordirectservice");

        HookUtils.replaceAllWithNull(
                cl,
                "com.oplus.textintent.common.utils.UserDataCollectionUtilManager",
                "onCommon",
                "onCollectUserCopyClick",
                "onCollectCopyClickApps",
                "onClipboardTextReport",
                "onCommonWithClipboard"
        );

        // Screen report switcher -> https://screen-report-cn.allawntech.com
        HookUtils.replaceAllWithConstant(
                cl,
                "com.oplus.infocollection.collection.screenreport.f",
                Boolean.FALSE,
                "a"
        );
    }
}
