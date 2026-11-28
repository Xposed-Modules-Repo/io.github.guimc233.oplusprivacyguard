package io.github.guimc233.oplusprivacyguard.hooks

import io.github.guimc233.oplusprivacyguard.HookContext
import org.luckypray.dexkit.query.enums.StringMatchType
import org.luckypray.dexkit.query.matchers.ClassMatcher
import org.luckypray.dexkit.query.matchers.MethodMatcher

/**
 * Target: com.opos.ads (System Ad Engine)
 */
object AdsHook {

    fun hook(ctx: HookContext) {
        ctx.logInfo("Resolving hooks via DexKit")

        // UserPermissionSwitchController: override default-1 permission when unset
        ctx.hookMethodsWithConstant("UserPermissionSwitchController.isChecked", false) {
            matcher {
                returnType = "boolean"
                paramCount = 0
                usingStrings("UserPermissionSwitchController", "isChecked")
            }
        }

        ctx.hookMethodsWithConstant("AppProviderUtils.getUserPermission", false) {
            matcher {
                returnType = "boolean"
                paramTypes("android.content.Context")
                usingStrings("GET_system", "com_opos_ads_user_permission")
            }
        }

        // AdStrategyModel: strip full-app-list strategy payload & refresh calls
        ctx.hookMethodsWithConstant("AdStrategyModel.payload", ByteArray(0)) {
            matcher {
                returnType = "byte[]"
                paramCount = 0
                usingStrings("AdStrategyModel", "appListVersion", "getNetRequest dataVer=")
            }
        }

        ctx.hookMethodsReturnNull("AdStrategyModel.refresh") {
            matcher {
                name = "run"
                returnType = "void"
                usingStrings("AdStrategyModel", "resolve ad response fail")
            }
        }

        ctx.hookMethodsWithConstant("AdsUrl.mixAd", "") {
            matcher {
                returnType = "java.lang.String"
                usingStrings("https://adx.ads.heytapmobi.com/v1/mixapi/ad_list")
            }
        }

        // JSCommonEngine: strip device identifiers exposed to ad WebViews
        val jsEngineClasses = ctx.findClasses {
            matcher {
                usingStrings("JSCommonEngine", "getCommonApiVer=201")
                noneOf(ClassMatcher.create().className("$", StringMatchType.Contains))
            }
        }

        ctx.hookMethodsWithConstant("JSCommonEngine.getAndroidInfo", "{}") {
            searchInClass(jsEngineClasses)
            matcher {
                returnType = "java.lang.String"
                paramCount = 0
                usingStrings("getAndroidInfo = ")
            }
        }

        ctx.hookMethodsWithConstant("JSCommonEngine.deviceIds", "") {
            searchInClass(jsEngineClasses)
            matcher {
                returnType = "java.lang.String"
                paramCount = 0
                anyOf(
                    MethodMatcher.create().usingStrings("getImei="),
                    MethodMatcher.create().usingStrings("getDevId="),
                    MethodMatcher.create().usingStrings("getOUID="),
                    MethodMatcher.create().usingStrings("getDuId="),
                    MethodMatcher.create().usingStrings("getGuId="),
                    MethodMatcher.create().usingStrings("getLocalId="),
                )
            }
        }

        ctx.hookMethodsWithConstant("JSCommonEngine.getOUIDStatus", false) {
            searchInClass(jsEngineClasses)
            matcher {
                returnType = "boolean"
                paramCount = 0
                usingStrings("getOUIDStatus=")
            }
        }
    }
}
