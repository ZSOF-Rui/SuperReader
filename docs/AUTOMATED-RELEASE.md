# GitHub Actions 自动测试与发布

公开仓库的 `.github/workflows/ci.yml` 同时承担日常 CI 与自动发布。后续发版只需要提交源码（在 `app/build.gradle` 递增版本号），不需要在本地打包 APK、修改站点清单或手动创建 GitHub Release。

## 工作流做什么

1. **Android 测试与构建**（`android`）
   - JDK 17、Gradle 8.9、Android SDK 35 / build-tools 35.0.0。
   - 运行 official / preview / dev / lab 四个 flavor 的 JVM 单元测试。
   - 构建 official / preview / dev 三个 Debug APK（lab 只测试，不构建、不上传）。
   - 校验权限、HTTPS 更新端点与 `site/data/releases.json` 解析测试。
   - main 分支推送时，用稳定测试签名证书校验 official / preview APK（SHA-256 前缀 `c5446d7d`）。
2. **站点与工具检查**（`site`）
   - 检查 `site/assets/app.js` 语法、`scripts/release-tools.test.mjs`、`scripts/check-site.mjs`。
3. **自动发布**（`release`，只对 main 的 push 或手动非 dry-run）
   - 读取 `app/build.gradle` 与 `site/data/releases.json`，只发布 `versionCode` 递增的通道（stable / preview）；没有版本变化时只测试，不发布。
   - 下载 Actions 构建的 APK，复制到 `site/downloads/SuperReader-<versionName>.apk`，计算大小与 SHA-256。
   - 更新 `site/data/releases.json` 的 `latest` / `history` / `updatedAt`，更新 `site/index.html` 的版本、文件名、哈希、日期、大小与回退文案，并同步 README 下载表和 CHANGELOG。
   - 用 `GITHUB_TOKEN` 创建或更新 GitHub Release（标签 `v<versionName>`），上传 APK 与 `SHA256SUMS.<channel>`；正式版设为 latest，预览版设为 prerelease。
   - 把生成的站点、清单、下载包与变更记录提交回 main（提交信息 `chore(release): publish ... [skip ci]`）。
4. **部署 Pages**（`deploy-pages`，仅当本次生成并提交了新发布）
   - 重新检出 main 最新提交，运行站点检查后上传并部署到 GitHub Pages。

## 未来发版方式

1. 修改源码并完成你需要的本地或真机验证（公共 CI 不验证真实 NFC/卡片）。
2. 在 `app/build.gradle` 递增版本：
   - official `versionCode` +1，`versionName` 改为新版本号；
   - preview `versionCode` +1，`versionName` 改为 `<新版本号>-previewN`；
   - dev / lab 顺手递增（不公开分发）。
3. 可选：在 `CHANGELOG.md` 增加 `### ... <versionName>` 小节，发布说明会优先取其中的列表；没有写时自动用自上一个版本标签以来的提交主题。
4. 提交并推送到 `main`。

之后 Actions 会自动测试、构建、签名校验、发布 Release、回写站点并部署 Pages。提交后不需要再运行本地 Gradle 或手动改 `site/data/releases.json`。

## 稳定签名 Secret

自动发布需要仓库 Actions Secret：

- 名称：`ANDROID_DEBUG_KEYSTORE_BASE64`
- 内容：本机 `~/.android/debug.keystore` 的 base64（与项目既有 APK 相同的 Android Debug 测试证书 `c5446d7d…`）。

Secret 只用于 Actions 还原测试签名，不写入仓库。公开仓库不提供 Secret 给 fork 的 PR，这类 PR 仍会跑测试与构建，但 main 分支的发布签名校验不会通过；维护者合并后由 main 工作流生成正式测试包。

## 手动测试（不发布）

在 GitHub Actions 页面选择 **CI and Auto Release → Run workflow**，勾选 `dry_run` 后运行：只执行测试、构建、上传 Debug APK artifact，不发布 Release、不改站点。

普通 push 与 PR 都会运行测试与构建；没有递增版本号的 main 提交也只会测试，不会产生重复 Release。

## 边界与成本

- GitHub 公共仓库的 `ubuntu-latest` Actions 运行器可用于日常 JVM 单测、Android Debug 构建、站点检查与发布打包，可减少本地构建与清理负担。真实 NFC、卡片、ADB 模拟器界面与生产签名仍需要本地或专用真机环境。
- 工作流生成的是 Android Debug 测试签名 APK，不是应用商店生产签名。
- 自动发布只更新 GitHub Pages 官网与 GitHub Release；Qoder 镜像站仍需在 Qoder Desktop 端发布准备好的 `dist/qsite`。
- 生产发布请勿写入真实卡片/证件数据、keystore base64 或用户日志到提交中；Secret 只存放在 GitHub 加密 Secret。
