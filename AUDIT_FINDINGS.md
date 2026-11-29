# 国产手机系统预装应用隐私与遥测深度审计发现汇总

> **审计声明与边界说明**
> - 本报告基于对已连接 Root 设备 **`realme RMX8899`**（Android `16`，内部版本 `RMX8899_16.0.9.410(CN01)`）的**只读运行时取证**与 **APK 静态反编译（DEX/JADX）分析**生成，未对手机执行任何卸载、冻结或配置修改。
> - 报告已对设备标识（`android_id`、蓝牙 MAC、账号哈希/Token、Wi-Fi SSID 等）做彻底脱敏或省略，仅保留技术事实、代码类名、域名与聚合统计数据。
> - 本报告坚持客观区分：**明确遥测/广告/标识上报**、**端侧 AI 感知与云端协同**、**运营商休眠自注册/风控通道**，以及**用户正常功能/跨端同步流量**。

---

## 一、 核心结论与全局盘点

### 1.1 系统包盘点总览（共 402 个系统级包）

通过 `pm list packages -s -f` 与 `dumpsys package` 解析，设备当前共有 **402 个系统级安装包**（其中 **3 个已处于停用状态**：`com.android.virtualization.terminal`、`com.oplus.customize.coreapp`、`com.oplus.ota`），按来源分类如下：

| 分类 | 包数量 | 说明 |
|---|---:|---|
| OEM / ColorOS / realme 自研及系统应用 | **182** | 含系统服务、遥测引擎、AI 智慧引擎、系统应用、云服务等 |
| AOSP / APEX 原生系统组件 | 98 | Android 原生框架及模块 |
| Overlay / RRO 资源覆盖包 | 71 | 主题/机型资源覆盖层，无活跃业务收集 |
| Qualcomm / Vendor 硬件厂商组件 | 26 | 芯片与硬件驱动配套服务 |
| 合作预装第三方组件（Preinstalled-3rdParty） | **13** | 微软跨屏、搜狗输入法 OEM、泰迪熊号码、悦盟语音、FIDO/WAPI 等 |
| Google / GMS 组件 | 12 | 基础 GMS 框架 |
| **合计** | **402** | 其中重点审计对象（**OEM + 预装第三方**）共 **195** 个 |

### 1.2 195 个 OEM 与合作预装组件运行画像

对全部 **195 个**重点关注包（182 OEM + 13 预装第三方）进行权限、AppOps、网络流量与进程状态交叉统计：

| 审计维度 | 数量 | 占比 / 补充说明 |
|---|---:|---|
| 授予 `INTERNET` 联网权限 | **98** | 占 195 个重点包的 50.3% |
| 存在敏感 `AppOps` 访问记录 | **99** | 涵盖定位、剪贴板、应用使用记录、悬浮窗、通话记录、短信、通讯录、无障碍等 |
| `netstats` 记录存在外发流量 (`txBytes > 0`) | **87** | 含共享 `uid=1000`/`1001` 的系统组件；**独立 UID 产生外发流量的包共 44 个**（OEM 43 个 + 预装第三方 1 个） |
| 当前后台/前台常驻运行中 (`ps`) | **58** | 包含多个常驻感知、上下文推理、推送与遥测守护进程 |

### 1.3 一句话总结

现实情况呈现清晰的分层结构：
1. **明确高风险遥测与广告链路**：中央遥测引擎 `com.oplus.statistics.rom` 在**用户体验开关关闭时仍允许绕过上传特定安装/启动/应用列表/DAU 事件**；系统广告 `com.opos.ads` **未显式设置开关时代码默认开启**；软件商店 `com.heytap.market` **100% 后台上传 1.24 MB** 并内嵌秒针第三方广告监测及个人数据采集库。
2. **默认开启的 AI 感知与位置/短信/剪贴板收集管线**：`com.oplus.pantanal.ums` 含位置与周边 Wi-Fi 上报及脱敏短信模型上传；`com.oplus.deepthinker` 含 28 类 ProtoBuf 行为包与画像上报；`com.oplus.dmp` 含全盘/跨应用索引及 OpenClaw 文件同步管线；`com.oplus.metis` 与 `com.coloros.colordirectservice` 含**后台剪贴板监听与双重 Base64+AES128 加密上传剪贴板文本**逻辑。
3. **正常功能同步与休眠组件**：相册 `com.coloros.gallery3d`（231.55 MB）主要对应云相册同步、`com.microsoft.appmanager`（35.63 MB）对应用户主动启用的“连接至 Windows”；本地反诈 `com.coloros.securityguard` 无联网权限（通过 DCS 转报）；`com.ted.number` 体验改进开关关闭且使用随机 `deviceUUID`；电信/移动自注册当前未触发（`tx=0`）。

---

## 二、 运行时取证分析（基于真实系统状态）

