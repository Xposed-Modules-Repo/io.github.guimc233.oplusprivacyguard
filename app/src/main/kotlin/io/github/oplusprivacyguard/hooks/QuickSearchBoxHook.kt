package io.github.oplusprivacyguard.hooks

import io.github.oplusprivacyguard.HookContext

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
