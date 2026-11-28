package io.github.guimc233.oplusprivacyguard.hooks

import io.github.guimc233.oplusprivacyguard.HookContext
import org.luckypray.dexkit.query.enums.StringMatchType
import org.luckypray.dexkit.query.matchers.ClassMatcher
import org.luckypray.dexkit.query.matchers.MethodMatcher

/**
 * Target: com.oplus.statistics.rom (DCS Central Telemetry)
 */
object StatisticsRomHook {

    fun hook(ctx: HookContext) {
        ctx.logInfo("Resolving hooks via DexKit")

        val uploadThreadClasses = ctx.findClasses {
            matcher {
                usingStrings("UploadThread", "upload dau any way")
                noneOf(ClassMatcher.create().className("$", StringMatchType.Contains))
            }
        }

        ctx.hookMethodsReturnNull("UploadThread.run") {
            searchInClass(uploadThreadClasses)
            matcher {
                name = "run"
                returnType = "void"
                paramCount = 0
            }
        }

        ctx.hookMethodsReturnNull("UploadThread.forceDau") {
            searchInClass(uploadThreadClasses)
            matcher {
                returnType = "void"
                paramCount = 0
                usingStrings("upload dau any way")
            }
        }

        ctx.hookMethodsWithConstant("UploadThread.bypassChecks", false) {
            searchInClass(uploadThreadClasses)
            matcher {
                returnType = "boolean"
                paramCount = 1
            }
        }

        val dataCheckClasses = ctx.findClasses {
            matcher {
                usingStrings("DataCheck", "PKG_%s", "LAUNCH_%s")
                noneOf(ClassMatcher.create().className("$", StringMatchType.Contains))
            }
        }

        ctx.hookMethodsWithConstant("DataCheck.flags", false) {
            searchInClass(dataCheckClasses)
            matcher {
                returnType = "boolean"
            }
        }

        ctx.hookMethodsReturnNull("AppListUpload") {
            matcher {
                returnType = "void"
                paramCount = 0
                usingStrings("applist")
                declaredClass {
                    usingStrings("is_first_time_report", "appList")
                }
            }
        }

        val preInstallUploadClasses = ctx.findClasses {
            matcher {
                usingStrings("uploadPreInstallAppListInfo: content = ")
                noneOf(ClassMatcher.create().className("$", StringMatchType.Contains))
            }
        }
        ctx.hookMethodsReturnNull("PreInstallAppListUpload") {
            searchInClass(preInstallUploadClasses)
            matcher {
                returnType = "void"
                noneOf(
                    MethodMatcher.create().name("<init>"),
                    MethodMatcher.create().name("<clinit>"),
                )
            }
        }

        val appListRecorderClasses = ctx.findClasses {
            matcher {
                usingStrings("AppListRecorder", "SP_LAST_RECORD_TIME_APPLIST", "addPreInstallList")
                noneOf(ClassMatcher.create().className("$", StringMatchType.Contains))
            }
        }
        ctx.hookMethodsReturnNull("AppListRecorder") {
            searchInClass(appListRecorderClasses)
            matcher {
                returnType = "void"
                noneOf(
                    MethodMatcher.create().name("<init>"),
                    MethodMatcher.create().name("<clinit>"),
                )
            }
        }

        ctx.hookMethodsReturnNull("BaseDataToDcc") {
            matcher {
                name = "invoke"
                returnType = "void"
                paramCount = 0
                anyOf(
                    MethodMatcher.create().usingStrings("AppListToDcc", "syncAppList"),
                    MethodMatcher.create().usingStrings("ro.boot.flash.locked", "user_lang"),
                    MethodMatcher.create().usingStrings("common_body", "actionType", "appPackage"),
                    MethodMatcher.create().usingStrings("common_body", "install_caller", "app_package"),
                    MethodMatcher.create().usingStrings("event_time", "android_version", "app_package"),
                )
            }
        }

        ctx.hookMethodsReturnNull("DauUpload") {
            matcher {
                returnType = "void"
                paramCount = 0
                usingStrings("uploadDauInfo data list size = 0", "dau")
            }
        }

        ctx.hookMethodsReturnNull("InstallUpload") {
            matcher {
                returnType = "void"
                paramCount = 0
                usingStrings("uploadInstallInfo data list size = 0", "install")
            }
        }
    }
}