### 2.1 网络外发流量实测（`dumpsys netstats`）

> 注：共享 `uid=1000`（`system`）的多个系统服务合并计为 **`tx=7,760,118 bytes`（`bg_tx=38,888`）、`rx=8,364,066 bytes`**，包含 `com.heytap.mcs`、`com.oplus.obrain`、`com.oplus.olc`、`com.oplus.onetrace`、`com.oplus.appplatform`、`com.oplus.battery`、`com.oplus.logkit`、`com.oplus.sau`、`com.oplus.nas` 等。

| 包名 | UID | 运行状态 | 发送字节 `tx` (其中后台 `bg_tx`) | 接收字节 `rx` | 性质研判 |
|---|---:|---|---:|---:|---|
| `com.coloros.gallery3d` | 10153 | 休眠 | 231,551,751 (bg: 191,302,641) | 2,442,529 | 功能同步（云相册同步特征明显） |
| `com.microsoft.appmanager` | 10131 | **常驻** | 35,625,256 (bg: 0) | 47,238,738 | 功能同步（“连接至 Windows”主动跨端协同） |
| `com.heytap.accessory` | 10108 | **常驻** | 3,923,234 (bg: 0) | 3,160,192 | 配件与设备互联框架 |
| `com.oplus.statistics.rom` | 10113 | **常驻** | **2,842,799** (bg: 18,383) | 3,341,451 | **核心遥测**（DCS 统一埋点与数据上行中心） |
| `com.oplus.framework.network.drs` | 10438 | **常驻** | 2,146,073 (bg: 143,567) | 1,236,777 | 网络诊断/动态路由统计服务 |
| `com.oplus.location` | 10276 | **常驻** | 1,618,824 (bg: 0) | 2,515,260 | 系统定位服务 |
| `com.android.mms` | 10134 | **常驻** | 1,440,484 (bg: 1,226,821) | 2,631,818 | 系统短信 |
| `com.heytap.market` | 10126 | 休眠 | **1,243,482 (bg: 1,243,482)** | 1,472,213 | **100% 纯后台上传**（商店更新、使用推送、广告监测） |
| `com.coloros.assistantscreen` | 10181 | **常驻** | 911,300 (bg: 3,447) | 1,546,627 | 负一屏（卡片拉取、意图推荐与埋点） |
| `com.oplus.pantanal.ums` | 10154 | **常驻** | **856,429** (bg: 0) | 15,853,872 | **AI 中枢+位置/应用/脱敏短信上报**（1341 次会话） |
| `com.oplus.metis` | 10130 | **常驻** | 818,743 (bg: 0) | 2,934,720 | 泛在上下文感知引擎（含剪贴板监听器与加密上报代码） |
| `com.heytap.pictorial` | 10217 | **常驻** | 753,602 (bg: 325,832) | 3,995,612 | **锁屏杂志/乐划锁屏**（含广告加载/上报） |
| `com.nearme.instant.platform` | 10189 | **常驻** | 718,305 (bg: 229,180) | 1,871,051 | 快应用引擎（访问精确定位/使用记录/电话状态） |
| `com.heytap.quicksearchbox` | 10120 | **常驻** | 673,843 (bg: 217,302) | 1,672,081 | 全局搜索（热搜推荐、联系人/剪贴板/无障碍读取） |
| `com.heytap.htms` | 10201 | **常驻** | 568,517 (bg: 52) | 1,189,830 | HeyTap 移动核心基础服务 |
| `com.oplus.gleanerservice` | 10440 | 休眠 | 545,247 (bg: 154,347) | 11,960,969 | 闪记服务（接收 `deepthinker` 转发的匹配通知） |
| `com.coloros.weather.service` | 10211 | **常驻** | 433,835 (bg: 350,266) | 530,906 | 天气服务（后台定位刷新占比较高） |
| `com.coloros.phonemanager` | 10147 | 休眠 | 350,735 (bg: 242,322) | 666,373 | 手机管家 |
| `com.oplus.deepthinker` | 10235 | **常驻** | **235,142** (bg: 0) | 677,988 | **智慧感知核心**（端侧模型 + DCS/OBus 画像上报） |
| `com.heytap.cloud` | 10184 | 休眠 | 227,840 (bg: 227,840) | 463,021 | 欢太云服务（100% 后台，读联系人/剪贴板/使用状态） |
| `com.oplus.games` | 10145 | **常驻** | 142,055 (bg: 142,055) | 345,036 | 游戏中心（100% 后台通讯） |
| `com.oplus.aimemory` | 10170 | 休眠 | 118,567 (bg: 86,397) | 278,194 | 小布记忆（账单/记忆同步，内嵌 AWS S3/CloudKit） |
| `com.coloros.findmyphone` | 10117 | 休眠 | 107,024 (bg: 98,644) | 259,194 | 查找手机 |
| `com.coloros.sceneservice` | 10150 | **常驻** | 86,098 (bg: 0) | 136,761 | 场景服务（持续定位监听+短信/日历读取） |
| `com.oplus.blacklistapp` | 10111 | 休眠 | 84,852 (bg: 20,063) | 184,283 | 骚扰拦截 |
| `com.oplus.romupdate` | 10210 | 休眠 | 78,693 (bg: 78,693) | 29,415 | 远程动态配置更新（RUS，100% 后台） |
| `com.heytap.speechassist` | 10122 | **常驻** | 51,800 (bg: 31,657) | 124,880 | 小布助手 |
| `com.opos.ads` | 10167 | **常驻** | **42,183 (bg: 42,183)** | 105,238 | **系统广告引擎（100% 后台）** |
| `com.heytap.openid` | 10135 | **常驻** | **33,302** (bg: 4,707) | 98,407 | **设备标识/OAID 服务** |
| `com.oplus.dmp` | 10156 | **常驻** | 30,213 (bg: 8,370) | 49,236 | **数据管理平台 / AI 搜索 / 个人档案** |

