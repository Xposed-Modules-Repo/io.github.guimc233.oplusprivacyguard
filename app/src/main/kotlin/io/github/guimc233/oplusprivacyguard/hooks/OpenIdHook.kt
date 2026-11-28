package io.github.guimc233.oplusprivacyguard.hooks

import io.github.guimc233.oplusprivacyguard.HookContext
import org.luckypray.dexkit.query.enums.StringMatchType
import org.luckypray.dexkit.query.matchers.ClassMatcher
import org.luckypray.dexkit.query.matchers.MethodMatcher

/**
 * Target: com.heytap.openid (OAID / OUID / DUID / GUID Service)
 */
object OpenIdHook {

    fun hook(ctx: HookContext) {
        ctx.logInfo("Resolving hooks via DexKit")

        // DcsHelper: block multi-user installed-app OAID scan & telemetry uploads
        val dcsClasses = ctx.findClasses {
            matcher {
                usingStrings("20200520", "UploadTrack oaidType", "1630")
                noneOf(ClassMatcher.create().className("$", StringMatchType.Contains))
            }
        }
        ctx.hookMethodsReturnNull("DcsHelper.void") {
            searchInClass(dcsClasses)
            matcher {
                returnType = "void"
                noneOf(
                    MethodMatcher.create().name("<init>"),
                    MethodMatcher.create().name("<clinit>"),
                    MethodMatcher.create().name("init"),
                    MethodMatcher.create().name("initDcsSdk"),
                )
            }
        }
        ctx.hookMethodsWithConstant("DcsHelper.onCommonBatch", false) {
            searchInClass(dcsClasses)
            matcher {
                returnType = "boolean"
            }
        }

        // KMS DcsHelper
        val kmsDcsClasses = ctx.findClasses {
            matcher {
                usingStrings("2020001", "net_call_info", "exception_log")
                noneOf(ClassMatcher.create().className("$", StringMatchType.Contains))
            }
        }
        ctx.hookMethodsReturnNull("KmsDcsHelper") {
            searchInClass(kmsDcsClasses)
            matcher {
                returnType = "void"
                noneOf(
                    MethodMatcher.create().name("<init>"),
                    MethodMatcher.create().name("<clinit>"),
                )
            }
        }

        // IdentifyManager: block network fetch to omes-sec.heytapmobi.com
        ctx.hookMethodsWithConstant("IdentifyManager.canFetchFromNet", false) {
            matcher {
                returnType = "boolean"
                paramTypes("android.content.Context", "java.lang.String")
                usingStrings(": 3012", ": 3013:")
            }
        }
        ctx.hookMethodsWithConstant("IdentifyManager.queryDUIDFromNet", "") {
            matcher {
                returnType = "java.lang.String"
                paramTypes(
                    "android.content.Context",
                    "java.lang.String",
                    "java.lang.String",
                    "int",
                )
                usingStrings("-4004", "4012")
            }
        }
    }
}
