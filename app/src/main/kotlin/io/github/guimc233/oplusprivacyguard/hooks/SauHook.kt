package io.github.guimc233.oplusprivacyguard.hooks

import io.github.guimc233.oplusprivacyguard.HookContext

/**
 * Target: com.oplus.sau (System App Update Service - installed app list queries)
 */
object SauHook {

    fun hook(ctx: HookContext) {
        ctx.logInfo("Resolving hooks via DexKit")

        ctx.hookMethodsWithConstant("SetupZipService.queryAppList", false) {
            matcher {
                returnType = "boolean"
                usingStrings("RequestBuilderqueryAppList JSONException: ")
            }
        }
    }
}
