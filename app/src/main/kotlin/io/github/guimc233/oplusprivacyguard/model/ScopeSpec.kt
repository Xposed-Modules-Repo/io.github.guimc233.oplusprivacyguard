package io.github.guimc233.oplusprivacyguard.model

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
 * Static registry of all 23 supported target packages.
 */
object ScopeCatalog {
    const val ANDROID_PACKAGE = "android"

    val ALL: List<ScopeSpec> = listOf(
        ScopeSpec(
            packageName = "com.oplus.statistics.rom",
            title = "DCS 数据收集",
            category = ScopeCategory.TELEMETRY,
            summary = "系统埋点、日活与应用列表上报",
        ),
        ScopeSpec(
            packageName = "com.oplus.pantanal.ums",
            title = "泛在服务",
            category = ScopeCategory.TELEMETRY,
            summary = "位置、Wi-Fi、短信模型与应用分类上报",
        ),
        ScopeSpec(
            packageName = "com.opos.ads",
            title = "系统广告",
            category = ScopeCategory.ADS_MARKET,
            summary = "广告策略同步与 WebView 设备标识",
        ),
        ScopeSpec(
            packageName = "com.heytap.market",
            title = "软件商店",
            category = ScopeCategory.ADS_MARKET,
            summary = "后台埋点、秒针监测与应用列表同步",
        ),
        ScopeSpec(
            packageName = "com.heytap.openid",
            title = "设备标识服务",
            category = ScopeCategory.ADS_MARKET,
            summary = "多用户 OAID 遍历与 DUID 联网查询",
        ),
        ScopeSpec(
            packageName = "com.oplus.deepthinker",
            title = "智慧感知",
            category = ScopeCategory.TELEMETRY,
            summary = "行为事件包、POI 与用户画像上报",
        ),
        ScopeSpec(
            packageName = "com.oplus.dmp",
            title = "数据管理平台",
            category = ScopeCategory.AI_CLIPBOARD,
            summary = "AI 文件上传与远程日志打捞",
        ),
        ScopeSpec(
            packageName = "com.android.packageinstaller",
            title = "应用安装器",
            category = ScopeCategory.SYSTEM_TOOL,
            summary = "安装包云端检测、推荐查询与 OUID",
        ),
        ScopeSpec(
            packageName = "com.oplus.metis",
            title = "Metis 感知引擎",
            category = ScopeCategory.AI_CLIPBOARD,
            summary = "后台剪贴板监听与加密文本上报",
        ),
        ScopeSpec(
            packageName = "com.coloros.colordirectservice",
            title = "小布识屏",
            category = ScopeCategory.AI_CLIPBOARD,
            summary = "剪贴板意图埋点与屏幕信息收集",
        ),
        ScopeSpec(
            packageName = "com.coloros.phonemanager",
            title = "手机管家",
            category = ScopeCategory.SYSTEM_TOOL,
            summary = "全量应用云端扫描与秒针监测",
        ),
        ScopeSpec(
            packageName = "com.oplus.sau",
            title = "系统应用更新",
            category = ScopeCategory.SYSTEM_TOOL,
            summary = "向云端提交已装应用清单",
            optional = true,
            persistent = true,
        ),
        ScopeSpec(
            packageName = "com.oplus.appdetail",
            title = "应用安全详情",
            category = ScopeCategory.ADS_MARKET,
            summary = "秒针监测与广告策略统计",
        ),
        ScopeSpec(
            packageName = "com.heytap.mcs",
            title = "系统推送 (MCS)",
            category = ScopeCategory.TELEMETRY,
            summary = "场景标签与通知白名单应用上报",
        ),
        ScopeSpec(
            packageName = "com.oppo.ctautoregist",
            title = "电信自注册",
            category = ScopeCategory.TELEMETRY,
            summary = "静默注册短信与终端信息上报",
        ),
        ScopeSpec(
            packageName = "com.coloros.regservice",
            title = "移动自注册",
            category = ScopeCategory.TELEMETRY,
            summary = "DM 终端、应用与网络信息采集",
        ),
        ScopeSpec(
            packageName = "com.mobiletools.systemhelper",
            title = "联通自注册",
            category = ScopeCategory.TELEMETRY,
            summary = "DM 自注册、应用使用统计与百度定位上报",
        ),
        ScopeSpec(
            packageName = "com.heytap.pictorial",
            title = "乐划锁屏",
            category = ScopeCategory.ADS_MARKET,
            summary = "秒针监测与锁屏统计日志",
        ),
        ScopeSpec(
            packageName = "com.oplus.games",
            title = "游戏中心",
            category = ScopeCategory.ADS_MARKET,
            summary = "非系统应用扫描与后台数据上报",
        ),
        ScopeSpec(
            packageName = "com.coloros.assistantscreen",
            title = "负一屏",
            category = ScopeCategory.ADS_MARKET,
            summary = "秒针监测与信息流广告请求",
        ),
        ScopeSpec(
            packageName = "com.heytap.quicksearchbox",
            title = "全局搜索",
            category = ScopeCategory.ADS_MARKET,
            summary = "秒针监测与广告统计上报",
        ),
        ScopeSpec(
            packageName = "com.oplus.olc",
            title = "底层日志核心",
            category = ScopeCategory.SYSTEM_TOOL,
            summary = "远程日志抓取指令与重试上传",
            optional = true,
            persistent = true,
        ),
        ScopeSpec(
            packageName = ANDROID_PACKAGE,
            title = "系统框架",
            category = ScopeCategory.SYSTEM_TOOL,
            summary = "框架三路遥测、Root 留痕、进程扫描与系统标识（需重启生效）",
            optional = true,
            persistent = true,
        ),
    )

    val PACKAGE_NAMES: Set<String> = ALL.map { it.packageName }.toSet()

    fun findByPackage(packageName: String): ScopeSpec? = ALL.find { it.packageName == packageName }
}
