package io.github.guimc233.oplusprivacyguard.hooks

import android.content.ContentResolver
import android.provider.Settings
import io.github.guimc233.oplusprivacyguard.HookContext

/**
 * Intercepts Android Settings queries for OEM telemetry/ad/upload keys across all hooked packages,
 * replacing manual `adb shell settings put ...` tweaks.
 */
object SettingsPrivacyHook {

    private val OVERRIDES: Map<String, String> = mapOf(
        "oplus_customize_cta_user_experience" to "0",
        "oplus_customize_system_stable_plan_switch" to "0",
        "com_opos_ads_user_permission" to "0",
        "upload_apk_enable" to "0",
        "is_mcs_upload" to "0",
        "number_recognition_experience_improvement_switch" to "0",
        "ai_memory_privacy_enable" to "0",
        "openid_ouid_switch" to "0",
        "openid_toggle" to "0",
        "stdid_toggle" to "0",
        "anti_fraud_seq_switch" to "0",
        "voip_call_assistant_switch" to "0",
        "operator_service_improve_plan" to "0",
        "personal_information_switch_status" to "false",
        "automatic_learning_switch" to "false",
    )

    fun hook(ctx: HookContext) {
        val tables = listOf(
            Settings.System::class.java,
            Settings.Global::class.java,
            Settings.Secure::class.java,
        )
        var hooked = 0
        for (table in tables) {
            val targetMethod = runCatching {
                table.getDeclaredMethod(
                    "getStringForUser",
                    ContentResolver::class.java,
                    String::class.java,
                    Int::class.javaPrimitiveType,
                )
            }.recoverCatching {
                table.getDeclaredMethod(
                    "getString",
                    ContentResolver::class.java,
                    String::class.java,
                )
            }.getOrNull() ?: continue

            val ok = ctx.hookMethodDirect("Settings.${table.simpleName}", targetMethod) { chain ->
                val key = chain.args.getOrNull(1) as? String
                val forced = if (key != null) OVERRIDES[key] else null
                if (forced != null) {
                    ctx.notifyBlocked(
                        "Settings.${table.simpleName}.$key",
                        "${table.simpleName}[$key] -> $forced",
                        chain.args,
                    )
                    forced
                } else {
                    chain.proceed()
                }
            }
            if (ok) hooked++
        }
        ctx.logInfo("Hooked $hooked Settings tables via libxposed")
    }
}
