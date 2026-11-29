package io.github.guimc233.oplusprivacyguard.hooks.systemserver

import io.github.guimc233.oplusprivacyguard.HookContext

/**
 * Group A (`system_server`): intercepts the bootclasspath `OplusStatisticsImpl` three-way
 * telemetry funnel (DRS / DCS / Atom) and `CommonDcsUploader` + HAL hidden-API/uptime reporting.
 */
internal object SystemTelemetryHook {

    fun hook(ctx: HookContext) {
        SystemServerReflect.hookVoidMethods(
            ctx = ctx,
            className = "com.oplus.util.OplusStatisticsImpl",
            label = "OplusStatisticsImpl.funnel",
            methodNames = setOf("onCommon", "onCommonSync", "flush"),
        )

        SystemServerReflect.hookVoidMethods(
            ctx = ctx,
            className = "com.android.server.pm.CommonDcsUploader",
            label = "CommonDcsUploader.upload",
            methodNames = setOf(
                "sendToCommonDcsUpload",
                "sendDcsCustomizeImpl",
                "handleGetUptimeAlarm",
                "handleAddEventMsg",
            ),
        )

        SystemServerReflect.hookConstantMethods(
            ctx = ctx,
            className = "com.android.server.pm.CommonDcsUploader\$CommonDcsAidlHalService",
            label = "CommonDcsAidlHalService.notify",
            methodNames = setOf("notifyMsgToCommonDcs"),
            constant = 0,
            paramCount = 3,
            returnType = Int::class.javaPrimitiveType,
        )
    }
}
