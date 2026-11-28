package io.github.guimc233.oplusprivacyguard.hooks

import io.github.guimc233.oplusprivacyguard.HookContext

/**
 * Target: com.oplus.games (Game Center installed-package scan, soporcollect telemetry & Miaozhen monitor)
 */
object GamesHook {

    fun hook(ctx: HookContext) {
        ctx.logInfo("Resolving hooks via DexKit")

        CommonAdHooks.hookMiaozhenMonitor(ctx)

        ctx.hookMethodsWithConstant("Games.installedPkgListScan", emptyList<Any>()) {
            matcher {
                returnType = "java.util.List"
                usingStrings(
                    "installedPkgList = ",
                    "getInstalledNotSystemPkgList: CTA not allowed, skip getInstalledPackages",
                )
            }
        }

        ctx.hookMethodsWithConstant("Games.soporCollectUrl", "") {
            matcher {
                returnType = "java.lang.String"
                usingStrings("/soporcollect")
            }
        }
    }
}
