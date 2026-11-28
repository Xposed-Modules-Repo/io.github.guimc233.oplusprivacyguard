package io.github.guimc233.oplusprivacyguard.hooks

import io.github.guimc233.oplusprivacyguard.HookContext
import org.luckypray.dexkit.query.enums.StringMatchType
import org.luckypray.dexkit.query.matchers.ClassMatcher
import org.luckypray.dexkit.query.matchers.MethodMatcher

/**
 * Target: com.oplus.dmp (Data Management Platform / AI Search / OpenClaw sync)
 */
object DmpHook {

    fun hook(ctx: HookContext) {
        ctx.logInfo("Resolving hooks via DexKit")

        // ClawUploader -> https://u.bot.heytapmobi.com (multipart file upload & parse notify)
        val clawClasses = ctx.findClasses {
            matcher {
                usingStrings("ClawUploader", "https://u.bot.heytapmobi.com", "openclaw")
                noneOf(ClassMatcher.create().className("$", StringMatchType.Contains))
            }
        }
        ctx.hookMethodsReturnNull("ClawUploader.uploadFile") {
            searchInClass(clawClasses)
            matcher {
                paramTypes("java.io.File")
                anyOf(
                    MethodMatcher.create().usingStrings("uploadRaw: get jsonBody jsonString is null"),
                    MethodMatcher.create().usingStrings("execute: upload failed after 5 attempts for "),
                )
            }
        }
        ctx.hookMethodsWithConstant("ClawUploader.notifyParse", false) {
            searchInClass(clawClasses)
            matcher {
                returnType = "boolean"
                paramTypes("java.util.List")
                usingStrings("notifyParse: get buildParseBody jsonString is null")
            }
        }

        // HeyTap UploadManager (HLog / usetrace.db remote log-salvage uploads)
        val upMgrClasses = ctx.findClasses {
            matcher {
                usingStrings("UpMgr", "/usertrace/log/cdn/config/", "upload_log_info")
                noneOf(ClassMatcher.create().className("$", StringMatchType.Contains))
            }
        }
        ctx.hookMethodsReturnNull("UploadManager") {
            searchInClass(upMgrClasses)
            matcher {
                returnType = "void"
                anyOf(
                    MethodMatcher.create().usingStrings("doMultiUpload body:"),
                    MethodMatcher.create().usingStrings("/usertrace/log/cdn/config/", "cdn.gz"),
                    MethodMatcher.create().usingStrings("report upload fail : reportBody is null"),
                    MethodMatcher.create().usingStrings("doStatusReportForCdn finalUrl : "),
                    MethodMatcher.create().usingStrings("uploadMultiFile body:"),
                    MethodMatcher.create().usingStrings("upload task need wifi connect"),
                )
            }
        }
    }
}
