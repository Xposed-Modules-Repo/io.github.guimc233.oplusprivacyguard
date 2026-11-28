package io.github.oplusprivacyguard.hooks

import io.github.oplusprivacyguard.HookContext
import org.luckypray.dexkit.query.matchers.MethodMatcher

/**
 * Target: com.coloros.phonemanager (Phone Manager cloud app-list scanners & anti-fraud uploads)
 */
object PhoneManagerHook {

    fun hook(ctx: HookContext) {
        ctx.logInfo("Resolving hooks via DexKit")

        CommonAdHooks.hookMiaozhenMonitor(ctx)

        ctx.hookMethodsReturnNull("PhoneManager.cloudScan") {
            matcher {
                name = "run"
                returnType = "void"
                anyOf(
                    MethodMatcher.create().usingStrings("CloudScan", "cloud scan request app numbers:"),
                    MethodMatcher.create().usingStrings("CloudScan", "Error processing apkParam "),
                )
            }
        }

        ctx.hookMethodsReturnNull("PhoneManager.riskScanPackages") {
            matcher {
                name = "run"
                returnType = "void"
                usingStrings(" riskScanPackages request app numbers:")
            }
        }

        ctx.hookMethodsReturnNull("GrayProductCloudScanner") {
            matcher {
                returnType = "void"
                usingStrings("GrayProductCloudScanner", "gray_product_last_sync_time")
            }
        }

        ctx.hookMethodsReturnNull("AdDefenderGlobalSyncer") {
            matcher {
                returnType = "void"
                usingStrings("AdDefenderGlobalSyncer", "ad_defender_last_sync_time")
            }
        }

        ctx.hookMethodsReturnNull("ThirdSpecialAppScanTrigger") {
            matcher {
                returnType = "void"
                usingStrings("20092", "job_scan_finish_time_third_special_app_trigger")
            }
        }

        ctx.hookMethodsWithConstant("PhoneManager.fraudDataSubmit", "") {
            matcher {
                returnType = "java.lang.Object"
                usingStrings("https://virusinfo-sec.heytapmobi.com/api/v1/fraud-data/submit")
            }
        }
    }
}
