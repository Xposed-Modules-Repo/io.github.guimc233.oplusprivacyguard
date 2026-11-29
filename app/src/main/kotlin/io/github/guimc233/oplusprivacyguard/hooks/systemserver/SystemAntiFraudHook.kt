package io.github.guimc233.oplusprivacyguard.hooks.systemserver

import io.github.guimc233.oplusprivacyguard.HookContext

/**
 * Group C (`system_server`): blocks silent disabling of sideloaded/risk accessibility services,
 * accessibility/MediaProjection fraud telemetry, notification payment keyword scanning, and VoIP call sync.
 */
internal object SystemAntiFraudHook {

    fun hook(ctx: HookContext) {
        SystemServerReflect.hookVoidMethods(
            ctx = ctx,
            className = "com.android.server.oplus.OplusRiskAccessibilityController",
            label = "OplusRiskAccessibilityController.init",
            methodNames = setOf("init"),
            paramCount = 0,
        )
        SystemServerReflect.hookVoidMethods(
            ctx = ctx,
            className = "com.android.server.oplus.OplusRiskAccessibilityController",
            label = "OplusRiskAccessibilityController.disable",
            methodNames = setOf("disableRiskAccessibilityForUser"),
            paramCount = 3,
        )

        SystemServerReflect.hookVoidMethods(
            ctx = ctx,
            className = "com.android.server.am.FraudBehaviorDetectManager",
            label = "FraudBehaviorDetectManager.register",
            methodNames = setOf("register"),
            paramCount = 1,
        )
        SystemServerReflect.hookVoidMethods(
            ctx = ctx,
            className = "com.android.server.am.FraudBehaviorDetectManager",
            label = "FraudBehaviorDetectManager.accessibilityQueue",
            methodNames = setOf("readySendAccessibilityChangedEvent"),
            paramCount = 2,
        )
        SystemServerReflect.hookVoidMethods(
            ctx = ctx,
            className = "com.android.server.am.FraudBehaviorDetectManager",
            label = "FraudBehaviorDetectManager.sendEvent",
            methodNames = setOf("sendVirtualScreenChangedEvent", "sendAccessibilityChangedEvent"),
            paramCount = 3,
        )

        SystemServerReflect.hookVoidMethods(
            ctx = ctx,
            className = "com.android.server.safedetect.payment.OplusBigPaymentNotificationManager",
            label = "OplusBigPaymentNotificationManager.handle",
            methodNames = setOf("handleBigPaymentNotification"),
            paramCount = 1,
        )

        SystemServerReflect.hookVoidMethods(
            ctx = ctx,
            className = "com.android.server.safedetect.voip.OplusNotificationVoipSyncHelper",
            label = "OplusNotificationVoipSyncHelper.sync",
            methodNames = setOf("syncIfVoipNotification"),
            paramCount = 2,
        )
    }
}