> 补充：`com.coloros.regservice`（`uid=10209`，`/product/app/RegService`，`v16.0.20`）在 `netstats` 中产生了 `1194` 次 `openSession` 记录，当前实际上传/下载字节为 `0`。

### 2.2 敏感 `AppOps` 与常驻特殊权限

1. **后台定位与 Wi-Fi/蓝牙扫描**：`com.oplus.deepthinker`、`com.oplus.pantanal.ums`、`com.oplus.metis`、`com.coloros.sceneservice`、`com.nearme.instant.platform` 均存在高频定位/Wi-Fi 扫描记录。
2. **剪贴板读取 (`READ_CLIPBOARD`)**：实测允许记录包括 `com.oplus.appplatform`（`[pers-s]` 常驻，作为 `metis` 等 IPC 剪贴板代理）、`com.heytap.quicksearchbox`、`com.sohu.inputmethod.sogouoem`、`com.heytap.speechassist`、`com.heytap.cloud`、`com.oplus.aimemory`、`com.oplus.aiwriter`、`com.android.contacts`、`com.coloros.gallery3d`、`com.heytap.accessory`。
3. **系统级通知监听 (`enabled_notification_listeners`)**：`com.oplus.deepthinker/.../DtNotificationListenerService`（系统内置）、`com.microsoft.appmanager`、`com.mi.health`。
4. **本地画像数据库与存储体量**：
   - `com.heytap.browser`（474 MB）、`com.oplus.pantanal.ums`（366 MB）、`com.oplus.dmp`（312 MB：`gallery/file/settings/calendar/aimemory#bills/flight/hotel/train-mini-search.db`、`persona_data_mask.db`、`memory_impress.db`、`usetrace.db`）、`com.oplus.deepthinker`（157 MB：`thumbnail_normal.db`、`datum.db`、`geekSdk.db`、`user_profile.db`）、`com.heytap.market`（105 MB：`app_usage.db`、`personal_info_collect.db`、`bd_embed_tea_agent.db`、`ttopensdk.db`）、`com.oplus.metis`（82 MB）、`com.oplus.aimemory`（14 MB）、`com.coloros.securityguard`（13 MB）、`com.ted.number`（4.6 MB）、`com.opos.ads`（1.6 MB）、`com.heytap.openid`（1.2 MB）、`com.oplus.olc`（820 KB + `/data/persist_log/olc` 26 MB）。

### 2.3 当前设备隐私开关实测状态

| Settings 表项 / Key | 当前设备值 | 含义与风险评估 |
|---|---|---|
| `oplus_customize_cta_user_experience` | **`1`** | 用户体验计划：**已开启** |
| `oplus_customize_system_stable_plan_switch` | **`1`** | 系统稳定性改进计划：**已开启** |
| `com_opos_ads_user_permission` | **`null`** | **默认陷阱**：`com.opos.ads` 代码默认返回 **`1`（开启）** |
| `upload_apk_enable` | **`1`** | 允许向云端上传未知安装包进行安全分析 |
| `is_mcs_upload` | **`1`** | MCS 系统推送通道数据上报开启 |
| `ai_memory_privacy_enable` | **`1`** | AI 记忆（小布记忆）相关数据采集启用 |
| `ad_defender_switch` | **`1`** | 广告防护开关已开启 |
| `number_recognition_experience_improvement_switch` | **`0`** | 号码识别体验改进：**已关闭** |
| `hlog_kit_start_interval_ms` | `7200000` | HLog 日志工具轮询间隔（2 小时） |
| `openid_ouid_switch` | `null` | OUID 个性化标识未显式禁用 |

---

## 三、 代码级逆向取证汇总（23 个作用域 + 2 个无害收敛组件）

