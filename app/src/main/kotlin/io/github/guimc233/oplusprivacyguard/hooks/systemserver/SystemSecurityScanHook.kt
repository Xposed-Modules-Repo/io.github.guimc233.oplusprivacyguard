package io.github.guimc233.oplusprivacyguard.hooks.systemserver

import io.github.guimc233.oplusprivacyguard.HookContext
import org.json.JSONObject

/**
 * Group B (`system_server`): blocks root state persistence and `/proc` injection/ELF memory scans.
 */
internal object SystemSecurityScanHook {

    fun hook(ctx: HookContext) {
        SystemServerReflect.hookVoidMethods(
            ctx = ctx,
            className = "com.android.server.am.UserControllerExtImpl",
            label = "UserControllerExtImpl.recordRootState",
            methodNames = setOf("recordRootState"),
            paramCount = 0,
        )

        SystemServerReflect.hookMethodsByName(
            ctx = ctx,
            className = "com.android.server.oplus.SecurityEcosystem",
            label = "SecurityEcosystem.checkPackagesMaps",
            methodNames = setOf("checkPackagesMaps"),
            paramCount = 3,
            returnType = String::class.java,
        ) { method, chain ->
            val pkgs = chain.args.getOrNull(1) as? List<*>
            val cleanResult = JSONObject().apply {
                pkgs?.forEach { item ->
                    val pkg = item as? String
                    if (!pkg.isNullOrEmpty()) {
                        put(pkg, "null")
                    }
                }
            }.toString()
            ctx.notifyBlocked(
                "${ctx.packageName}#SecurityEcosystem.checkPackagesMaps:${method.name}",
                "SecurityEcosystem#checkPackagesMaps -> ${pkgs?.size ?: 0} pkg(s) clean",
                chain.args,
            )
            cleanResult
        }

        SystemServerReflect.hookConstantMethods(
            ctx = ctx,
            className = "com.android.server.oplus.SecurityEcosystem",
            label = "SecurityEcosystem.getPartRunningElfPaths",
            methodNames = setOf("getPartRunningElfPaths"),
            constant = emptyList<String>(),
            paramCount = 1,
            returnType = List::class.java,
        )
    }
}
