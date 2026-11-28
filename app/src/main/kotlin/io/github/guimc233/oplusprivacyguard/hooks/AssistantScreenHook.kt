package io.github.guimc233.oplusprivacyguard.hooks

import io.github.guimc233.oplusprivacyguard.HookContext

/**
 * Target: com.coloros.assistantscreen (Breeno Feed Miaozhen ad monitor & mixapi ad list)
 */
object AssistantScreenHook {

    fun hook(ctx: HookContext) {
        ctx.logInfo("Resolving hooks via DexKit")

        CommonAdHooks.hookMiaozhenMonitor(ctx)

        ctx.hookMethodsWithConstant("AssistantScreen.mixAdUrl", "") {
            matcher {
                returnType = "java.lang.String"
                usingStrings("https://adx.ads.heytapmobi.com/v1/mixapi/ad_list")
            }
        }
    }
}
