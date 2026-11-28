package io.github.guimc233.oplusprivacyguard.hooks

import io.github.guimc233.oplusprivacyguard.HookContext
import org.luckypray.dexkit.query.matchers.ClassMatcher
import org.luckypray.dexkit.query.matchers.MethodMatcher

/**
 * Target: com.android.packageinstaller (OppoPackageInstaller)
 * Neutralizes cloud APK risk/existence/recommend lookups and OUID encryption helper
 * while leaving normal local APK installation intact.
 */
object PackageInstallerHook {

    fun hook(ctx: HookContext) {
        ctx.logInfo("Resolving hooks via DexKit")

        val cloudTaskClasses = ctx.findClasses {
            matcher {
                superClass = "android.os.AsyncTask"
                anyOf(
                    ClassMatcher.create().usingStrings("https://api.open.oppomobile.com/security/app-issue"),
                    ClassMatcher.create().usingStrings("https://api.open.oppomobile.com/security/judgeAppExistsCpd?"),
                    ClassMatcher.create().usingStrings("https://api.open.oppomobile.com/security/app-recommend/installed"),
                )
            }
        }

        // Return empty string so downstream "".equals(str) guards handle it cleanly without NPE.
        ctx.hookMethodsWithConstant("PackageInstaller.cloudTasks", "") {
            searchInClass(cloudTaskClasses)
            matcher {
                anyOf(
                    MethodMatcher.create().name("doInBackground").paramTypes("java.lang.Object[]"),
                    MethodMatcher.create().returnType("java.lang.String").paramTypes("java.lang.String[]"),
                )
            }
        }

        // OPlusPackageUtil.u -> HeytapIDSDK.getOUID(context) fallback zeros
        ctx.hookMethodsWithConstant("OPlusPackageUtil.getOUID", "000000000000000") {
            matcher {
                returnType = "java.lang.String"
                paramTypes("android.content.Context")
                usingStrings("000000000000000", "OPlusPackageUtil")
            }
        }
    }
}
