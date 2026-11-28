package io.github.oplusprivacyguard.model

/**
 * Functional categories for filtering protected system packages in the UI.
 */
enum class ScopeCategory(val label: String) {
    TELEMETRY("核心遥测"),
    AI_CLIPBOARD("AI 与剪贴板"),
    ADS_MARKET("广告与标识"),
    SYSTEM_TOOL("系统工具"),
}

/**
 * Descriptor for a target ColorOS / realme UI system package and its DexKit matchers.
 */
data class ScopeSpec(
    val packageName: String,
    val title: String,
    val category: ScopeCategory,
    val summary: String,
    val optional: Boolean = false,
    val defaultEnabled: Boolean = true,
    val dexKitRules: List<String>,
)

/**
 * Static registry of all 11 supported target packages and their dynamic DexKit hook rules.
 */
object ScopeCatalog {
    val ALL: List<ScopeSpec> = listOf(
        ScopeSpec(
            packageName = "com.oplus.statistics.rom",
            title = "DCS 数据收集中心",
            category = ScopeCategory.TELEMETRY,
            summary = "阻断 UploadThread 调度上传、用户体验开关绕过标记及 AppList/DAU/Install 上报",
            dexKitRules = listOf(
                "UploadThread 匹配特征串 \"UploadThread\" + \"upload dau any way\"，拦截 run / 强制 DAU 上传与绕过判定",
                "DataCheck 匹配特征串 \"DataCheck\" + \"PKG_%s\" + \"LAUNCH_%s\"，强制所有 boolean 检查返回 false",
                "AppListUpload / DauUpload / InstallUpload 通过日志特征串动态定位无参上传入口并置空",
            ),
        ),
        ScopeSpec(
            packageName = "com.oplus.pantanal.ums",
            title = "泛在服务 / 小布建议中枢",
            category = ScopeCategory.TELEMETRY,
            summary = "拦截经纬度与周边 Wi-Fi 上报、DCS 201560302 位置打点、脱敏短信模型及已装应用分类上传",
            dexKitRules = listOf(
                "位置上报匹配 \"report_position\" / \"oppo_center_controller_url_user_api\"",
                "DCS 位置/Wi-Fi 上报匹配 \"PhoneStateInfoDcsUpload\" + \"personal_information_switch_status\"",
                "短信模型上传匹配 \"UploadModelService\" + \"sms-model/v1/upload\"",
                "应用分类上报匹配 String[] 参数与 \"observer/appInfo/getCategorys\"",
            ),
        ),
        ScopeSpec(
            packageName = "com.opos.ads",
            title = "系统广告引擎",
            category = ScopeCategory.ADS_MARKET,
            summary = "覆写默认开启的广告权限开关，并剥离 JSCommonEngine 向 WebView 暴露的设备标识",
            dexKitRules = listOf(
                "权限控制器匹配 \"UserPermissionSwitchController\" + \"isChecked\" 与 \"com_opos_ads_user_permission\"",
                "JSCommonEngine 匹配 \"JSCommonEngine\" + \"getCommonApiVer=201\"",
                "清空 getAndroidInfo / getImei / getDevId / getOuId / getDuId / getGuId / getLocalId / getOUIDStatus",
            ),
        ),
        ScopeSpec(
            packageName = "com.heytap.market",
            title = "软件商店",
            category = ScopeCategory.ADS_MARKET,
            summary = "阻断秒针广告监测、Nearx TrackApi 全签名埋点及应用使用推送埋点",
            dexKitRules = listOf(
                "MZMonitorImpl 匹配 \"MZMonitorImpl\" + \"mzsdkconfig.xml\" 并拦截全部 void 方法",
                "Nearx TrackApi 匹配 \"Track.TrackApi\" + \"\$duration\"，按 Map / JSONObject / (String, String) 签名拦截",
                "推送错误埋点匹配 \"10002\" + \"1572\" + \"error_code\"（抗 Unicode 混淆）",
            ),
        ),
        ScopeSpec(
            packageName = "com.heytap.openid",
            title = "设备标识 / OAID 服务",
            category = ScopeCategory.ADS_MARKET,
            summary = "阻断多用户已装应用 OAID 遍历上报与 IdentifyManager 联网查询 DUID",
            dexKitRules = listOf(
                "DcsHelper 匹配 \"20200520\" + \"UploadTrack oaidType\" + \"1630\"，保留 init 仅拦截上报方法",
                "KMS DcsHelper 匹配 \"2020001\" + \"net_call_info\" + \"exception_log\"",
                "IdentifyManager 匹配 \": 3012\" / \": 3013:\" 与 \"-4004\" / \"4012\" 阻断联网获取",
            ),
        ),
        ScopeSpec(
            packageName = "com.oplus.deepthinker",
            title = "智慧感知核心",
            category = ScopeCategory.TELEMETRY,
            summary = "阻断 28 类 EventPacket DCS 上传、POI 统计、API Track、Metis 实验统计与 OBus 画像上报（保留本地闪记）",
            dexKitRules = listOf(
                "EventPacket 上传匹配 \"uploadDataToDcs, lastUploadDate is \" 与 \"proto_upload\"",
                "POI 统计匹配 \"POIStatisticManager\" + \"index_stats_p_t\"",
                "API Track 与 Metis ABTest 分别匹配 \"index_stats_api_track\" 与 \"abtest_metis\"",
                "OBusManager / LabelManager 匹配 \"OBusManager\"、\"label_data\" 及 \"UserExpPlanSwitchUploadHelper\"",
            ),
        ),
        ScopeSpec(
            packageName = "com.oplus.dmp",
            title = "数据管理平台 / AI 搜索",
            category = ScopeCategory.AI_CLIPBOARD,
            summary = "拦截 OpenClaw 文件同步上传 (u.bot.heytapmobi.com) 与 HLog 远程日志打捞",
            dexKitRules = listOf(
                "ClawUploader 匹配 \"ClawUploader\" + \"u.bot.heytapmobi.com\"，拦截单文件上传与解析通知",
                "UploadManager 匹配 \"UpMgr\" + \"/usertrace/log/cdn/config/\" + \"upload_log_info\"",
            ),
        ),
        ScopeSpec(
            packageName = "com.android.packageinstaller",
            title = "系统应用安装器",
            category = ScopeCategory.SYSTEM_TOOL,
            summary = "中和安装器云端风险/推荐查询并屏蔽 OUID 读取（返回全零），保留本地安装流程",
            dexKitRules = listOf(
                "匹配继承 AsyncTask 且引用 app-issue / judgeAppExistsCpd / app-recommend/installed 的任务类，返回空串避免 NPE",
                "OUID 辅助函数匹配 \"000000000000000\" + \"OPlusPackageUtil\" 并固定返回全零",
            ),
        ),
        ScopeSpec(
            packageName = "com.oplus.metis",
            title = "Metis 场景感知引擎",
            category = ScopeCategory.AI_CLIPBOARD,
            summary = "阻断 Epona 后台剪贴板监听注册与双重 Base64 + AES128 加密剪贴板文本上报",
            dexKitRules = listOf(
                "文本意图埋点匹配 \"20141\" / \"153700\" / \"event_clipboard_text\" / \"user_copy_click\"",
                "ClipboardCollectionHelper 匹配类特征串并拦截 5 参数上报入口",
                "ClipBoardCollector 匹配 \"ClipBoardCollector\" + \"addPrimaryClipChangedListener\" 与 \"smart_connection_clipboard_sync\"",
            ),
        ),
        ScopeSpec(
            packageName = "com.coloros.colordirectservice",
            title = "小布识屏",
            category = ScopeCategory.AI_CLIPBOARD,
            summary = "拦截共享 TextIntent 剪贴板/点击埋点及 screen-report-cn 屏幕信息收集开关",
            dexKitRules = listOf(
                "TextIntent 埋点匹配 \"20141\" / \"153700\" / \"event_clipboard_text\" / \"user_copy_click\"",
                "ScreenReport 开关匹配 \"https://screen-report-cn.allawntech.com\" + 公钥特征串并返回 false",
            ),
        ),
        ScopeSpec(
            packageName = "com.oplus.olc",
            title = "Oplus Log Core（底层日志核心）",
            category = ScopeCategory.SYSTEM_TOOL,
            summary = "拦截远程 MCS 日志抓取指令与 DCS / OLC 重试上传检查（可选作用域）",
            optional = true,
            dexKitRules = listOf(
                "OlcPushMessageService 匹配 \"OlcPush.OlcPushMessageService\" + \"processDataMessage: \"",
                "RetryLogUploadTaskManager 匹配 \"RetryLogUploadTaskManager: context can not be null.\" 与 \"dcs_submit_form_error\"",
                "RetryUploadTaskManager 匹配 \"RetryLogUploadTaskManager: context is null.\"",
            ),
        ),
    )

    val PACKAGE_NAMES: Set<String> = ALL.map { it.packageName }.toSet()

    fun findByPackage(packageName: String): ScopeSpec? = ALL.find { it.packageName == packageName }
}
