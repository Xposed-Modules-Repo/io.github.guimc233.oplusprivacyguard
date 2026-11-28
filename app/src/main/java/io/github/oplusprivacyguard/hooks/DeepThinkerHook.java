package io.github.oplusprivacyguard.hooks;

import io.github.oplusprivacyguard.HookUtils;

/**
 * Target: com.oplus.deepthinker (Smart Engine)
 * Blocks cloud uploads (EventPacket Datum, POI, API track, OBus labels, ABTest)
 * while leaving local DtNotificationListenerService -> Flash Notes flow intact.
 */
public final class DeepThinkerHook {

    private DeepThinkerHook() {
    }

    public static void hook(ClassLoader cl) {
        HookUtils.log("Hooking com.oplus.deepthinker");

        // 28 EventPacket protobuf -> GZip -> DigitalEnvelope -> DCS proto_upload
        HookUtils.replaceAllWithConstant(
                cl,
                "com.oplus.deepthinker.atom.dataupload.utils.DataUploadProcessorUtils",
                Boolean.FALSE,
                "l"
        );
        HookUtils.replaceAllWithNull(
                cl,
                "com.oplus.deepthinker.atom.dataupload.utils.DataUploadProcessorUtils",
                "b"
        );

        // POIStatisticManager (index_stats_p_t)
        HookUtils.replaceAllWithNull(
                cl,
                "com.oplus.deepthinker.atom.dataupload.poitrack.POIStatisticManager",
                "l", "k", "j"
        );
        HookUtils.replaceAllWithConstant(
                cl,
                "com.oplus.deepthinker.atom.dataupload.poitrack.POIStatisticManager",
                Boolean.FALSE,
                "h"
        );

        // UploadUtils (api_track)
        HookUtils.replaceAllWithNull(
                cl,
                "com.oplus.deepthinker.atom.dataupload.apitrack.UploadUtils",
                "b"
        );

        // MetisDataToDcsKt (abtest_metis)
        HookUtils.replaceAllWithNull(
                cl,
                "com.oplus.deepthinker.atom.dataupload.utils.MetisDataToDcsKt",
                "e"
        );

        // OBusManager & LabelManager (TrackApi APP_ID 20185 label_data)
        HookUtils.replaceAllWithNull(
                cl,
                "com.oplus.deepthinker.internal.inner.obus.OBusManager",
                "upload", "init", "oBusInit"
        );
        HookUtils.replaceAllWithNull(
                cl,
                "com.oplus.deepthinker.pcshare.core.businesslabel.LabelManager",
                "upload"
        );

        // UserExpPlanSwitchUploadHelper (user_switch)
        HookUtils.replaceAllWithNull(cl, "y8.a", "g", "f");
    }
}
