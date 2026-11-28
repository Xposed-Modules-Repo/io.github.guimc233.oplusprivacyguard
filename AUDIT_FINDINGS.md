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

## 三、 代码级逆向取证汇总（14 个系统组件）

### 1. `com.oplus.statistics.rom`（DCS 数据收集中心，`v5.8.100.00`）
- **行为**：`Receiver` 与 `te.z` 监听应用安装/卸载与来源；`ae.j`/`ae.x` 记录 `ROM_APP_ENTER`/`ROM_APP_CHANGE`；`x1` 扫描 `/data/oplus/kevent` 与 `/data/persist_log/DCS/kevent`；`ge.t` 封装 `IMEI`/`IMEI2`/`MEID`/`PCBA`/`OneID`/`OSID`/`GUID`/`DUID`/`OUID` 等识别码。
- **开关绕过实锤**：在 `ne.o` (`UploadThread.java`) 及 `qe.f`/`qe.k`/`qe.q` 中，**即使用户体验开关 `k6.f1.q(context)` 为 `false`**，只要 `fe.t.B(context).z()` 为真，类型 `0/1/3/5/6/2010(AppList)/2011(DAU)` 仍允许上传（`DauUpload.c()` 标注 `"upload dau any way"`）。
- **域名**：`mdp-usertrace-cn.heytapmobi.com`、`datasec-kmsex-cn.heytapmobi.com/v1/`、`cubefs-norths3-cn.heytapmobi.com`。
- **对应 Hook**：`StatisticsRomHook.java`

### 2. `com.oplus.pantanal.ums`（泛在服务 / 小布建议中枢，`v16.57.0`）
- **位置与 Wi-Fi 双路上报 (`PhoneStateInfoUploader`)**：
  - `c()`：将 `lon`、`lat`、逆地理 `addressInfo`、已连与周边 `wifiList`（SSID/BSSID）与 `openID` 经 Tink 加密发往 **`https://nearby.dc.oppomobile.com/api/v2/report_position`**。
  - `d()`：检查 `personal_information_switch_status` 与 `automatic_learning_switch`（**默认均为 `"true"`**），每 20 分钟向 DCS **`201560302`** 上报经纬度、省市、Wi-Fi 列表与居家/公司状态。
- **脱敏短信上传 (`com.oplus.advice.component.analyzer.upload.b`)**：当混合短信语义分析出现分歧或失败时，经 `SmsMasker`/`SemanticAnalysis.dataDesensitization` 对车牌、违章地及长数字掩码后，将 `smsText` 与加密 `DUID` 上传至 **`https://breeno.apps.coloros.com/sms-model/v1/upload`**。
- **已装应用分类 (`com.oplus.sdp.xi.b`)**：将 `appPackages` 发往 `https://ilighthouse.apps.coloros.com/observer/appInfo/getCategorys`。
- **对应 Hook**：`PantanalUmsHook.java`

### 3. `com.opos.ads`（系统广告引擎，`v3.8.0`）
- **行为**：`DevId`/`DevInfo`/`AdRequest`/`AdFullAppList` 汇总多维设备标识；`q7.b` (`JSCommonEngine`) 向 WebView 暴露 `@JavascriptInterface getAndroidInfo()`；`p5.d`/`y4.a` 中 `com_opos_ads_user_permission` 为 `null` 时默认返回 `1`。
- **域名**：`adx.ads.heytapmobi.com`、`stg-data.ads.heytapmobi.com`、`mdp-usertrace-cn.heytapmobi.com`。
- **对应 Hook**：`AdsHook.java`

### 4. `com.heytap.market`（软件商店，`v12.22.81` / `26.9.4_CN`）
- **行为**：100% 后台发出 `1.24 MB`；内嵌 `a.a.a.yec` (`personal_info_collect.db`)、`AppUsageRepository` (`app_usage.db`)、`AppUsageDataRepo`/`a.a.a.jn0` 使用推送埋点、以及 `com.opos.monitor.third.a.a.b` (`MZMonitorImpl` -> `https://adsfs-sdkconfig.heytapimage.com/common/track/mzsdkconfig.xml` 秒针广告监测)。
- **对应 Hook**：`MarketHook.java`

### 5. `com.heytap.openid`（OAID/OUID/DUID/GUID 服务，`v5.0.19`）
- **行为**：`IdentifyManager.queryDUIDFromNet` 向 `https://omes-sec.heytapmobi.com` 发送开发者包名/签名/UUID/版本请求；`DcsHelper` 经 `OplusTrack("30389")` 上报事件 `1630`（遍历 User 0 与 User 999 已装应用的 OAID 状态与权限）。
- **对应 Hook**：`OpenIdHook.java`

### 6. `com.oplus.deepthinker`（智慧感知 / 增强智能服务，`v16.0.160`）
- **行为**：`DtNotificationListenerService` 读取匹配的通知后通过 `ContentResolver` 本地写入 `com.oplus.gleanerservice`（闪记）；但云端存在 `DataUploadProcessorUtils.l`（28 类 `EventPacket` -> GZip -> 数字信封 -> DCS `proto_upload`）、`POIStatisticManager`（`index_stats_p_t`）、`MetisDataToDcsKt`（`abtest_metis`）、`LabelManager` -> `OBusManager` (`TrackApi` `20185`) 以及弱受控的 `UploadUtils.b` (`api_track`) / `y8.a` (`user_switch`)。
- **对应 Hook**：`DeepThinkerHook.java`

