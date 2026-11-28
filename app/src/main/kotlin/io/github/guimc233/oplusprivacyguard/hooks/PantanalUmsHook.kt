package io.github.guimc233.oplusprivacyguard.hooks

import io.github.guimc233.oplusprivacyguard.HookContext

/**
 * Target: com.oplus.pantanal.ums (Ubiquitous Service / Breeno Suggestions)
 */
object PantanalUmsHook {

    fun hook(ctx: HookContext) {
        ctx.logInfo("Resolving hooks via DexKit")

        // PhoneStateInfoUploader -> https://nearby.dc.oppomobile.com/api/v2/report_position
        ctx.hookMethodsReturnNull("reportPosition") {
            matcher {
                returnType = "void"
                usingStrings(
                    "https://nearby.dc.oppomobile.com/api/v2/report_position",
                    "oppo_center_controller_url_user_api",
                )
            }
        }

        // PhoneStateInfoUploader -> DCS event 201560302 (lat/lon, address, Wi-Fi SSID/BSSID)
        ctx.hookMethodsReturnNull("dcsLocationUpload") {
            matcher {
                returnType = "void"
                usingStrings(
                    "PhoneStateInfoDcsUpload",
                    "personal_information_switch_status",
                    "automatic_learning_switch",
                )
            }
        }

        // UploadModelService -> https://breeno.apps.coloros.com/sms-model/v1/upload
        ctx.hookMethodsReturnNull("smsModelUpload") {
            matcher {
                returnType = "void"
                usingStrings(
                    "UploadModelService",
                    "https://breeno.apps.coloros.com/sms-model/v1/upload",
                )
            }
        }

        // App category uploader -> https://ilighthouse.apps.coloros.com/observer/appInfo/getCategorys
        ctx.hookMethodsReturnNull("appCategoryUpload") {
            matcher {
                returnType = "void"
                paramTypes("java.lang.String[]")
                usingStrings(
                    "https://ilighthouse.apps.coloros.com/observer/appInfo/getCategorys",
                    "appPackages",
                )
            }
        }
    }
}
