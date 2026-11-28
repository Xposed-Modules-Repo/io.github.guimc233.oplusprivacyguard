package io.github.oplusprivacyguard.hooks

import io.github.oplusprivacyguard.HookContext
import org.luckypray.dexkit.query.enums.StringMatchType
import org.luckypray.dexkit.query.matchers.ClassMatcher
import org.luckypray.dexkit.query.matchers.MethodMatcher

/**
 * Target: com.heytap.market (App Market background tracking, installed-app sync, & Miaozhen monitor)
 */
object MarketHook {

    fun hook(ctx: HookContext) {
        ctx.logInfo("Resolving hooks via DexKit")

        CommonAdHooks.hookMiaozhenMonitor(ctx, requireClassNameTag = true)

        // Nearx TrackApi (matched dynamically by class strings + parameter signatures)
        val trackApiClasses = ctx.findClasses {
            matcher {
                usingStrings("Track.TrackApi", "\$duration")
                noneOf(ClassMatcher.create().className("$", StringMatchType.Contains))
            }
        }
        ctx.hookMethodsReturnNull("TrackApi.trackMap") {
            searchInClass(trackApiClasses)
            matcher {
                returnType = "void"
                paramTypes("java.lang.String", "java.lang.String", "java.util.Map")
            }
        }
        ctx.hookMethodsReturnNull("TrackApi.trackJson") {
            searchInClass(trackApiClasses)
            matcher {
                returnType = "void"
                paramTypes("java.lang.String", "java.lang.String", "org.json.JSONObject")
            }
        }
        ctx.hookMethodsReturnNull("TrackApi.trackEvent") {
            searchInClass(trackApiClasses)
            matcher {
                returnType = "void"
                paramTypes("java.lang.String", "java.lang.String")
            }
        }

        // AppUsagePushNotificationUtil tracking error reporter
        ctx.hookMethodsReturnNull("AppUsagePushTrack") {
            matcher {
                returnType = "void"
                paramTypes("java.lang.String", "java.lang.String")
                usingStrings("10002", "1572", "error_code")
            }
        }

        // Installed-app / cloned-app list sync & cloud app-list scanning
        ctx.hookMethodsReturnNull("Market.appListSync") {
            matcher {
                returnType = "void"
                anyOf(
                    MethodMatcher.create().usingStrings("app_list_sync"),
                    MethodMatcher.create().usingStrings("installed_app_sync"),
                )
            }
        }

        ctx.hookMethodsReturnNull("Market.cloudScan") {
            matcher {
                name = "run"
                returnType = "void"
                anyOf(
                    MethodMatcher.create().usingStrings(" cloud scan request app numbers:"),
                    MethodMatcher.create().usingStrings(" action scan request app numbers:"),
                )
            }
        }

        ctx.hookMethodsReturnNull("Market.syncClonedAppList") {
            matcher {
                returnType = "android.os.Bundle"
                usingStrings("syncClonedAppList appListJson.length=")
            }
        }

        ctx.hookMethodsReturnNull("Market.permissionUsageSync") {
            matcher {
                usingStrings(
                    "AppUsageStatsManager",
                    "start queryAndAggregatePermissionUsageStats syncTime: ",
                )
            }
        }
    }
}
