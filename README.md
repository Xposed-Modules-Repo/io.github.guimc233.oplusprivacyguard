# OplusPrivacyGuard

ColorOS / realme UI 系统隐私、广告与应用列表上报拦截 Xposed 模块 (`io.github.guimc233.oplusprivacyguard`)。

Github 仓库仅为 push mirror 仓库, 从 Github 对主分支进行的任何修改都会被覆盖

## 环境要求

- ColorOS / realme UI（Android 12+）
- LSPosed（libxposed API 101+）
- Shizuku（可选，用于一键重启作用域）

## 使用说明

1. 在 LSPosed 管理器中启用本模块，打开模块首页一键补全推荐作用域。
2. 各系统组件的具体逆向分析与拦截范围见 [AUDIT_FINDINGS.md](AUDIT_FINDINGS.md)。
3. 命中日志默认关闭；在「设置 → 调试日志」开启后可用 `adb logcat | grep OplusPrivacyGuard` 查看。

## 贡献与提交 PR

欢迎贡献代码！本项目通过 `git bundle` 打包并通过邮件提交 PR，详见 [CONTRIBUTING.md](CONTRIBUTING.md)。

## 贡献者

见 [CONTRIBUTORS.md](CONTRIBUTORS.md)。

## 开源协议

本项目基于 [GNU General Public License v3.0 (GPL-3.0)](LICENSE) 开源（`Copyright (C) 2026 Guimc`）。
