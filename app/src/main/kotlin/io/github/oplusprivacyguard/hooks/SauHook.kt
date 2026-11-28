package io.github.oplusprivacyguard.hooks

import io.github.oplusprivacyguard.HookContext
import org.luckypray.dexkit.query.matchers.MethodMatcher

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

        ctx.hookMethodsReturnNull("SauRequestBuilder.queryAppList") {
            matcher {
                anyOf(
                    MethodMatcher.create().usingStrings("queryAppList json string = ", "appListQuery url="),
                    MethodMatcher.create().usingStrings("RequestBuilderqueryAppList JSONException."),
                )
            }
        }
    }
}