### 7. `com.oplus.dmp`（数据管理平台 / AI 搜索 / 个人档案，`v16.16.50`~`16.16.70`）
- **行为**：声明 `MANAGE_EXTERNAL_STORAGE`、`READ_CALENDAR`、`QUERY_ALL_PACKAGES` 等，`<queries>` 涵盖微信、QQ、企业微信、飞书、钉钉等用于本地建库；同时包含 `com.oplus.oss.claw.update.d` (`ClawUploader`) 在满足 AI 授权 + RUS 下发 + 登录 `ssoid` 时将文件 multipart 上传至 **`https://u.bot.heytapmobi.com`**，以及 `com.heytap.log.uploader.UploadManager` (`usetrace.db`) 远程日志打捞。
- **对应 Hook**：`DmpHook.java`

### 8. `com.android.packageinstaller`（系统应用安装器）
- **行为**：`a1.a`/`a1.b`/`a1.c` 在安装流程请求 `api.open.oppomobile.com/security/{app-issue,judgeAppExistsCpd,app-recommend/installed}`，其中 `a1.c` 使用 `e1.k.u` 获取 `HeytapIDSDK.getOUID` 并经 AES/GCM 加密为 `id` 请求头发送。
- **对应 Hook**：`PackageInstallerHook.java`

### 9. `com.oplus.metis`（Metis 场景感知引擎，`v16.24.379`）—— **AI 剪贴板加密上传主力**
- **行为**：
  - `ClipBoardCollector.a()` 通过 Epona IPC 向 `com.oplus.appplatform` 注册 `ClipboardManager#addPrimaryClipChangedListener`；
  - `TextIntentWorkerService.handleClipboard` 与 `ClipboardCollectionHelper.handleDetectClipboardTextReport` 触发意图识别后，由 **`UserDataCollectionUtilManager.onClipboardTextReport`** 将 `clipboardText` 进行**双重 Base64 + AES128 加密**写入 `clipboard_text` 并通过 `OplusTrack("20141")`（`CLIPBOARD_APP_ID="153700"` / `event_clipboard_text`）上报至 DCS。
- **对应 Hook**：`MetisClipboardHook.java`

### 10. `com.coloros.colordirectservice`（小布识屏）
- **行为**：共享 `com.oplus.textintent.common.utils.UserDataCollectionUtilManager` 文本意图/剪贴板与点击埋点链路，并包含 `com.oplus.infocollection.collection.screenreport.f` 控制的 `https://screen-report-cn.allawntech.com` 屏幕信息收集接口。
- **对应 Hook**：`ColorDirectHook.java`

### 11. `com.oplus.olc`（Oplus Log Core，系统底层日志核心，`v16.0.68`）
- **运行状态**：与系统共享 `uid=1000` 并带 `PERSISTENT` 标记，配 `root` 权限原生 HAL `vendor.oplus.hardware.olc2-V3-service`，运行 `OlcService`/`LogCoreService`（被 `com.heytap.accessory`、`com.oplus.linker` 绑定）、`CrashMonitorService`、`OlcPushMessageService`。`/data/persist_log/olc` 占 `26 MB`，`persist.sys.alwayson.switch=false`。
- **行为**：崩溃盒子与 Modem/蓝牙/TP/指纹异常日志收集；接入 `com.heytap.mcs` 远程接收日志/开关任务；内置 `RetryLogUploadTaskManager` / `UploadTaskManager` 按 `olc_environment_config.json` 打包上传。因属 `PERSISTENT` 核心底座，**不建议直接冻结**，可通过开关或模块拦截。
- **对应 Hook**：`OlcHook.java`（可选作用域）

### 12~14. 运营商自注册 / 本地风控 / 号码识别（未纳入 Hook 或保持默认收敛）
- **`com.oppo.ctautoregist` & `com.coloros.regservice`**：分别为电信静默短信注册（`10659401` / `typdm.tydevice.com`）与中国移动 `cn.richinfo.dmyk` DM 服务，当前均 `tx=0` 休眠，可直接 `pm disable-user` 冻结。
- **`com.coloros.securityguard`**：无 `INTERNET` 权限，仅通过 DCS (`com.oplus.statistics.rom`) 转报 `accessibility_startup_events` 等，上游在 `StatisticsRomHook` 已统一截断。
- **`com.ted.number`**：设备开关已关闭，随机 `deviceUUID` 替代 IMEI 且 `callEventUpload` 为空桩，保留即可。

---

## 四、 已 Root 机型治理建议与模块对应关系

1. **ADB / Settings 无损关闭系统开关**：
   ```bash
   adb shell settings put system oplus_customize_cta_user_experience 0
   adb shell settings put global oplus_customize_system_stable_plan_switch 0
   adb shell settings put system com_opos_ads_user_permission 0
   adb shell settings put global upload_apk_enable 0
   adb shell settings put system is_mcs_upload 0
   adb shell settings put system number_recognition_experience_improvement_switch 0
   ```
2. **优先逻辑冻结（几乎无副作用）**：`com.opos.ads`、`com.oppo.ctautoregist`、`com.coloros.regservice`、`com.heytap.pictorial`、`com.oplus.games`（命令：`adb shell pm disable-user --user 0 <包名>`）。
3. **DNS / 防火墙拦截高纯度遥测域名**：`adx.ads.heytapmobi.com`、`stg-data*.ads.heytapmobi.com`、`mdp-usertrace-cn.heytapmobi.com`、`adsfs-sdkconfig.heytapimage.com`、`nearby.dc.oppomobile.com`、`screen-report-cn.allawntech.com`。
4. **LSPosed 精准函数拦截**：直接启用本仓库模块 [MainHook.java](app/src/main/java/io/github/oplusprivacyguard/MainHook.java)，在不破坏桌面卡片、装包器、`uid=1000` 核心依赖的前提下精准掐断各上报方法；配合 `adb logcat | grep OplusPrivacyGuard` 验证拦截日志。
