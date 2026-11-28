package io.github.guimc233.oplusprivacyguard.hooks

import io.github.guimc233.oplusprivacyguard.HookContext
import org.luckypray.dexkit.query.enums.StringMatchType
import org.luckypray.dexkit.query.matchers.ClassMatcher
import org.luckypray.dexkit.query.matchers.MethodMatcher

/**
 * Shared DexKit matchers reused across multiple system packages that embed the same ad/track SDKs.
 */
object CommonAdHooks {

    fun hookMiaozhenMonitor(ctx: HookContext, requireClassNameTag: Boolean = false) {
        val mzClasses = ctx.findClasses {
            matcher {
                if (requireClassNameTag) {
                    usingStrings(
                        "MZMonitorImpl",
                        "https://adsfs-sdkconfig.heytapimage.com/common/track/mzsdkconfig.xml",
                    )
                } else {
                    usingStrings("https://adsfs-sdkconfig.heytapimage.com/common/track/mzsdkconfig.xml")
                }
                noneOf(ClassMatcher.create().className("$", StringMatchType.Contains))
            }
        }
        ctx.hookMethodsReturnNull("MZMonitorImpl") {
            searchInClass(mzClasses)
            matcher {
                returnType = "void"
                noneOf(
                    MethodMatcher.create().name("<init>"),
                    MethodMatcher.create().name("<clinit>"),
                )
            }
        }
    }

    fun hookHeytapAdStatUrls(ctx: HookContext) {
        ctx.hookMethodsWithConstant("HeytapAdStatUrls", "") {
            matcher {
                returnType = "java.lang.String"
                anyOf(
                    MethodMatcher.create().usingStrings("https://stg-data.ads.heytapmobi.com/monitor/stat/err"),
                    MethodMatcher.create().usingStrings("https://stg-data.ads.heytapmobi.com/proxy/strategy/"),
                )
            }
        }
    }
}
