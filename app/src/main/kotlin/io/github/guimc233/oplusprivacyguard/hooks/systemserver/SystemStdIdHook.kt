package io.github.guimc233.oplusprivacyguard.hooks.systemserver

import io.github.guimc233.oplusprivacyguard.HookContext

/**
 * Group D (`system_server`): blocks built-in `StdIDManager` GUID/DUID/AUID/APID/OUID queries.
 */
internal object SystemStdIdHook {

    fun hook(ctx: HookContext) {
        SystemServerReflect.hookConstantMethods(
            ctx = ctx,
            className = "com.android.server.notification.StdIDManager",
            label = "StdIDManager.getStdid",
            methodNames = setOf("getStdid"),
            constant = "",
            paramCount = 3,
            returnType = String::class.java,
        )
    }
}
