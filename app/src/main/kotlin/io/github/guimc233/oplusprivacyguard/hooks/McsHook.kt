package io.github.guimc233.oplusprivacyguard.hooks

import io.github.guimc233.oplusprivacyguard.HookContext
import org.luckypray.dexkit.query.enums.StringMatchType
import org.luckypray.dexkit.query.matchers.ClassMatcher
import org.luckypray.dexkit.query.matchers.MethodMatcher

/**
 * Target: com.heytap.mcs (MCS Push Channel scene-tag & installed-app whitelist telemetry)
 */
object McsHook {

    fun hook(ctx: HookContext) {
        ctx.logInfo("Resolving hooks via DexKit")

        val sceneTagClasses = ctx.findClasses {
            matcher {
                usingStrings(
                    "SceneTagUploader",
                    "https://api.push.oppomobile.com/server/v1/device/sceneTag/upload",
                )
                noneOf(ClassMatcher.create().className("$", StringMatchType.Contains))
            }
        }
        ctx.hookMethodsReturnNull("Mcs.sceneTagUpload") {
            searchInClass(sceneTagClasses)
            matcher {
                returnType = "void"
                noneOf(
                    MethodMatcher.create().name("<init>"),
                    MethodMatcher.create().name("<clinit>"),
                )
            }
        }

        ctx.hookMethodsWithConstant("Mcs.notificationWhiteAppList", "[]") {
            matcher {
                returnType = "java.lang.String"
                usingStrings("notificationWhiteAppListToJson--toJson ")
            }
        }

        ctx.hookMethodsReturnNull("Mcs.exposure") {
            matcher {
                returnType = "void"
                usingStrings("is_mcs_upload")
            }
        }
    }
}
