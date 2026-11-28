package io.github.guimc233.oplusprivacyguard.hooks

import io.github.guimc233.oplusprivacyguard.HookContext

/**
 * Target: com.mobiletools.systemhelper (China Unicom DM terminal auto-registration, app usage
 * telemetry, signal collection, and embedded Baidu Location SDK reporting)
 */
object SystemHelperHook {

    fun hook(ctx: HookContext) {
        ctx.logInfo("Resolving hooks via DexKit")

        // 1. Force operator_service_improve_plan permission checks to false
        ctx.hookMethodsWithConstant("SystemHelper.userPermission", false) {
            matcher {
                returnType = "boolean"
                usingStrings("operator_service_improve_plan", "checkUserPermission:")
            }
        }

        // 2. Block China Unicom DM HTTP registration & encrypted JSON upload threads
        ctx.hookMethodsReturnNull("SystemHelper.registerThreadRun") {
            matcher {
                returnType = "void"
                usingStrings("RegisterThread", "GlobalSetting.isUserPermissionOpen is ")
            }
        }

        ctx.hookMethodsWithConstant("SystemHelper.registerPost", false) {
            matcher {
                returnType = "boolean"
                usingStrings("RegisterThread", "register postString：")
            }
        }

        ctx.hookMethodsWithConstant("SystemHelper.registerMncCheck", false) {
            matcher {
                returnType = "boolean"
                usingStrings("RegisterThread", "mnc is not in china!")
            }
        }

        ctx.hookMethodsWithConstant("SystemHelper.historyPost", false) {
            matcher {
                returnType = "boolean"
                usingStrings("HistoryPostThread", " ,postString：")
            }
        }

        ctx.hookMethodsWithConstant("SystemHelper.httpSend", false) {
            matcher {
                returnType = "boolean"
                usingStrings("HttpHelper", "sendHttpRequest() path = ", "application/encrypted-json")
            }
        }

        // 3. Block embedded Baidu Location SDK startup & network verify/offline_loc/long-conn
        ctx.hookMethodsReturnNull("SystemHelper.baiduLocStart") {
            matcher {
                returnType = "void"
                usingStrings("GetSignalInfoReceiver", "mLocationClient start!")
            }
        }

        ctx.hookMethodsReturnNull("SystemHelper.baiduSdkVerify") {
            matcher {
                returnType = "void"
                usingStrings("https://api.map.baidu.com/sdkcs/verify")
            }
        }

        ctx.hookMethodsReturnNull("SystemHelper.baiduOfflineLoc") {
            matcher {
                returnType = "void"
                usingStrings("https://ofloc.map.baidu.com/offline_loc")
            }
        }

        ctx.hookMethodsReturnNull("SystemHelper.baiduLongConn") {
            matcher {
                returnType = "void"
                usingStrings("https://itsdata.map.baidu.com/long-conn-gps/sdk.php")
            }
        }

        // 4. Short-circuit app info / signal / scheduled registration receivers & background jobs
        ctx.hookMethodsReturnNull("SystemHelper.appInfoReceiver") {
            matcher {
                returnType = "void"
                usingStrings("AppInfoRegisterReceiver", "onReceive-->intent action: ")
            }
        }

        ctx.hookMethodsReturnNull("SystemHelper.signalInfoReceiver") {
            matcher {
                returnType = "void"
                usingStrings("SignalInfoRegisterReceiver", "onReceive-->intent action: ")
            }
        }

        ctx.hookMethodsReturnNull("SystemHelper.scheduleReceiver") {
            matcher {
                returnType = "void"
                usingStrings("ScheduleRegisterReceiver", "onReceive-->intent action: ")
            }
        }

        ctx.hookMethodsReturnNull("SystemHelper.registerIntentService") {
            matcher {
                declaredClass = "com.mobiletools.systemhelper.service.RegisterIntentService"
                name = "onHandleIntent"
                returnType = "void"
            }
        }

        ctx.hookMethodsWithConstant("SystemHelper.registerJobService", false) {
            matcher {
                returnType = "boolean"
                usingStrings("on start jobId: ")
            }
        }
    }
}