### 1. `com.oplus.statistics.rom`（DCS 数据收集中心，`v5.8.100.00`）
- **行为**：`Receiver` 与 `te.z` 监听应用安装/卸载与来源；`ae.j`/`ae.x` 记录 `ROM_APP_ENTER`/`ROM_APP_CHANGE`；`x1` 扫描 `/data/oplus/kevent` 与 `/data/persist_log/DCS/kevent`；`ge.t` 封装 `IMEI`/`IMEI2`/`MEID`/`PCBA`/`OneID`/`OSID`/`GUID`/`DUID`/`OUID` 等识别码。
- **开关绕过实锤 & 全量应用清单上传**：在 `ne.o` (`UploadThread.java`) 及 `qe.f`/`qe.k`/`qe.q` 中，**即使用户体验开关 `k6.f1.q(context)` 为 `false`**，只要 `fe.t.B(context).z()` 为真，类型 `0/1/3/5/6/2010(AppList)/2011(DAU)` 仍允许上传（`DauUpload.c()` 标注 `"upload dau any way"`）；此外包含 `PreInstallAppListUpload`、`AppListRecorder` 与向 DCC 本地/云端入库同步的 `BaseDataToDcc` 链路。
- **域名**：`mdp-usertrace-cn.heytapmobi.com`、`datasec-kmsex-cn.heytapmobi.com/v1/`、`cubefs-norths3-cn.heytapmobi.com`。
- **对应 Hook**：`StatisticsRomHook.kt`

### 2. `com.oplus.pantanal.ums`（泛在服务 / 小布建议中枢，`v16.57.0`）
- **位置与 Wi-Fi 双路上报 (`PhoneStateInfoUploader`)**：
  - `c()`：将 `lon`、`lat`、逆地理 `addressInfo`、已连与周边 `wifiList`（SSID/BSSID）与 `openID` 经 Tink 加密发往 **`https://nearby.dc.oppomobile.com/api/v2/report_position`**。
  - `d()`：检查 `personal_information_switch_status` 与 `automatic_learning_switch`（**默认均为 `"true"`**），每 20 分钟向 DCS **`201560302`** 上报经纬度、省市、Wi-Fi 列表与居家/公司状态。
- **脱敏短信上传 (`com.oplus.advice.component.analyzer.upload.b`)**：当混合短信语义分析出现分歧或失败时，经 `SmsMasker`/`SemanticAnalysis.dataDesensitization` 对车牌、违章地及长数字掩码后，将 `smsText` 与加密 `DUID` 上传至 **`https://breeno.apps.coloros.com/sms-model/v1/upload`**。
- **已装应用分类 (`com.oplus.sdp.xi.b`)**：将 `appPackages` 发往 `https://ilighthouse.apps.coloros.com/observer/appInfo/getCategorys`。
- **对应 Hook**：`PantanalUmsHook.kt`

### 3. `com.opos.ads`（系统广告引擎，`v3.8.0`）
- **行为**：`DevId`/`DevInfo`/`AdRequest`/`AdFullAppList` 汇总多维设备标识；`AdStrategyModel`（`appListVersion`）拉取并触发全量已装应用清单广告策略同步；`q7.b` (`JSCommonEngine`) 向 WebView 暴露 `@JavascriptInterface getAndroidInfo()`；`p5.d`/`y4.a` 中 `com_opos_ads_user_permission` 为 `null` 时默认返回 `1`。
- **域名**：`adx.ads.heytapmobi.com`、`stg-data.ads.heytapmobi.com`、`mdp-usertrace-cn.heytapmobi.com`。
- **对应 Hook**：`AdsHook.kt`

### 4. `com.heytap.market`（软件商店，`v12.22.81` / `26.9.4_CN`）
- **行为**：100% 后台发出 `1.24 MB`；内嵌 `TrackApi`（Nearx 埋点）、`AppUsagePushTrack`、**已装/双开应用列表同步与云端安全扫描**（`app_list_sync`、`installed_app_sync`、`cloudScan`、`actionScan`、`syncClonedAppList`），以及 `MZMonitorImpl`（`https://adsfs-sdkconfig.heytapimage.com/common/track/mzsdkconfig.xml` 秒针广告监测）。
- **对应 Hook**：`MarketHook.kt`

### 5. `com.heytap.openid`（OAID/OUID/DUID/GUID 服务，`v5.0.19`）
- **行为**：`IdentifyManager.queryDUIDFromNet` 向 `https://omes-sec.heytapmobi.com` 发送开发者包名/签名/UUID/版本请求；`DcsHelper` 经 `OplusTrack("30389")` 上报事件 `1630`（遍历 User 0 与 User 999 已装应用的 OAID 状态与权限）；另含 KMS 事件 `2020001` (`net_call_info`/`exception_log`) 上报。
- **对应 Hook**：`OpenIdHook.kt`

