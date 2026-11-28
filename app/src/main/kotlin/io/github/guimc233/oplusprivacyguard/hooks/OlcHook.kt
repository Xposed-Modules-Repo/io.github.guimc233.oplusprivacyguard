package io.github.guimc233.oplusprivacyguard.hooks

import io.github.guimc233.oplusprivacyguard.HookContext

/**
 * Target: com.oplus.olc (Oplus Log Core - optional scope)
 */
object OlcHook {

    fun hook(ctx: HookContext) {
        ctx.logInfo("Resolving hooks via DexKit")

        // Block remote MCS push log-collection triggers
        ctx.hookMethodsReturnNull("OlcPushMessageService.processMessage") {
            matcher {
                returnType = "void"
                paramCount = 2
                usingStrings("OlcPush.OlcPushMessageService", "processDataMessage: ")
            }
        }

        // Block DCS retry log upload checks and form submission
        ctx.hookMethodsWithConstant("RetryLogUploadTaskManager.initGate", false) {
            matcher {
                returnType = "boolean"
                paramTypes("android.content.Context")
                usingStrings("RetryLogUploadTaskManager: context can not be null.")
            }
        }

        ctx.hookMethodsReturnNull("RetryLogUploadTaskManager.submitForm") {
            matcher {
                returnType = "void"
                paramCount = 2
                usingStrings("dcs_submit_form_error")
            }
        }

        // Block OLC uploader retry gate
        ctx.hookMethodsWithConstant("RetryUploadTaskManager.initGate", false) {
            matcher {
                returnType = "boolean"
                paramTypes("android.content.Context")
                usingStrings("RetryLogUploadTaskManager: context is null.")
            }
        }
    }
}
