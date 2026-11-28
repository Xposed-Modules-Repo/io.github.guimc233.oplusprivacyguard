package io.github.oplusprivacyguard.hooks;

import io.github.oplusprivacyguard.HookUtils;

/**
 * Target: com.oplus.metis (Metis Context Engine)
 * Blocks background clipboard listener registration via Epona (com.oplus.appplatform)
 * and double-Base64 + AES128 encrypted clipboard text DCS uploads (event_clipboard_text).
 */
public final class MetisClipboardHook {

    private MetisClipboardHook() {
    }

    public static void hook(ClassLoader cl) {
        HookUtils.log("Hooking com.oplus.metis");

        // Encrypted clipboard text DCS uploader (APP_ID 20141 / CLIPBOARD_APP_ID 153700)
        HookUtils.replaceAllWithNull(
                cl,
                "com.oplus.textintent.common.utils.UserDataCollectionUtilManager",
                "onClipboardTextReport",
                "onClipboardTextReport$default",
                "onCommonWithClipboard",
                "onCollectUserCopyClick",
                "onCollectCopyClickApps"
        );

        HookUtils.replaceAllWithNull(
                cl,
                "com.oplus.textintent.manager.utils.ClipboardCollectionHelper",
                "handleDetectClipboardTextReport"
        );

        // Background ClipBoardCollector Epona addPrimaryClipChangedListener registration
        HookUtils.replaceAllWithNull(
                cl,
                "com.oplus.metis.v2.factstore.datacollect.deviceprofile.ClipBoardCollector",
                "a"
        );
        HookUtils.replaceAllWithConstant(
                cl,
                "com.oplus.metis.v2.factstore.datacollect.deviceprofile.ClipBoardCollector",
                Integer.valueOf(0),
                "collect"
        );
    }
}
