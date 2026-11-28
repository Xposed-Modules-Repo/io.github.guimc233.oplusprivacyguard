package io.github.oplusprivacyguard.hooks

import io.github.oplusprivacyguard.HookContext

/**
 * Target: com.heytap.quicksearchbox (Global Search uninstalled-app reporting & ad stat trackers)
 */
object QuickSearchBoxHook {

    fun hook(ctx: HookContext) {
        ctx.logInfo("Resolving hooks via DexKit")

        CommonAdHooks.hookMiaozhenMonitor(ctx)
        CommonAdHooks.hookHeytapAdStatUrls(ctx)

        ctx.hookMethodsReturnNull("QuickSearch.uninstalledAppReport") {
            matcher {
                name = "run"
                returnType = "void"
                usingStrings("buildUninstalledAppJson: ")
            }
        }
    }
}
