package io.github.oplusprivacyguard.hooks

import io.github.oplusprivacyguard.HookContext

/**
 * Target: com.heytap.mcs (MCS Push Channel scene-tag & installed-app whitelist telemetry)
 */
object McsHook {

    fun hook(ctx: HookContext) {
        ctx.logInfo("Resolving hooks via DexKit")

        ctx.hookMethodsReturnNull("Mcs.sceneTagUpload") {
            matcher {
                usingStrings("https://api.push.oppomobile.com/server/v1/device/sceneTag/upload")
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
