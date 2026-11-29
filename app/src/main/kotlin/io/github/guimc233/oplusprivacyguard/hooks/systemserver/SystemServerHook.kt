package io.github.guimc233.oplusprivacyguard.hooks.systemserver

import io.github.guimc233.oplusprivacyguard.HookContext

/**
 * Target: `android` (`system_server` optional persistent scope).
 * Dispatches pure-reflection hooks across framework telemetry, security scans, anti-fraud, and StdID.
 */
object SystemServerHook {

    fun hook(ctx: HookContext) {
        ctx.logInfo("Resolving system_server hooks via reflection")
        SystemTelemetryHook.hook(ctx)
        SystemSecurityScanHook.hook(ctx)
        SystemAntiFraudHook.hook(ctx)
        SystemStdIdHook.hook(ctx)
    }
}
