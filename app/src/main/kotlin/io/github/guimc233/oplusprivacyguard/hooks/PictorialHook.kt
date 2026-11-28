package io.github.guimc233.oplusprivacyguard.hooks

import io.github.guimc233.oplusprivacyguard.HookContext
import org.luckypray.dexkit.query.enums.StringMatchType
import org.luckypray.dexkit.query.matchers.ClassMatcher
import org.luckypray.dexkit.query.matchers.MethodMatcher

/**
 * Target: com.heytap.pictorial (Lockscreen Magazine ad tracking & Cort telemetry uploader)
 */
object PictorialHook {

    fun hook(ctx: HookContext) {
        ctx.logInfo("Resolving hooks via DexKit")

        CommonAdHooks.hookMiaozhenMonitor(ctx)

        val cortClasses = ctx.findClasses {
            matcher {
                usingStrings("CortNewUploader", "http://cort-report-cn.heytapmobi.com")
                noneOf(ClassMatcher.create().className("$", StringMatchType.Contains))
            }
        }
        ctx.hookMethodsWithConstant("CortNewUploader.upload", false) {
            searchInClass(cortClasses)
            matcher {
                returnType = "boolean"
            }
        }
        ctx.hookMethodsReturnNull("CortNewUploader.void") {
            searchInClass(cortClasses)
            matcher {
                returnType = "void"
                noneOf(
                    MethodMatcher.create().name("<init>"),
                    MethodMatcher.create().name("<clinit>"),
                )
            }
        }

        ctx.hookMethodsReturnNull("MagazineActionLog") {
            matcher {
                returnType = "void"
                usingStrings("magzineStatistic/actionLog")
            }
        }
    }
}
