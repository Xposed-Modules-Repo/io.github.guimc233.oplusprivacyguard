# 贡献与 PR 指南

感谢你对 **OplusPrivacyGuard** 的关注与支持！本项目采用 **`git bundle` + 邮件** 的方式接收外部贡献（Pull Request）。

## 提交流程

### 1. 基于最新代码开发

先确保本地 `main` 分支与上游同步，再切出新的开发分支：

```bash
git checkout main
git pull --ff-only origin main
git checkout -b feat/your-feature
```

完成修改并提交后，请尽量保持提交记录清晰、单一职责，并在本地确认项目可正常编译通过。

### 2. 使用 `git bundle` 打包改动

仅将当前分支相对于 `main` 的新增提交打包为 `.bundle` 文件（避免打包整个仓库历史）：

```bash
git bundle create pr-your-feature.bundle main..HEAD
```

打包完成后，建议校验一次完整性：

```bash
git bundle verify pr-your-feature.bundle
```

当输出包含 `is okay` 时，说明 bundle 文件完整有效。

> **注意**：`main..HEAD` 依赖本地 `main` 分支的提交作为基准，请确保打包前本地 `main` 未落后于上游，否则接收方可能因缺少父提交而无法直接导入。

### 3. 发送邮件提交 PR

将生成好的 `.bundle` 文件作为**邮件附件**发送至：

- **收件邮箱**：`xiluo#guimc.ltd`（发送时请将 `#` 替换为 `@`）
- **邮件主题**：建议以 `[PR]` 开头，简明概括改动内容，例如：
  `[PR] 新增 xxx 组件上报拦截`
- **邮件正文建议包含**：
  1. 改动目的与背景说明（如修复了什么问题、逆向分析结论等）
  2. 涉及修改的主要文件或模块
  3. 测试环境与验证情况（例如机型、ColorOS / realme UI 版本、LSPosed 版本）
  4. 如希望在 [CONTRIBUTORS.md](CONTRIBUTORS.md) 中署名，请一并附上希望展示的昵称与主页链接