### 6. `com.oplus.deepthinker`（智慧感知 / 增强智能服务，`v16.0.160`）
- **行为**：`DtNotificationListenerService` 读取匹配的通知后通过 `ContentResolver` 本地写入 `com.oplus.gleanerservice`（闪记）；但云端存在 `DataUploadProcessorUtils.l`（28 类 `EventPacket` -> GZip -> 数字信封 -> DCS `proto_upload`）、`POIStatisticManager`（`index_stats_p_t`）、`MetisDataToDcsKt`（`abtest_metis`）、`LabelManager` -> `OBusManager` (`TrackApi` `20185`) 以及弱受控的 `UploadUtils.b` (`api_track`) / `UserExpPlanSwitchUploadHelper` (`user_switch`)。
- **对应 Hook**：`DeepThinkerHook.kt`

### 7. `com.oplus.dmp`（数据管理平台 / AI 搜索 / 个人档案，`v16.16.50`~`16.16.70`）
- **行为**：声明 `MANAGE_EXTERNAL_STORAGE`、`READ_CALENDAR`、`QUERY_ALL_PACKAGES` 等，`<queries>` 涵盖微信、QQ、企业微信、飞书、钉钉等用于本地建库；同时包含 `com.oplus.oss.claw.update.d` (`ClawUploader`) 在满足 AI 授权 + RUS 下发 + 登录 `ssoid` 时将文件 multipart 上传至 **`https://u.bot.heytapmobi.com`**，以及 `com.heytap.log.uploader.UploadManager` (`usetrace.db`) 远程日志打捞。
- **对应 Hook**：`DmpHook.kt`

### 8. `com.android.packageinstaller`（系统应用安装器）
- **行为**：在安装流程向 `api.open.oppomobile.com/security/{app-issue,judgeAppExistsCpd,app-recommend/installed}` 请求云端风险检测与同款推荐，读取 `upload_apk_enable` 并通过 `HeytapIDSDK.getOUID` 经 AES/GCM 加密为 `id` 请求头发送。
- **对应 Hook**：`PackageInstallerHook.kt`

### 9. `com.oplus.metis`（Metis 场景感知引擎，`v16.24.379`）—— **AI 剪贴板加密上传主力**
- **行为**：
  - `ClipBoardCollector` 通过 Epona IPC 向 `com.oplus.appplatform` 注册 `ClipboardManager#addPrimaryClipChangedListener` 与 `smart_connection_clipboard_sync`；
  - `TextIntentWorkerService` 与 `ClipboardCollectionHelper` 触发意图识别后，由 **`UserDataCollectionUtilManager.onClipboardTextReport`** 将 `clipboardText` 进行**双重 Base64 + AES128 加密**写入 `clipboard_text` 并通过 `OplusTrack("20141")`（`CLIPBOARD_APP_ID="153700"` / `event_clipboard_text`）上报至 DCS。
- **对应 Hook**：`MetisClipboardHook.kt`

### 10. `com.coloros.colordirectservice`（小布识屏）
- **行为**：共享 `com.oplus.textintent.common.utils.UserDataCollectionUtilManager` 文本意图/剪贴板与点击埋点链路，并包含 `https://screen-report-cn.allawntech.com` 屏幕信息收集开关。
- **对应 Hook**：`ColorDirectHook.kt`

### 11. `com.oplus.olc`（Oplus Log Core，系统底层日志核心，`v16.0.68`）
- **运行状态**：与系统共享 `uid=1000` 并带 `PERSISTENT` 标记，配 `root` 权限原生 HAL `vendor.oplus.hardware.olc2-V3-service`，运行 `OlcService`/`LogCoreService`（被 `com.heytap.accessory`、`com.oplus.linker` 绑定）、`CrashMonitorService`、`OlcPushMessageService`。`/data/persist_log/olc` 占 `26 MB`，`persist.sys.alwayson.switch=false`。
- **行为**：崩溃盒子与 Modem/蓝牙/TP/指纹异常日志收集；接入 `com.heytap.mcs` 远程接收日志/开关任务；内置 `RetryLogUploadTaskManager` / `RetryUploadTaskManager` 按 `olc_environment_config.json` 打包上传。因属 `PERSISTENT` 核心底座，**不建议直接冻结**，通过模块可选作用域拦截远程抓取与重试上报。
- **对应 Hook**：`OlcHook.kt`（可选作用域）

