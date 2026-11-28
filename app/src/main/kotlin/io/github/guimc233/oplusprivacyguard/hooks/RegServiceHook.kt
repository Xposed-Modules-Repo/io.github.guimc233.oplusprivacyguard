package io.github.guimc233.oplusprivacyguard.hooks

import io.github.guimc233.oplusprivacyguard.HookContext
import org.luckypray.dexkit.query.enums.StringMatchType
import org.luckypray.dexkit.query.matchers.ClassMatcher
import org.luckypray.dexkit.query.matchers.MethodMatcher

/**
 * Target: com.coloros.regservice (Richinfo DMController auto-registration, app & telemetry collection)
 */
object RegServiceHook {

    fun hook(ctx: HookContext) {
        ctx.logInfo("Resolving hooks via DexKit")

        val dmClasses = ctx.findClasses {
            matcher {
                usingStrings("自注册", "应用采集", "心跳采集")
                noneOf(ClassMatcher.create().className("$", StringMatchType.Contains))
            }
        }
        ctx.hookMethodsReturnNull("DMController") {
            searchInClass(dmClasses)
            matcher {
                returnType = "void"
                noneOf(
                    MethodMatcher.create().name("<init>"),
                    MethodMatcher.create().name("<clinit>"),
                )
            }
        }
    }
}
