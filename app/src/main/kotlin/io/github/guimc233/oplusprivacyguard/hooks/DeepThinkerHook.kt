package io.github.guimc233.oplusprivacyguard.hooks

import io.github.guimc233.oplusprivacyguard.HookContext
import org.luckypray.dexkit.query.enums.StringMatchType
import org.luckypray.dexkit.query.matchers.ClassMatcher
import org.luckypray.dexkit.query.matchers.MethodMatcher

/**
 * Target: com.oplus.deepthinker (Smart Engine)
 * Blocks cloud uploads while leaving local DtNotificationListenerService -> Flash Notes flow intact.
 */
object DeepThinkerHook {

    fun hook(ctx: HookContext) {
        ctx.logInfo("Resolving hooks via DexKit")

        // 28 EventPacket protobuf -> GZip -> DigitalEnvelope -> DCS proto_upload
        ctx.hookMethodsWithConstant("DataUploadProcessorUtils.uploadDataToDcs", false) {
            matcher {
                returnType = "boolean"
                paramTypes("android.content.Context")
                usingStrings("uploadDataToDcs, lastUploadDate is ")
            }
        }
        ctx.hookMethodsReturnNull("DataUploadProcessorUtils.doUploadDcs") {
            matcher {
                returnType = "void"
                usingStrings("proto_upload", "datum_header")
            }
        }

        // POIStatisticManager (index_stats_p_t)
        ctx.hookMethodsWithConstant("POIStatisticManager.isNeedReport", false) {
            matcher {
                returnType = "boolean"
                paramCount = 0
                usingStrings("POIStatisticManager", "isNeedReport true, first time")
            }
        }
        ctx.hookMethodsReturnNull("POIStatisticManager.report") {
            matcher {
                returnType = "void"
                anyOf(
                    MethodMatcher.create().usingStrings("index_stats_p_t", "p_t"),
                    MethodMatcher.create().usingStrings("POIStatisticManager", "setLastPOIStatisticDate, "),
                    MethodMatcher.create().usingStrings("POIStatisticManager", "reportPOIStatisticIfNeed"),
                )
            }
        }

        // UploadUtils (api_track)
        ctx.hookMethodsReturnNull("UploadUtils.apiTrack") {
            matcher {
                returnType = "void"
                paramTypes("android.content.Context")
                usingStrings("UploadUtils", "index_stats_api_track", "api_track")
            }
        }

        // MetisDataToDcsKt (abtest_metis)
        ctx.hookMethodsReturnNull("MetisDataToDcs") {
            matcher {
                returnType = "void"
                paramTypes("android.content.Context")
                usingStrings("MetisDataToDcs", "abtest_metis", "quality_index")
            }
        }

        // OBusManager & LabelManager (TrackApi APP_ID 20185 label_data)
        val obusClasses = ctx.findClasses {
            matcher {
                usingStrings("OBusManager", "ifVE2VeKDQMHDBofYR8fMATKu17xDNHx")
                noneOf(ClassMatcher.create().className("$", StringMatchType.Contains))
            }
        }
        ctx.hookMethodsReturnNull("OBusManager") {
            searchInClass(obusClasses)
            matcher {
                returnType = "void"
                noneOf(
                    MethodMatcher.create().name("<init>"),
                    MethodMatcher.create().name("<clinit>"),
                )
            }
        }

        ctx.hookMethodsReturnNull("LabelManager.upload") {
            matcher {
                returnType = "void"
                usingStrings("LabelManager", "label_center", "label_data")
            }
        }

        // UserExpPlanSwitchUploadHelper (user_switch)
        ctx.hookMethodsReturnNull("UserExpPlanSwitchUploadHelper") {
            matcher {
                returnType = "void"
                paramCount = 0
                anyOf(
                    MethodMatcher.create().usingStrings("user_switch", "data_collect_property"),
                    MethodMatcher.create().usingStrings("UserExpPlanSwitchUploadHelper", "reportUserExpPlanSwitchIfNeed"),
                )
            }
        }
    }
}