### 12. `com.coloros.phonemanager`（手机管家）
- **行为**：存在后台 `350 KB`（`bg: 242 KB`）通讯，包含多路全量已装应用列表云端扫描与同期同步链路：`CloudScan`（`cloud scan request app numbers:`）、`RiskScanPackageThread`（`riskScanPackages request app numbers:`）、`GrayProductCloudScanner`（`gray_product_last_sync_time`）、`AdDefenderGlobalSyncer`（`ad_defender_last_sync_time`）、`ThirdSpecialAppScanTrigger`（`20092`），以及内置 `MZMonitorImpl` 秒针广告监测。
- **工程注意**：`fraud-data/submit` 相关字符串在 R8 混淆后落入跨闭包共享的 `R8$$SyntheticClass` 合成 `Function0` 分发类，直接 Hook 其 `Object invoke()` 会破坏 `PhoneManagerApp.attachBaseContext` 中的协程初始化；模块仅精准拦截非合成 `void` 云端扫描与秒针监测入口，并已在 `HookContext` 层强制屏蔽一切合成共享类。
- **对应 Hook**：`PhoneManagerHook.kt`

### 13. `com.oplus.sau`（系统应用更新服务，`uid=1000`）
- **行为**：包含 `SetupZipService` / `SauRequestBuilder` 向 `appListQuery` 接口提交已装应用清单请求（`RequestBuilderqueryAppList JSONException` / `queryAppList json string =`）。因共享 `system` UID 且为持久化系统服务，通过 Hook `SetupZipService` 查询前置开关返回 `false` 安全短路（避免直接置空 `okhttp3.Request` 对象）。
- **对应 Hook**：`SauHook.kt`（可选作用域）

### 14. `com.heytap.mcs`（系统推送通道 MCS，`uid=1000`）
- **行为**：通过 `SceneTagUploader` 向 `https://api.push.oppomobile.com/server/v1/device/sceneTag/upload` 上传设备场景标签；通过 `notificationWhiteAppListToJson` 拼装通知白名单已装应用清单；并读取 `is_mcs_upload` 控制数据上报（`tx` 计入共享 `uid=1000` 流量）。
- **对应 Hook**：`McsHook.kt`

### 15. `com.oplus.appdetail`（应用安装安全详情）
- **行为**：内置 `MZMonitorImpl` 秒针广告监测 SDK 与 `stg-data.ads.heytapmobi.com`（`monitor/stat/err`、`proxy/strategy`）广告策略及错误统计接口。
- **对应 Hook**：`AppDetailHook.kt`

### 16. `com.oppo.ctautoregist`（电信终端自注册）
- **行为**：存在静默向电信自注册短号 `10659401` 发送 Ims/卫星注册短信以及向 `https://typdm.tydevice.com?jsonstr=` 发送终端信息 HTTP 请求的逻辑。为避免手动冻结破坏潜在系统关联，改为直接 Hook 置空发送方法与 URL/请求构建。
- **对应 Hook**：`CtAutoRegistHook.kt`

### 17. `com.coloros.regservice`（移动自注册 / DM 服务）
- **行为**：内嵌 `cn.richinfo.dmyk.DMController`，包含自注册、已装及预装应用采集、心跳采集、Wi-Fi/蓝牙/流量与终端信息上报管线（设备中曾产生 `1194` 次 `openSession`）。通过模块统一拦截全部 `void` 采集/上报方法替代手动冻结。
- **对应 Hook**：`RegServiceHook.kt`

### 18. `com.heytap.pictorial`（乐划锁屏 / 锁屏杂志）
- **行为**：后台发包 `325 KB`（总 `753 KB`），包含 `MZMonitorImpl` 秒针广告监测、`CortNewUploader`（`cort-report-cn.heytapmobi.com`）统计上传及 `magzineStatistic/actionLog` 杂志动作日志埋点。通过精准拦截监测与统计方法替代整包停用。
- **对应 Hook**：`PictorialHook.kt`

### 19. `com.oplus.games`（游戏中心）
- **行为**：100% 纯后台通讯（`142 KB`），包含 `BaseSubDataStrategy`（`installedPkgList =` / `CTA not allowed`）遍历已装非系统应用清单、`UrlProvider` `/soporcollect` 数据上报通道以及 `MZMonitorImpl` 秒针广告监测。
- **对应 Hook**：`GamesHook.kt`

### 20. `com.coloros.assistantscreen`（负一屏 / 智慧桌面）
- **行为**：保留本地负一屏卡片与桌面服务，精准截断内置 `MZMonitorImpl` 秒针广告监测与 `https://adx.ads.heytapmobi.com/v1/mixapi/ad_list` 信息流广告请求接口。
- **对应 Hook**：`AssistantScreenHook.kt`

### 21. `com.heytap.quicksearchbox`（全局搜索）
- **行为**：保留本地应用与系统搜索功能，拦截内置 `MZMonitorImpl` 秒针广告监测与 `HeytapAdStatUrls` 广告统计接口，并覆盖隐私相关的 `Settings` 开关键值读取。
- **对应 Hook**：`QuickSearchBoxHook.kt`

