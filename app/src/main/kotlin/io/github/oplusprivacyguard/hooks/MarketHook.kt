package io.github.oplusprivacyguard.hooks

import io.github.oplusprivacyguard.HookContext
import org.luckypray.dexkit.query.enums.StringMatchType
import org.luckypray.dexkit.query.matchers.ClassMatcher
import org.luckypray.dexkit.query.matchers.MethodMatcher

/**
 * Target: com.heytap.market (App Market background tracking & Miaozhen ad monitor)
 */
object MarketHook {

    fun hook(ctx: HookContext) {
        ctx.logInfo("Resolving hooks via DexKit")

        // MZMonitorImpl (Miaozhen third-party ad monitoring)
        val mzClasses = ctx.findClasses {
            matcher {
                usingStrings(
                    "MZMonitorImpl",
                    "https://adsfs-sdkconfig.heytapimage.com/common/track/mzsdkconfig.xml",
                )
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
    }
}
