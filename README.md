# OplusPrivacyGuard

面向 ColorOS / realme UI 16（逆向基线：`realme RMX8899` / `RMX8899_16.0.9.410(CN01)`）的现代化 Kotlin LSPosed/Xposed 隐私保护模块，采用 **libxposed API 102**、**DexKit 2.3.1** 动态字节码定位与 **Miuix 0.9.4** Compose UI，拦截系统预装组件中的遥测上报、用户体验开关绕过、系统广告标识暴露、后台位置/Wi-Fi/脱敏短信模型上传、应用安装云端上报，以及 AI 剪贴板监听与加密上报通道。

> 完整设备运行时取证、402 个系统包统计、14 个重点组件逆向结论与已 Root 机型分级治理指南，详见 [AUDIT_FINDINGS.md](./AUDIT_FINDINGS.md)。

## 2.0 架构特性

- **纯 Kotlin 重构**：项目全部迁移至 Kotlin，基于 AGP `9.4.1` + Kotlin `2.4.20` + Java `21`。
- **libxposed API 102**：采用 `META-INF/xposed/*`（`java_init.list`、`module.prop`、`scope.list`）声明式入口，支持 `PROTECTIVE` 异常隔离、模块热重载（`autoHotReload=true`）及 `RemotePreferences` 实时配置下发。
- **DexKit 2.3.1 动态解析**：所有 11 个作用域 Hook 均改用 C++ DexKit 在运行时依据特征字符串、父类、返回类型与参数签名动态定位类/方法，告别硬编码混淆名，OTA 升级后无需逐一改写混淆映射。
- **Miuix UI 控制面板**：基于 `top.yukonga.miuix.kmp`（`0.9.4`）提供框架激活状态检测、一键补全作用域、热重载运行中目标进程、实时全局/分包拦截开关、DexKit 规则详情弹窗与 ADB 治理命令一键复制。

## 重点发现：AI 剪贴板上传链路

在对设备内 AI 组件静态反编译时发现，**真正执行“读取并加密上传剪贴板内容”的是 `com.oplus.metis`（Metis 场景感知引擎）与 `com.coloros.colordirectservice`（小布识屏）共同集成的文本意图模块**：

1. **后台静默监听剪贴板（`com.oplus.metis`）**：
   - `ClipBoardCollector` 通过 Epona IPC 向 `com.oplus.appplatform` 注册 `android.content.ClipboardManager#addPrimaryClipChangedListener`。
2. **双重 Base64 + AES128 加密上传剪贴板文本**：
   - `UserDataCollectionUtilManager.onClipboardTextReport` 对 `clipboardText` 进行双重 Base64 + `AES128EncryptionHelper` 加密，写入 `clipboard_text` 字段，并调用 `onCommonWithClipboard` 通过 `OplusTrack`（`APP_ID = "20141"`、`CLIPBOARD_APP_ID = "153700"`、`eventId = "event_clipboard_text"`）送入 DCS 通道。
   - `com.coloros.colordirectservice` 同样包含该套文本意图上报与 `screen-report-cn.allawntech.com` 开关控制。

## 拦截作用域（共 11 个系统包，全部由 DexKit 动态定位）

| 作用域包名 | Hook 类 | 动态定位并拦截的核心行为 |
|---|---|---|
| `com.oplus.statistics.rom` | `StatisticsRomHook` | `UploadThread`、`DataCheck` 开关绕过判定、`AppListUpload` / `DauUpload` / `InstallUpload` |
| `com.oplus.pantanal.ums` | `PantanalUmsHook` | `report_position`、DCS `201560302` 经纬度+Wi-Fi SSID/BSSID、`sms-model/v1/upload`、`getCategorys` |
| `com.opos.ads` | `AdsHook` | `UserPermissionSwitchController` / `com_opos_ads_user_permission` 覆写、清空 `JSCommonEngine` 设备标识 |
| `com.heytap.market` | `MarketHook` | `MZMonitorImpl` 秒针广告监测、`Nearx TrackApi` 全签名埋点、推送错误埋点 |
| `com.heytap.openid` | `OpenIdHook` | `DcsHelper` 多用户 OAID 遍历上报、`KmsDcsHelper`、`IdentifyManager` 联网查询 DUID |
| `com.oplus.deepthinker` | `DeepThinkerHook` | 28 类 `EventPacket` DCS 上传、`POIStatisticManager`、`UploadUtils`、`MetisDataToDcs`、`OBusManager`、`LabelManager`、`UserExpPlanSwitchUploadHelper`（保留本地闪记匹配） |
| `com.oplus.dmp` | `DmpHook` | `ClawUploader` (`u.bot.heytapmobi.com`) 与 `UploadManager` 远程日志打捞上传 |
| `com.android.packageinstaller` | `PackageInstallerHook` | 云端风险/存在性/推荐 `AsyncTask`（返回空串避免 NPE）、OUID 辅助函数返回全零，保留本地装包 |
| `com.oplus.metis` | `MetisClipboardHook` | `UserDataCollectionUtilManager`、`ClipboardCollectionHelper`、`ClipBoardCollector`（阻断剪贴板监听与加密上报） |
| `com.coloros.colordirectservice` | `ColorDirectHook` | `UserDataCollectionUtilManager` 与 `screen-report-cn.allawntech.com` 屏幕信息收集开关 |
| `com.oplus.olc` | `OlcHook` | `OlcPushMessageService`、`RetryLogUploadTaskManager`、`RetryUploadTaskManager`（可选作用域） |

## CI 构建与固定签名（Forgejo Workflow）

工作流文件位于 `.forgejo/workflows/release.yml`（触发条件：`main` 分支推送、`v*` tag 或手动 `workflow_dispatch`）：
- 自动安装 Adoptium JDK 21、Gradle 9.7.1 与 Android SDK `platforms;android-37.2` / `build-tools;37.0.0`；
- 校验 APK 内 `META-INF/xposed/java_init.list`、`META-INF/xposed/module.prop` 与 `lib/arm64-v8a/libdexkit.so`；
- 若未配置 `APKKEY_*` Secrets，则生成临时 RSA Keystore 对 `app-release.apk` 完成签名并产出 `.apk` 与 `.sha256` artifact。

## 激活与日志验证

1. 从 Forgejo Actions 下载安装包后安装：`adb install -r oplusprivacyguard-*-release.apk`
2. 打开 **LSPosed 管理器** → 启用 **OplusPrivacyGuard** → 确认已勾选作用域（或打开模块 Miuix UI 点击“补全作用域”）→ 重启对应系统进程或整机。
3. 实时查看拦截日志：
   ```bash
   adb logcat | grep OplusPrivacyGuard
   ```