### 22. `com.mobiletools.systemhelper`（联通终端自注册 / DM 服务，`v3.0.1-20250822`）
- **运行状态**：`/product/priv-app/SystemHelper-oppo-20250822`（`uid=10479`），`dumpsys netstats` 实测已产生 `tx=290 bytes` / `rx=1,455 bytes` 外发流量；授予 `READ_PRIVILEGED_PHONE_STATE`、`PACKAGE_USAGE_STATS`、`QUERY_ALL_PACKAGES`、`ACCESS_WIFI_STATE`、`SCHEDULE_EXACT_ALARM` 等特权权限。
- **行为**：
  - 通过 `RegisterThread` / `HistoryPostThread` / `HttpHelper`（`application/encrypted-json`）向 **`http://dm.wo.com.cn:18080/register`** 上报终端注册、已装应用使用记录与信号质量数据；读取系统设置 `operator_service_improve_plan` 控制上报开关。
  - 内嵌百度定位 SDK（`liblocSDK8b.so`），在 `GetSignalInfoReceiver` 中启动定位并连接 `https://api.map.baidu.com/sdkcs/verify`、`https://ofloc.map.baidu.com/offline_loc`、`https://itsdata.map.baidu.com/long-conn-gps/sdk.php`。
- **对应 Hook**：`SystemHelperHook.kt`（同时在 `SettingsPrivacyHook.kt` 强制覆写 `operator_service_improve_plan=0`）

### 23. `android`（系统框架 / `system_server` 与 bootclasspath，可选常驻作用域）
- **来源与作用边界**：通过静态逆向设备 `/system/framework`（`oplus-framework.jar`、`oplus-services.jar`、`subsystem-framework.jar`）识别出运行于 `system_server` 及 bootclasspath 的四类底层隐私与遥测链路。因属于核心系统服务进程，本项默认设为**可选作用域**（在 LSPosed 勾选并**重启设备**后生效；Shizuku 强停列表与底层实现均显式排除 `android`）。
- **对应 Hook**（位于 `hooks/systemserver/`，按职责拆分为独立小类，全程采用纯反射精确匹配，不在 `system_server` 加载 DexKit 也不挂载 `SettingsPrivacyHook`）：
  - **A. 框架三路遥测总线 (`SystemTelemetryHook.kt`)**：
    - `com.oplus.util.OplusStatisticsImpl`（`oplus-framework.jar`，覆盖 `oplus-services.jar` 129 处及 `oplus-framework.jar` 12 处调用方）：拦截 `onCommon`、`onCommonSync` 与 `flush`，截断发往 DRS（`content://com.oplus.framework.network.drs.track/track_event`）、DCS（`content://com.oplus.statistics.provider/track_event`）与 Atom（`content://com.oplus.atom.db_sys/atom_delegate`）的三路框架埋点；源码显示该实现未检查 `oplus_customize_cta_user_experience`。
    - `com.android.server.pm.CommonDcsUploader` 及 HAL Stub `CommonDcsAidlHalService`：拦截 `sendToCommonDcsUpload`、`sendDcsCustomizeImpl`、`handleGetUptimeAlarm`（每日 22:55 `Android_get_system_uptime` 上传）、`handleAddEventMsg` 及 `notifyMsgToCommonDcs`（返回 `0`），同时阻断 `accssing_hidden_api` Hidden API 调用上报。
  - **B. Root 留痕与 `/proc` 进程扫描 (`SystemSecurityScanHook.kt`)**：
    - `com.android.server.am.UserControllerExtImpl#recordRootState`：阻止开机期校验 `ro.boot.veritymode` 并写入 `"android_root_yes"` / `"android_root_no"` 关键数据记录。
    - `com.android.server.oplus.SecurityEcosystem`：拦截供 `securityguard` 调用的 `checkPackagesMaps`（`/proc/<pid>/maps` 扫描，返回各包均为 `"null"` 的 JSON 结果）与 `getPartRunningElfPaths`（`/proc/<pid>/exe` 扫描，返回空列表）。
  - **C. 静默禁用无障碍与反诈监测 (`SystemAntiFraudHook.kt`)**：
    - `com.android.server.oplus.OplusRiskAccessibilityController`：拦截 `init` 与 `disableRiskAccessibilityForUser`，防止后台自动关闭侧载或风险应用的无障碍服务并上报 `20092` 事件。
    - `com.android.server.am.FraudBehaviorDetectManager`：拦截 `register`、`readySendAccessibilityChangedEvent`、`sendAccessibilityChangedEvent` 与 `sendVirtualScreenChangedEvent`，阻止监听无障碍列表与 MediaProjection 投屏并向 `SecurityEventProvider` 上报。
    - `com.android.server.safedetect.payment.OplusBigPaymentNotificationManager`（`handleBigPaymentNotification`）与 `com.android.server.safedetect.voip.OplusNotificationVoipSyncHelper`（`syncIfVoipNotification`）：阻止扫描通知支付关键词及向手机管家同步 VoIP 通话状态。
  - **D. 系统内置设备标识服务 (`SystemStdIdHook.kt`)**：
    - `com.android.server.notification.StdIDManager#getStdid`：直接返回标准空字符串 `""`，截断 `system_server` 对 `GUID` / `APID` / `OUID` / `AUID` / `DUID` 的系统级分发。

