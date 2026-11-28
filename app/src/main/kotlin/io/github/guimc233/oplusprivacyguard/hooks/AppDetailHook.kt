package io.github.guimc233.oplusprivacyguard.hooks

import io.github.guimc233.oplusprivacyguard.HookContext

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
