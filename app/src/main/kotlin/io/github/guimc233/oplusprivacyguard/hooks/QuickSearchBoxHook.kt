package io.github.guimc233.oplusprivacyguard.hooks

import io.github.guimc233.oplusprivacyguard.HookContext

/**
 * Target: com.heytap.quicksearchbox (Global Search Miaozhen monitor & ad stat trackers)
 */
object QuickSearchBoxHook {

    fun hook(ctx: HookContext) {
        ctx.logInfo("Resolving hooks via DexKit")

        CommonAdHooks.hookMiaozhenMonitor(ctx)
        CommonAdHooks.hookHeytapAdStatUrls(ctx)
    }
}