### 24~25. 无害收敛与上游覆写组件（未独立挂载 Hook）
- **`com.coloros.securityguard`**：无 `INTERNET` 权限，仅通过 DCS (`com.oplus.statistics.rom`) 转报 `accessibility_startup_events` 等，上游已在 `StatisticsRomHook.kt` 统一截断。
- **`com.ted.number`**：设备开关已关闭，随机 `deviceUUID` 替代 IMEI 且 `callEventUpload` 为空桩，保留即可。

---

## 四、 模块化治理方案与技术架构

1. **Settings 隐私开关运行时虚拟化 (`SettingsPrivacyHook.kt`)**：
   - 在全部 22 个系统应用作用域内直接拦截 `Settings$System / Global / Secure` 的读取调用，强制返回隐私闭合值（`oplus_customize_cta_user_experience=0`、`oplus_customize_system_stable_plan_switch=0`、`com_opos_ads_user_permission=0`、`upload_apk_enable=0`、`is_mcs_upload=0`、`ai_memory_privacy_enable=0`、`openid_ouid_switch=0`、`openid_toggle=0`、`stdid_toggle=0`、`anti_fraud_seq_switch=0`、`voip_call_assistant_switch=0`、`operator_service_improve_plan=0` 等），无需通过 ADB 写入真实系统数据库，且故意不对 `android`（`system_server`）挂载以避免干扰系统 SettingsProvider 自身持久化读写。
2. **DexKit 2.3.1 动态检索、7 维指纹缓存与安全护栏 (`MainHook.kt` + `HookDispatcher.kt` + `HookContext.kt` + `DexKitCache.kt`)**：
   - 全部系统应用 Hook 通过 `DexKitFingerprint` 将方法描述符缓存至目标应用自有 `cache` 目录（优先 `deviceProtectedDataDir/cache`，回退 `dataDir/cache`），绑定 **7 维失效指纹**：缓存 Schema 版本、模块 `versionCode:versionName`、ROM `FINGERPRINT|INCREMENTAL`、模块 APK 以及目标 Base/Split APK 的路径/大小/修改时间/`classes*.dex` 条目 CRC 与体积。
   - **缓存命中零原生库开销**：命中缓存时直接纯 JVM 反射解析并挂钩，完全跳过 `libdexkit.so` 加载与 DEX 扫描；任一标签缺失或反射失败立即清除旧缓存并回退至 DexKit 重扫刷新，跨阶段共享已挂钩签名集合杜绝重复 Hook。
   - `android`（`system_server`）可选作用域拆分为 `hooks/systemserver/` 多职责小类，全程使用纯反射与 `ExceptionMode.PROTECTIVE`，零 DexKit 开销；`HitCounterClient` 在 `sys.boot_completed=1` 前仅本地累计计数、启动完成后再批量落盘。
   - `HookContext` 自动拒绝 `R8$$SyntheticClass` / `ExternalSynthetic` 合成共享分发类、Kotlin `suspend` (`Continuation`) 方法及返回值类型为原始 `Object` 的常量覆写，保障系统应用与 `system_server` 稳定运行。
3. **libxposed API 102 现代交互 + Shizuku 协同 (`MainScreen.kt` / `HitCountProvider.kt` / `ShizukuHelper.kt`)**：
   - 支持 `META-INF/xposed/*` 声明式配置、一键申请缺失作用域 (`requestScope`)、LSPosed 模块更新自动热重载 (`autoHotReload=true`) 与 `RemotePreferences` 实时开关下发。
   - 接入 `HitCountProvider` / `HitCounterClient` 非阻塞批量 IPC 计数器，在模块首页实时展示**今日拦截请求**（按本地日期自动跨天翻篇）与各作用域命中明细；接入 `Shizuku SDK` 一键强行停止并重载选定目标作用域。
   - 命中详细日志默认关闭（可在模块「设置」页按需开启），排查时可使用 `adb logcat | grep OplusPrivacyGuard` 观察实时拦截记录。
4. **可选 DNS / 防火墙叠加拦截名单**：
   - 如需在路由器或本地 VPN 防火墙层叠加域名阻断，可重点屏蔽高纯度遥测与广告域名：`adx.ads.heytapmobi.com`、`stg-data*.ads.heytapmobi.com`、`mdp-usertrace-cn.heytapmobi.com`、`adsfs-sdkconfig.heytapimage.com`、`nearby.dc.oppomobile.com`、`screen-report-cn.allawntech.com`、`cort-report-cn.heytapmobi.com`、`typdm.tydevice.com`。

