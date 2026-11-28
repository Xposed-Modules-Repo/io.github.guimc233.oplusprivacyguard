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
    val persistent: Boolean = false,
    val defaultEnabled: Boolean = true,
    val dexKitRules: List<String>,
)

/**
 * Static registry of all 21 supported target packages and their dynamic DexKit hook rules.
 */
object ScopeCatalog {
    val ALL: List<ScopeSpec> = listOf(
        ScopeSpec(
            packageName = "com.oplus.statistics.rom",
            title = "DCS 数据收集中心",
            category = ScopeCategory.TELEMETRY,
            summary = "阻断 UploadThread、PreInstallAppListUpload、AppListRecorder、BaseDataToDcc 与 DAU/Install 上报，并接管 Settings 开关",
            dexKitRules = listOf(
                "UploadThread / DataCheck 匹配 \"UploadThread\" / \"PKG_%s\"，强制返回 false 并置空 run",
                "AppListUpload / PreInstallAppListUpload / AppListRecorder 阻断全部已装与预装应用清单上报",
                "BaseDataToDcc / DauUpload / InstallUpload 阻断向 DCC 的本地与云端入库同步",
                "SettingsPrivacyHook 强制覆写体验计划与上传开关闭合",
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
            summary = "覆写默认开启的广告开关、阻断 AdStrategyModel 全量应用清单策略同步并剥离 WebView 设备标识",
            dexKitRules = listOf(
                "UserPermissionSwitchController / SettingsPrivacyHook 强制关闭 com_opos_ads_user_permission",
                "AdStrategyModel 匹配 \"appListVersion\" / \"resolve ad response fail\" 清空策略负载",
                "JSCommonEngine 匹配 \"getCommonApiVer=201\"，清空 getAndroidInfo/IMEI/OUID/DUID/GUID",
            ),
        ),
        ScopeSpec(
            packageName = "com.heytap.market",
            title = "软件商店",
            category = ScopeCategory.ADS_MARKET,
            summary = "阻断秒针广告监测、Nearx TrackApi、云端扫描与应用列表/双开列表/权限使用同步",
            dexKitRules = listOf(
                "MZMonitorImpl 匹配 \"MZMonitorImpl\" + \"mzsdkconfig.xml\" 并拦截全部 void 方法",
                "Nearx TrackApi 匹配 \"Track.TrackApi\" + \"\$duration\" 全签名拦截",
                "AppListSync / MarketCloudScan / SyncClonedAppList 拦截 \"app_list_sync\" 与 \"cloud scan request app numbers:\"",
                "AppUsageStatsManager 拦截权限使用统计聚合与推送埋点",
            ),
        ),
        ScopeSpec(
            packageName = "com.heytap.openid",
            title = "设备标识 / OAID 服务",
            category = ScopeCategory.ADS_MARKET,
            summary = "阻断多用户已装应用 OAID 遍历上报与 IdentifyManager 联网查询 DUID",
            dexKitRules = listOf(
                "DcsHelper 匹配 \"20200520\" + \"UploadTrack oaidType\" + \"1630\"，保留 init 仅拦截上报",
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
            summary = "中和安装器云端风险/推荐查询、覆写 upload_apk_enable=0 并屏蔽 OUID 读取（保留本地安装流程）",
            dexKitRules = listOf(
                "匹配继承 AsyncTask 且引用 app-issue / judgeAppExistsCpd / app-recommend/installed 的任务类返回空串",
                "OUID 辅助函数匹配 \"000000000000000\" + \"OPlusPackageUtil\" 并固定返回全零",
                "SettingsPrivacyHook 强制覆写 upload_apk_enable=0",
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
            packageName = "com.coloros.phonemanager",
            title = "手机管家",
            category = ScopeCategory.SYSTEM_TOOL,
            summary = "拦截 CloudScan / RiskScanPackageThread / GrayProductCloudScanner / AdDefenderGlobalSyncer 等全量已装应用云端上传与秒针监测",
            dexKitRules = listOf(
                "CloudScan & RiskScanPackageThread 匹配 \"cloud scan request app numbers:\" 与 \"riskScanPackages request app numbers:\"",
                "GrayProductCloudScanner & AdDefenderGlobalSyncer 拦截定时全量应用清单同步",
                "ThirdSpecialAppScanTrigger / fraud-data/submit / MZMonitorImpl 全量阻断",
            ),
        ),
        ScopeSpec(
            packageName = "com.oplus.sau",
            title = "系统应用更新服务",
            category = ScopeCategory.SYSTEM_TOOL,
            summary = "阻断 SAU 向云端提交已装应用清单请求 (appListQuery / RequestBuilderqueryAppList)",
            optional = true,
            persistent = true,
            dexKitRules = listOf(
                "SetupZipService 匹配 \"RequestBuilderqueryAppList JSONException: \" 并返回 false",
                "RequestBuilder 匹配 \"queryAppList json string = \" + \"appListQuery url=\" 置空构建器",
            ),
        ),
        ScopeSpec(
            packageName = "com.oplus.appdetail",
            title = "应用安装安全详情",
            category = ScopeCategory.ADS_MARKET,
            summary = "拦截秒针广告监测与 stg-data.ads.heytapmobi.com 策略/错误统计域名",
            dexKitRules = listOf(
                "MZMonitorImpl 匹配 \"mzsdkconfig.xml\" 拦截全部 void 方法",
                "HeytapAdStatUrls 置空 monitor/stat/err 与 proxy/strategy 接口地址",
            ),
        ),
        ScopeSpec(
            packageName = "com.heytap.mcs",
            title = "系统推送通道 (MCS)",
            category = ScopeCategory.TELEMETRY,
            summary = "拦截场景标签上传、通知白名单应用清单拼装并强制覆写 is_mcs_upload=0",
            dexKitRules = listOf(
                "McsContentProvider 拦截 \"is_mcs_upload\" + SettingsPrivacyHook 覆写 \"0\"",
                "sceneTagUpload 匹配 \"api.push.oppomobile.com/server/v1/device/sceneTag/upload\"",
                "notificationWhiteAppListToJson 返回空 JSON 数组 \"[]\"",
            ),
        ),
        ScopeSpec(
            packageName = "com.oppo.ctautoregist",
            title = "电信终端自注册",
            category = ScopeCategory.TELEMETRY,
            summary = "拦截静默向 10659401 发送注册短信与 typdm.tydevice.com HTTP 上报（替代手动冻结）",
            dexKitRules = listOf(
                "ImsSms/SatelliteSms 服务匹配短号 \"10659401\" 置空发送方法",
                "HTTP 工具匹配 \"https://typdm.tydevice.com?jsonstr=\" 返回空串",
            ),
        ),
        ScopeSpec(
            packageName = "com.coloros.regservice",
            title = "移动自注册 / DM 服务",
            category = ScopeCategory.TELEMETRY,
            summary = "拦截 Richinfo DMController 自注册、应用采集、Wi-Fi/蓝牙/流量及预装应用上报（替代手动冻结）",
            dexKitRules = listOf(
                "DMController 匹配 \"自注册\" + \"应用采集\" + \"心跳采集\"，拦截全部 void 采集/上报方法",
            ),
        ),
        ScopeSpec(
            packageName = "com.heytap.pictorial",
            title = "乐划锁屏 / 锁屏杂志",
            category = ScopeCategory.ADS_MARKET,
            summary = "拦截秒针广告监测、CortNewUploader 统计上传与杂志动作日志埋点（替代手动冻结）",
            dexKitRules = listOf(
                "MZMonitorImpl 匹配 \"mzsdkconfig.xml\" 拦截广告曝光/点击回传",
                "CortNewUploader 匹配 \"cort-report-cn.heytapmobi.com\" 阻断上传",
                "MagazineActionLog 匹配 \"magzineStatistic/actionLog\"",
            ),
        ),
        ScopeSpec(
            packageName = "com.oplus.games",
            title = "游戏中心",
            category = ScopeCategory.ADS_MARKET,
            summary = "拦截已装非系统应用扫描清单、soporcollect 数据上报通道与秒针广告监测",
            dexKitRules = listOf(
                "BaseSubDataStrategy 匹配 \"installedPkgList = \" + \"CTA not allowed\" 返回空列表",
                "MZMonitorImpl 匹配 \"mzsdkconfig.xml\"，UrlProvider 置空 \"/soporcollect\" 路径",
            ),
        ),
        ScopeSpec(
            packageName = "com.coloros.assistantscreen",
            title = "负一屏 / 智慧桌面",
            category = ScopeCategory.ADS_MARKET,
            summary = "拦截负一屏内置秒针广告监测与 mixapi 信息流广告请求接口",
            dexKitRules = listOf(
                "MZMonitorImpl 匹配 \"mzsdkconfig.xml\" 拦截广告追踪回调",
                "MixAdUrl 匹配 \"https://adx.ads.heytapmobi.com/v1/mixapi/ad_list\" 返回空串",
            ),
        ),
        ScopeSpec(
            packageName = "com.heytap.quicksearchbox",
            title = "全局搜索",
            category = ScopeCategory.ADS_MARKET,
            summary = "拦截卸载应用清单 JSON 构建、秒针监测与 HeyTap 广告统计接口",
            dexKitRules = listOf(
                "UninstalledAppReport 匹配 \"buildUninstalledAppJson: \" 拦截上报任务",
                "MZMonitorImpl & HeytapAdStatUrls 阻断广告统计地址",
            ),
        ),
        ScopeSpec(
            packageName = "com.oplus.olc",
            title = "Oplus Log Core（底层日志核心）",
            category = ScopeCategory.SYSTEM_TOOL,
            summary = "拦截远程 MCS 日志抓取指令与 DCS / OLC 重试上传检查（可选作用域）",
            optional = true,
            persistent = true,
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
