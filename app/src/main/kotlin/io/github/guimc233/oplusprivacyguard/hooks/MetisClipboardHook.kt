package io.github.guimc233.oplusprivacyguard.hooks

import io.github.guimc233.oplusprivacyguard.HookContext
import org.luckypray.dexkit.query.enums.StringMatchType
import org.luckypray.dexkit.query.matchers.ClassMatcher
import org.luckypray.dexkit.query.matchers.MethodMatcher

/**
 * Target: com.oplus.metis (Metis Context Engine)
 * Blocks background clipboard listener registration via Epona (com.oplus.appplatform)
 * and double-Base64 + AES128 encrypted clipboard text DCS uploads (event_clipboard_text).
 */
object MetisClipboardHook {

    fun hook(ctx: HookContext) {
        ctx.logInfo("Resolving hooks via DexKit")

        // Encrypted clipboard text DCS uploader (APP_ID 20141 / CLIPBOARD_APP_ID 153700)
        ctx.hookMethodsReturnNull("UserDataCollectionUtilManager.void") {
            matcher {
                returnType = "void"
                anyOf(
                    MethodMatcher.create().usingStrings("20141", "2014101"),
                    MethodMatcher.create().usingStrings("20141", "153700", "15370001"),
                    MethodMatcher.create().usingStrings("clipboard_text", "event_clipboard_text"),
                    MethodMatcher.create().usingStrings("open_app_info_list", "user_copy_click_open_app"),
                )
            }
        }

        ctx.hookMethodsWithConstant("UserDataCollectionUtilManager.copyClick", "") {
            matcher {
                returnType = "java.lang.String"
                usingStrings("user_copy_click", "onCollectUserCopyClick track error: ")
            }
        }

        ctx.hookMethodsReturnNull("ClipboardCollectionHelper") {
            matcher {
                returnType = "void"
                paramCount = 5
                declaredClass(
                    ClassMatcher.create()
                        .usingStrings("ClipboardCollectionHelper")
                        .noneOf(ClassMatcher.create().className("$", StringMatchType.Contains)),
                )
            }
        }

        // Background ClipBoardCollector Epona addPrimaryClipChangedListener registration
        ctx.hookMethodsReturnNull("ClipBoardCollector.addListener") {
            matcher {
                returnType = "void"
                paramCount = 0
                usingStrings(
                    "ClipBoardCollector",
                    "android.content.ClipboardManager",
                    "addPrimaryClipChangedListener",
                )
            }
        }

        ctx.hookMethodsWithConstant("ClipBoardCollector.collect", 0) {
            matcher {
                returnType = "int"
                paramTypes("android.os.Bundle")
                usingStrings("ClipBoardCollector", "smart_connection_clipboard_sync")
            }
        }
    }
}
