# OplusPrivacyGuard

面向 ColorOS / realme UI（Android 16）系统的现代化隐私与遥测拦截 Xposed 模块，采用 **Kotlin + libxposed API 102 + DexKit 2.3.1 + Shizuku SDK + Miuix 0.9.4** 构建，并启用 **R8 Trimmer + Renamer** 全量压缩混淆。

## 核心特性

1. **全覆盖系统组件与已装应用列表防护（21 个作用域）**：
   - 统一拦截 `Settings$System / Global / Secure` 中的隐私体验/广告/APK 上传开关键值（`oplus_customize_cta_user_experience`、`com_opos_ads_user_permission`、`upload_apk_enable`、`is_mcs_upload` 等），无需额外通过 ADB 修改系统设置。
   - **已装应用清单上传精准阻断**：覆盖 `com.oplus.statistics.rom`（`AppListUpload` / `PreInstallAppListUpload` / `AppListRecorder` / `BaseDataToDcc`）、`com.oplus.pantanal.ums`（`getCategorys`）、`com.opos.ads`（`AdStrategyModel` 全量应用清单策略）、`com.heytap.market`（`app_list_sync` / `cloudScan` / `syncClonedAppList`）、`com.heytap.openid`（多用户 `OAID` 遍历）、`com.coloros.phonemanager`（`CloudScan` / `RiskScanPackageThread` / `GrayProductCloudScanner` / `AdDefenderGlobalSyncer`）、`com.oplus.sau`（`queryAppList`）、`com.heytap.mcs`（`notificationWhiteAppList` / `sceneTag/upload`）、`com.oplus.games`（非系统应用扫描）、`com.heytap.quicksearchbox`（卸载清单上报）等。
   - 保留自注册与锁屏组件原有系统关联，仅通过 Xposed Hook 阻断 `com.oppo.ctautoregist`（`10659401` 静默短信 & `typdm.tydevice.com`）、`com.coloros.regservice`（`DMController`）、`com.heytap.pictorial`（秒针 & `CortNewUploader`）、`com.oplus.appdetail`、`com.coloros.assistantscreen` 等网络回传与三方监测。
2. **DexKit 2.3.1 动态字节码检索**：
   - 全部 21 个目标包在运行时根据唯一日志字符串、域名常量与方法签名动态解析目标类/方法，自动适配不同机型与系统 OTA 混淆版本。
3. **libxposed API 102 与实时拦截统计**：
   - 使用 `META-INF/xposed/*` 声明式配置、动态 `requestScope`、模块热重载（`autoHotReload=true`）与 `RemotePreferences` 实时开关同步。
   - 内置 `HitCountProvider` / `HitCounterClient` 非阻塞批量 IPC 计数器，在模块首页与各作用域卡片实时展示累计拦截次数。
4. **Miuix Compose UI + Shizuku 一键重启作用域**：
   - 支持 `onResume` 自动刷新与首页 `PullToRefresh` 下拉刷新、弹性分页动画与触感反馈；接入 `Shizuku` SDK 实现一键强行停止并重载目标作用域进程。

## 验证拦截日志

```bash
adb logcat | grep OplusPrivacyGuard
```
