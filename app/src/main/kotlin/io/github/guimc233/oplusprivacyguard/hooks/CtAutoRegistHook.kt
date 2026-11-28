package io.github.guimc233.oplusprivacyguard.hooks

import io.github.guimc233.oplusprivacyguard.HookContext

/**
 * Target: com.oppo.ctautoregist (China Telecom silent SMS / HTTPS auto-registration)
 */
object CtAutoRegistHook {

    fun hook(ctx: HookContext) {
        ctx.logInfo("Resolving hooks via DexKit")

        ctx.hookMethodsReturnNull("CtAutoRegist.silentSms") {
            matcher {
                returnType = "void"
                usingStrings("10659401")
            }
        }

        ctx.hookMethodsWithConstant("CtAutoRegist.typdmUpload", "") {
            matcher {
                returnType = "java.lang.String"
                usingStrings("https://typdm.tydevice.com?jsonstr=")
            }
        }
    }
}
