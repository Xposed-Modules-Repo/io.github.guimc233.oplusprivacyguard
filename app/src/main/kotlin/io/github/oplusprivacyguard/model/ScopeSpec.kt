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
 * Descriptor for a target ColorOS / realme UI system package.
 */
data class ScopeSpec(
    val packageName: String,
    val title: String,
    val category: ScopeCategory,
    val summary: String,
    val optional: Boolean = false,
    val persistent: Boolean = false,
    val defaultEnabled: Boolean = true,
)

/**
 * Static registry of all 21 supported target packages.
 */
object ScopeCatalog {
    val ALL: List<ScopeSpec> = listOf(
        ScopeSpec(
            packageName = "com.oplus.statistics.rom",
            title = "DCS 数据收集中心",
            category = ScopeCategory.TELEMETRY,
            summary = "阻断 UploadThread、PreInstallAppListUpload、AppListRecorder、BaseDataToDcc 与 DAU/Install 上报，并接管 Settings 开关",
        ),
        ScopeSpec(
            packageName = "com.oplus.pantanal.ums",
            title = "泛在服务 / 小布建议中枢",
            category = ScopeCategory.TELEMETRY,
            summary = "拦截经纬度与周边 Wi-Fi 上报、DCS 201560302 位置打点、脱敏短信模型及已装应用分类上传",
        ),
        ScopeSpec(
            packageName = "com.opos.ads",
            title = "系统广告引擎",
            category = ScopeCategory.ADS_MARKET,
            summary = "覆写默认开启的广告开关、阻断 AdStrategyModel 全量应用清单策略同步并剥离 WebView 设备标识",
        ),
        ScopeSpec(
            packageName = "com.heytap.market",
            title = "软件商店",
            category = ScopeCategory.ADS_MARKET,
            summary = "阻断秒针广告监测、Nearx TrackApi、云端扫描与应用列表/双开列表同步",
        ),
        ScopeSpec(
            packageName = "com.heytap.openid",
            title = "设备标识 / OAID 服务",
            category = ScopeCategory.ADS_MARKET,
            summary = "阻断多用户已装应用 OAID 遍历上报与 IdentifyManager 联网查询 DUID",
        ),
        ScopeSpec(
            packageName = "com.oplus.deepthinker",
            title = "智慧感知核心",
            category = ScopeCategory.TELEMETRY,
            summary = "阻断 28 类 EventPacket DCS 上传、POI 统计、API Track、Metis 实验统计与 OBus 画像上报（保留本地闪记）",
        ),
        ScopeSpec(
            packageName = "com.oplus.dmp",
            title = "数据管理平台 / AI 搜索",
            category = ScopeCategory.AI_CLIPBOARD,
            summary = "拦截 OpenClaw 文件同步上传 (u.bot.heytapmobi.com) 与 HLog 远程日志打捞",
        ),
        ScopeSpec(
            packageName = "com.android.packageinstaller",
            title = "系统应用安装器",
            category = ScopeCategory.SYSTEM_TOOL,
            summary = "中和安装器云端风险/推荐查询、覆写 upload_apk_enable=0 并屏蔽 OUID 读取（保留本地安装流程）",
        ),
        ScopeSpec(
            packageName = "com.oplus.metis",
            title = "Metis 场景感知引擎",
            category = ScopeCategory.AI_CLIPBOARD,
            summary = "阻断 Epona 后台剪贴板监听注册与双重 Base64 + AES128 加密剪贴板文本上报",
        ),
        ScopeSpec(
            packageName = "com.coloros.colordirectservice",
            title = "小布识屏",
            category = ScopeCategory.AI_CLIPBOARD,
            summary = "拦截共享 TextIntent 剪贴板/点击埋点及 screen-report-cn 屏幕信息收集开关",
        ),
        ScopeSpec(
            packageName = "com.coloros.phonemanager",
            title = "手机管家",
            category = ScopeCategory.SYSTEM_TOOL,
            summary = "拦截 CloudScan / RiskScanPackageThread / GrayProductCloudScanner / AdDefenderGlobalSyncer 等全量已装应用云端扫描与秒针监测",
        ),
        ScopeSpec(
            packageName = "com.oplus.sau",
            title = "系统应用更新服务",
            category = ScopeCategory.SYSTEM_TOOL,
            summary = "阻断 SAU 向云端提交已装应用清单请求 (appListQuery / RequestBuilderqueryAppList)",
            optional = true,
            persistent = true,
        ),
        ScopeSpec(
            packageName = "com.oplus.appdetail",
            title = "应用安装安全详情",
            category = ScopeCategory.ADS_MARKET,
            summary = "拦截秒针广告监测与 stg-data.ads.heytapmobi.com 策略/错误统计域名",
        ),
        ScopeSpec(
            packageName = "com.heytap.mcs",
            title = "系统推送通道 (MCS)",
            category = ScopeCategory.TELEMETRY,
            summary = "拦截场景标签上传、通知白名单应用清单拼装并强制覆写 is_mcs_upload=0",
        ),
        ScopeSpec(
            packageName = "com.oppo.ctautoregist",
            title = "电信终端自注册",
            category = ScopeCategory.TELEMETRY,
            summary = "拦截静默向 10659401 发送注册短信与 typdm.tydevice.com HTTP 上报（替代手动冻结）",
        ),
        ScopeSpec(
            packageName = "com.coloros.regservice",
            title = "移动自注册 / DM 服务",
            category = ScopeCategory.TELEMETRY,
            summary = "拦截 Richinfo DMController 自注册、应用采集、Wi-Fi/蓝牙/流量及预装应用上报（替代手动冻结）",
        ),
        ScopeSpec(
            packageName = "com.heytap.pictorial",
            title = "乐划锁屏 / 锁屏杂志",
            category = ScopeCategory.ADS_MARKET,
            summary = "拦截秒针广告监测、CortNewUploader 统计上传与杂志动作日志埋点（替代手动冻结）",
        ),
        ScopeSpec(
            packageName = "com.oplus.games",
            title = "游戏中心",
            category = ScopeCategory.ADS_MARKET,
            summary = "拦截已装非系统应用扫描清单、soporcollect 数据上报通道与秒针广告监测",
        ),
        ScopeSpec(
            packageName = "com.coloros.assistantscreen",
            title = "负一屏 / 智慧桌面",
            category = ScopeCategory.ADS_MARKET,
            summary = "拦截负一屏内置秒针广告监测与 mixapi 信息流广告请求接口",
        ),
        ScopeSpec(
            packageName = "com.heytap.quicksearchbox",
            title = "全局搜索",
            category = ScopeCategory.ADS_MARKET,
            summary = "拦截全局搜索内置秒针广告监测与 HeyTap 广告统计接口，并虚拟化隐私开关",
        ),
        ScopeSpec(
            packageName = "com.oplus.olc",
            title = "Oplus Log Core（底层日志核心）",
            category = ScopeCategory.SYSTEM_TOOL,
            summary = "拦截远程 MCS 日志抓取指令与 DCS / OLC 重试上传检查（可选作用域）",
            optional = true,
            persistent = true,
        ),
    )

    val PACKAGE_NAMES: Set<String> = ALL.map { it.packageName }.toSet()

    fun findByPackage(packageName: String): ScopeSpec? = ALL.find { it.packageName == packageName }
}
