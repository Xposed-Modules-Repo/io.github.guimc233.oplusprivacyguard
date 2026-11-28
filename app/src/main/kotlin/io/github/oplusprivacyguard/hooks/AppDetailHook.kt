package io.github.oplusprivacyguard.hooks

import io.github.oplusprivacyguard.HookContext

/**
 * Target: com.oplus.appdetail (App Detail / Install Verification SDK trackers)
 */
object AppDetailHook {

    fun hook(ctx: HookContext) {
        ctx.logInfo("Resolving hooks via DexKit")

        CommonAdHooks.hookMiaozhenMonitor(ctx)
        CommonAdHooks.hookHeytapAdStatUrls(ctx)
    }
}
