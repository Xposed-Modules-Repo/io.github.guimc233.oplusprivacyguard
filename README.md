# OplusPrivacyGuard

面向 ColorOS / realme UI 16（逆向基线：`realme RMX8899` / `RMX8899_16.0.9.410(CN01)`）的模块化 LSPosed/Xposed 隐私保护模块，拦截系统预装组件中的遥测上报、用户体验开关绕过、系统广告标识暴露、后台位置/Wi-Fi/脱敏短信模型上传、应用安装云端上报，以及 AI 剪贴板监听与加密上报通道。

> 完整设备运行时取证、402 个系统包统计、14 个重点组件逆向结论与已 Root 机型分级治理指南，详见 [AUDIT_FINDINGS.md](./AUDIT_FINDINGS.md)。

## 重点发现：AI 剪贴板上传链路

在对设备内 AI 组件静态反编译时发现，**真正执行“读取并加密上传剪贴板内容”的是 `com.oplus.metis`（Metis 场景感知引擎）与 `com.coloros.colordirectservice`（小布识屏）共同集成的文本意图模块**：

1. **后台静默监听剪贴板（`com.oplus.metis`）**：
   - `com.oplus.metis.v2.factstore.datacollect.deviceprofile.ClipBoardCollector.a()` 通过 Epona IPC 向 `com.oplus.appplatform` 注册 `android.content.ClipboardManager#addPrimaryClipChangedListener`（这正是 `dumpsys appops` 中频繁看到 `com.oplus.appplatform` 在后台以 `[pers-s]` 状态读取 `READ_CLIPBOARD` 的来源之一）。
   - `TextIntentWorkerService.handleClipboard` 接收剪贴板变更文本。
2. **双重 Base64 + AES128 加密上传剪贴板文本**：
   - `com.oplus.textintent.common.utils.UserDataCollectionUtilManager.onClipboardTextReport` 对 `clipboardText` 进行双重 Base64（`toBase64Twice`）+ `AES128EncryptionHelper` 加密，写入 `clipboard_text` 字段，并调用 `onCommonWithClipboard` 通过 `OplusTrack`（`APP_ID = "20141"`、`CLIPBOARD_APP_ID = "153700"`、`eventId = "event_clipboard_text"`）送入 DCS 通道。
   - `com.coloros.colordirectservice` 同样包含该套 `UserDataCollectionUtilManager` 上报与 `screen-report-cn.allawntech.com` 开关控制。

## 拦截作用域（共 11 个系统包）

| 作用域包名 | Hook 类 | 拦截的核心函数与行为 |
|---|---|---|
| `com.oplus.statistics.rom` | `StatisticsRomHook` | `ne.o` (`run/c/d/e`)、`fe.t` (`z/U/W/Y`)、`qe.f.B`、`qe.k.E`、`qe.q.D` —— 阻断 DCS 上行及用户体验计划关闭后的 AppList/DAU 绕过上报 |
| `com.oplus.pantanal.ums` | `PantanalUmsHook` | `PhoneStateInfoUploader.c/d`（`report_position` & DCS `201560302` 经纬度+Wi-Fi SSID/BSSID）、`b.a`（`sms-model/v1/upload`）、`com.oplus.sdp.xi.b.c`（`getCategorys`） |
| `com.opos.ads` | `AdsHook` | `p5.d.e`、`y4.a.a`（覆盖默认开启）、`q7.b.getAndroidInfo/getImei/getOuId/getDuId/getGuId/...` |
| `com.heytap.market` | `MarketHook` | `MZMonitorImpl` (`a/b/c`) 秒针广告监测、`com.oplus.nearx.track.TrackApi` 按参数签名适配拦截、`a.a.a.jn0` 推送埋点 |
| `com.heytap.openid` | `OpenIdHook` | `DcsHelper` 全量 OAID 扫描统计、`IdentifyManager.canFetchFromNet/queryDUIDFromNet`、`osec.kms.utils.DcsHelper` |
| `com.oplus.deepthinker` | `DeepThinkerHook` | `DataUploadProcessorUtils.l/b`、`POIStatisticManager`、`UploadUtils.b`、`MetisDataToDcsKt.e`、`OBusManager`、`LabelManager.upload`、`y8.a.g/f`（保留本地闪记通知匹配） |
| `com.oplus.dmp` | `DmpHook` | `com.oplus.oss.claw.update.d` (`F/G/w` -> `u.bot.heytapmobi.com`)、`com.heytap.log.uploader.UploadManager` 远程日志打捞上传 |
| `com.android.packageinstaller` | `PackageInstallerHook` | `a1.a/b/c` (`doInBackground/c`) 云端风险/推荐接口、`e1.k.u`（屏蔽 OUID，返回 `"000000000000000"`），保留本地装包 |
| `com.oplus.metis` | `MetisClipboardHook` | `UserDataCollectionUtilManager.onClipboardTextReport/onCommonWithClipboard/...`、`ClipboardCollectionHelper.handleDetectClipboardTextReport`、`ClipBoardCollector.a/collect` |
| `com.coloros.colordirectservice` | `ColorDirectHook` | `UserDataCollectionUtilManager.onCommon/...`、`screenreport.f.a`（阻断 `screen-report-cn.allawntech.com`） |
| `com.oplus.olc` | `OlcHook` | `OlcPushMessageService.processMessage`、`RetryLogUploadTaskManager.c/m`、`RetryUploadTaskManager.b`（可选作用域） |

## CI 构建与固定签名（Forgejo Workflow）

工作流文件位于 `.forgejo/workflows/release.yml`（触发条件：`v*` tag 或手动 `workflow_dispatch`）：
- 如需后续升级覆盖安装不更换签名，可在私有仓库中放入 `ci/oplusprivacyguard-release.jks` 与 `ci/keystore.properties`（格式同 `storeFile=...`、`storePassword=...`、`keyAlias=...`、`keyPassword=...`）；
- 若未提供 `ci/` 签名文件，CI 会自动生成临时 RSA Keystore 对 `app-release.apk` 完成签名并产出 `.apk` 与 `.sha256` artifact。

## 激活与日志验证

1. 从 Forgejo Actions 下载或本地用 Android Studio / Gradle 构建安装包后安装：`adb install -r oplusprivacyguard-*-release.apk`
2. 打开 **LSPosed 管理器** → 启用 **OplusPrivacyGuard** → 确认已勾选上述作用域 → 重启手机（或逐个重启对应作用域应用）。
3. 实时查看拦截日志：
   ```bash
   adb logcat | grep OplusPrivacyGuard
   ```

> **OTA 升级提示**：少数混淆类/方法名（如 `ne.o`、`fe.t`、`a1.a`、`y8.a`、`a.a.a.jn0`）针对构建版本 `RMX8899_16.0.9.410(CN01)` 实测提取；系统 OTA 升级后若部分 Hook 日志打印 `Class not found` 或 `No methods matched`，按新版本 APK 重新对照混淆名更新即可。
