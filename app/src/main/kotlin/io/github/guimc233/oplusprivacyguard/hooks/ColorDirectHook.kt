package io.github.guimc233.oplusprivacyguard.hooks

import io.github.guimc233.oplusprivacyguard.HookContext
import org.luckypray.dexkit.query.matchers.MethodMatcher

/**
 * Target: com.coloros.colordirectservice (Breeno Touch / TextIntent)
 */
object ColorDirectHook {

    fun hook(ctx: HookContext) {
        ctx.logInfo("Resolving hooks via DexKit")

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

        // Screen report switcher -> https://screen-report-cn.allawntech.com
        ctx.hookMethodsWithConstant("ScreenReport.isEnabled", false) {
            matcher {
                returnType = "boolean"
                paramCount = 0
                usingStrings(
                    "https://screen-report-cn.allawntech.com",
                    "013aad81fd701f5424f50b26ddc00b4c578c8f80c5e96baa2affff21c51384c1",
                )
            }
        }
    }
}
