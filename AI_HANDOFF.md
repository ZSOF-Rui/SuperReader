# 卡阅 SuperReader — 给下一个 AI 会话的交接

> 交接时间：2026-11-01
> 交接范围：三个 flavor 加入自定义卡名称并在结果页标题展示；正式版 1.7.1、预览版 1.8.0-preview3、开发版 1.9.0-dev3 发布；官网、GitHub、镜像站、GitHub Release 与交接文档同步。除 QQ 交付与真机真卡验收外均已完成。
> 本文描述的是**当前工作区**，不是某个 git 提交。项目全量历史、D1–D40 决策、失败路径、真机/真卡验收清单在 [HANDOFF.md](HANDOFF.md)，本文只写这次改动、当前状态、材料与剩余步骤。
> 如果本文与代码冲突，以代码为准；如果本文与 `HANDOFF.md` 第 0 节冲突，说明 `HANDOFF.md` 还没更新到最新发布，先核对 `app/build.gradle`、`site/data/releases.json` 与公开仓库。

## 0. 一句话现状

D40 已完成代码与发布：三个 flavor 共用同一套主源码，读卡结果页现在把**用户自定义的卡名称显示为主标题**、原卡片名作为副标题，改名后当前结果页立即同步；official 升到 `1.7.1 (16)`、preview 升到 `1.8.0-preview3 (27)`、dev 升到 `1.9.0-dev3 (29)`，三 flavor 各 148 个 JVM 测试全通过；公开仓库已推送 `3ed7cc8`，GitHub Pages、GitHub raw 与 Qoder 镜像三路清单和本地字节一致（SHA-256 `8ea652…`），GitHub Release `v1.7.1` 与 `v1.8.0-preview3` 已创建并上传 APK。唯一未完成的是 QQ 文件传输助手发送 dev3（当前会话没有可用的 QQ 工具，未发送）以及用户自持真机 + 真卡验收。

## 1. 用户最新要求与完成度

用户原话：

> 三版本都加入自定义卡名称，完成后同步发布，更新GitHub，网站，以及release和交接文档，同时dev版用我QQ的文件传输助手群发一份给我

此前用户通过选择项确认了展示方式：

> 结果页标题显示自定义名（推荐）

| 要求 | 状态 | 说明 |
| --- | --- | --- |
| 三个 flavor 都支持自定义卡名称 | 已完成 | 三 flavor 共用 `app/src/main`，无 flavor 分支；结果页主标题显示自定义名 |
| 同步发布 | 已完成 | official 1.7.1 (16)、preview 1.8.0-preview3 (27)、dev 1.9.0-dev3 (29) 均已构建 |
| 更新 GitHub | 已完成 | 公开仓库 `.tmp/public-repo` 最新提交 `3ed7cc8`，已推送 `origin/main` |
| 更新网站 | 已完成 | `site/index.html`、`site/README.md`、根 `README.md` 与公开仓库 `CHANGELOG.md` 已更新；GitHub Pages 已部署 |
| 更新 release | 已完成 | GitHub Release `v1.7.1`（latest）与 `v1.8.0-preview3`（prerelease）已建，资产含 APK 与 `SHA256SUMS` |
| 更新交接文档 | 已完成 | 本文（D40）+ `HANDOFF.md` 的 D40/版本/发布状态/附录 + `docs/handoff/2026-11-01-custom-name/` 材料 |
| dev 版通过 QQ 文件传输助手群发 | **未完成** | 当前会话没有操作 QQ 的工具；APK 已备好，见第 9 节，不能声称已发送 |
| 真机 + 真卡验收 | **待用户执行** | 模拟器无 NFC，不能替代真卡结论；见第 11 节 |

## 2. 自定义卡名称：行为与语义

### 2.1 用户看到的行为

1. 读取一张卡或证件后，右上角有“保存”按钮；`report.demo == true` 的演示数据不显示保存按钮，避免把演示数据写进卡包。
2. 点“保存”弹出命名对话框：
   - 首次保存：标题“保存这张卡 / 保存这张证件”，输入框预填 `SavedCardStore.defaultName(report)`。
   - 已保存过的当前卡：标题“重命名这张卡 / 重命名这张证件”，按钮文案变为“已保存”，输入框预填当前保存名。
3. 保存后结果页立即更新：
   - **主标题** = 自定义名（非空且不等于原卡片标题时）。
   - **副标题** = 原卡片标题（例如 `中国银行 · 长城跨境通（VISA） · 金卡`）；如果自定义名与原卡片标题相同，则副标题回到原来的 `identity.subtitle`（例如 `VISA DEBIT`）。
4. 卡包页打开已保存的卡：直接用保存名作为主标题，原卡片标题作为副标题。
5. 卡包页重命名：如果重命名的是当前结果页正在显示的卡，`renameSavedCard` 会同步更新 `savedName`，不需要退出重进。
6. 删除当前卡：`deleteSavedCard` 同时清空 `savedId` / `savedName`，结果页回到原卡片标题。
7. 名称规则：`trim()` 后最多 40 个字符；留空则回退到默认名。
8. 默认名规则：`原卡片标题 · 卡号后 4 位`（没有 4 位数字卡号时只用标题）。因此**不改名直接保存**时，主标题会变成类似 `中国银行 · 长城跨境通（VISA） · 金卡 · 0180`，副标题仍是原卡片标题。这是现有默认名的预期行为，不是重复渲染 bug；如果下一个会话要优化，应先和用户确认默认名是否还带后 4 位。

### 2.2 为什么三版本同时生效

`official` / `preview` / `dev` 三个 flavor 都从 `app/src/main` 取源码，只有资源、BuildConfig 与实验数据目录不同。本次没有写任何 flavor 分支，所以三版本行为一致；预览版和开发版额外拥有的实验卡、实验证件也走同一套结果页与卡包逻辑。

## 3. 代码改动与位置（精确）

本次没有新增依赖、没有改 JSON 结构、没有改数据库。核心是把既有 `savedName` 接到结果页标题，并让重命名同步当前结果页。

### 3.1 `app/src/main/java/com/superreader/app/ui/screens/ResultScreen.kt`

- 第 112 行：`ResultScreen` 新增/使用 `savedName: String?` 参数。
- 第 190–197 行：保存按钮；`if (!report.demo)` 才显示，文案在 `已保存` / `保存` 之间切换。
- 第 232–238 行：把 `savedName` 传给 `IdentityPanel`。
- 第 467–476 行：保存/重命名对话框；标题按“是否已保存 + 是否证件”切换，初始值为 `savedName ?: SavedCardStore.defaultName(report)`。
- 第 585–631 行：`IdentityPanel` 的标题逻辑：

```kotlin
val customTitle = savedName?.takeIf { it.isNotBlank() && it != identity.title }
val displayTitle = customTitle ?: identity.title
...
if (identity.category == CardCategory.DOCUMENT) {
    DocumentIdentityTitle(displayTitle, Ink)
} else {
    Text(
        text = displayTitle,
        style = MaterialTheme.typography.headlineSmall,
        color = Ink
    )
}
val subtitleText = if (customTitle != null) identity.title else identity.subtitle
if (!subtitleText.isNullOrBlank()) {
    Spacer(Modifier.height(3.dp))
    Text(
        text = subtitleText,
        style = MaterialTheme.typography.bodyMedium,
        color = InkSecondary
    )
}
```

注意：

- 证件与银行卡共用这套标题；证件仍用 `DocumentIdentityTitle` 的排版，只换文本。
- `customTitle` 只在“非空且不等于原标题”时生效，避免默认名恰好等于标题时出现两行重复。
- 没有引入 `LineBreak.Heading`。D39 已证明它会拆断“长城跨境通”，用户明确否决；标题继续默认换行，不缩字号、不截断。

### 3.2 `app/src/main/java/com/superreader/app/ui/ReaderViewModel.kt`

- 第 67 行：`ReaderUiState.savedName: String? = null`。
- 第 278–289 行 `openSavedCard`：打开卡包条目时设置 `savedId`、`savedName = card.name`。
- 第 292–315 行 `saveCurrentCard(name)`：
  - `if (report.demo) return`，演示数据不落盘。
  - 已有 `savedId` 走 `savedCardStore.rename(existingId, name)`，否则 `save(report, name)`。
  - 成功后更新 `savedCards`、`savedId`、`savedName`，并提示“已保存到本机”。
- 第 317–328 行 `renameSavedCard(id, name)`：卡包页重命名；仅当 `it.savedId == id` 时同步当前结果页的 `savedName`。
- 第 330–342 行 `deleteSavedCard(id)`：删除当前卡时清空 `savedId` / `savedName`。
- 第 435、450 行：演示卡与文档入口显式 `savedName = null`，避免串用上一张卡的名称。

### 3.3 `app/src/main/java/com/superreader/app/data/SavedCardStore.kt`

- 第 49–57 行 `save`：`name = name.trim().ifBlank { defaultName(report) }.take(MAX_NAME)`。
- 第 62–63 行 `rename`：同样 `trim().take(MAX_NAME)`。
- 第 107 行：旧 JSON 没有 `name` 字段时回退 `defaultName(report)`，旧卡包不会因升级丢名称。
- 第 115 行：`MAX_NAME = 40`。
- 第 117–125 行 `defaultName`：卡片标题 + 卡号后 4 位；这是保存对话框的预填值。

### 3.4 测试

三 flavor 各 148 个测试 / 19 个类 / 0 失败 / 0 错误（结果文件时间 2026-11-01 14:32）。D40 的自定义名逻辑目前**没有专门的 JVM 测试**，因为主要逻辑在 Compose 组合函数与 ViewModel 状态更新里；已有测试覆盖卡包存储的保存/重命名与默认名。下一个会话若要补测试，优先给 `SavedCardStore.rename` 与 `ReaderViewModel.renameSavedCard` 的“当前卡同步 / 非当前卡不同步”加断言。

## 4. 验证证据与材料

### 4.1 模拟器截图

目录：`docs/handoff/2026-11-01-custom-name/`

| 文件 | 尺寸/哈希 | 内容 | 证据边界 |
| --- | --- | --- | --- |
| `01-custom-title-dev3.png` | 112,317 B；SHA-256 `27c3ad335ec7f4d2809365645239d7d47af0585e396b2be005285bc462efe5ce` | dev3 结果页：主标题 `SalaryCard`，副标题 `中国银行 · 长城跨境通（VISA） · 金卡`，带“模拟器界面测试数据。”提示 | **合成测试数据**，见下 |

**关键证据边界（不要写成真实读卡）：**

- 模拟器没有 NFC，读不到真实卡。
- 演示卡 `report.demo = true`，结果页不显示保存按钮，无法在模拟器里正常走“读卡 → 保存 → 改名”。
- 截图里的 `SalaryCard` 是向模拟器 `files/saved_cards.json` 注入的合成报告，条目特征：`id=saved-1700000000000-test`、`uid=04AABBCCDD`、`name=SalaryCard`、`note=模拟器界面测试数据。`、`demo=false`。
- 因此该截图只证明“卡包条目打开后，主标题显示保存名、副标题显示原卡片名”的渲染路径；**不证明**真实读卡后的保存、重命名、重启持久化。这些仍待真机验收。

材料索引见 `docs/handoff/2026-11-01-custom-name/README.md`。D39 的标题截图仍在 `docs/handoff/2026-11-01-card-title/`，不要混淆。

### 4.2 测试与构建（最终状态）

- 2026-11-01 14:32 三 flavor 单测：
  - `testOfficialDebugUnitTest`：148 tests / 19 classes / 0 failures / 0 errors
  - `testPreviewDebugUnitTest`：148 tests / 19 classes / 0 failures / 0 errors
  - `testDevDebugUnitTest`：148 tests / 19 classes / 0 failures / 0 errors
- 最终 APK：

| APK | 大小 | SHA-256 | 包名 / 版本 |
| --- | --- | --- | --- |
| `site/downloads/SuperReader-1.7.1.apk` | 11,839,137 B | `9b25e037360a8f0258901302e37c5b12db00861252324aa4b7b94018ca436269` | `com.superreader.app` / 16 / 1.7.1 |
| `site/downloads/SuperReader-1.8.0-preview3.apk` | 13,508,918 B | `211e1fe26f2845a23f87466b2a69829cf1d7fc38e31f5bf2b0f8a355eb26d604` | `com.superreader.app.preview` / 27 / 1.8.0-preview3 |
| `dist/SuperReader-1.9.0-dev3.apk` | 13,508,922 B | `d68f14cd2d0880c35a5c9dbec58aa6ae5f959253aba470c56815c25e200138c9` | `com.superreader.app.dev` / 29 / 1.9.0-dev3 |

- `dist/qsite/downloads/` 中的 stable / preview 两个包与 `site/downloads/` 同名文件哈希一致。
- 镜像站只保留清单引用的最新 stable + preview 两个 APK；dev 包不上站点、不进清单。
- 权限口径未变：`NFC` + `INTERNET` + 各包名的 AndroidX 动态接收器权限；没有存储、定位、通讯录权限。

### 4.3 清单一致性

- `site/data/releases.json` 与 `dist/qsite/data/releases.json` 字节一致，SHA-256 `8ea652218111847d49b78753c1dc281924495aba1746c820f546832a80a059e7`。
- `updatedAt = 2026-11-01T14:31:51+08:00`。
- stable latest：`1.7.1` / 16 / 11,839,137 B / `9b25e037…` / `downloads/SuperReader-1.7.1.apk`。
- preview latest：`1.8.0-preview3` / 27 / 13,508,918 B / `211e1fe2…` / `downloads/SuperReader-1.8.0-preview3.apk`。
- stable history 最前是 `1.7.0 (15)`；preview history 最前是 `1.8.0-preview2 (26)`。
- 两个 latest 的 notes 都包含“保存卡片后可自定义名称；结果页标题显示自定义名，原卡片名作为副标题，改名后立即同步。”

## 5. 发布状态

### 5.1 版本（`app/build.gradle`）

| flavor | applicationId | versionCode | versionName | 应用名 | 发布状态 |
| --- | --- | --- | --- | --- | --- |
| official | `com.superreader.app` | 16 | `1.7.1` | 卡阅 | 已发官网 / GitHub / 镜像 / Release |
| preview | `com.superreader.app.preview` | 27 | `1.8.0-preview3` | 卡阅预览版 | 已发官网 / GitHub / 镜像 / Release |
| dev | `com.superreader.app.dev` | 29 | `1.9.0-dev3` | 卡阅开发版 | 只出内部包；不上网站、不进清单、不建 Release |

### 5.2 本地主仓库

- 路径：`<PROJECT_ROOT>`，分支 `main`。
- 主仓库没有配置 remote；不要试图从这里 `git push` 到公开仓库。
- 工作区有大量未提交改动（D33–D40 + 本次自定义名、站点、数据、文档）。不要 `git reset --hard`、`git clean -fd` 或覆盖这些改动。
- 未跟踪的重要文件：`app/src/experimental/`、`GlobalBankBins.kt`、`UpdateChecker.kt`、`site/downloads/*.apk`、`docs/handoff/`、`dist/`、根目录 `.卡阅更新镜像.qoder.site`（含内部 ID，不要公开）。

### 5.3 公开仓库（不含核心源码）

- 路径：`<PROJECT_ROOT>\.tmp\public-repo`
- remote：`https://github.com/ZSOF-Rui/SuperReader.git`
- 最新提交：`3ed7cc8 发布 1.7.1 与 1.8.0-preview3：结果页显示自定义卡名称`（已推送 `origin/main`；推送前 fetch 确认远端无新提交，属于快进推送，未 force）
- 上一提交：`aa4ce4b 发布 1.8.0-preview2：卡详情标题展示产品名与等级`
- 工作区当前干净（`git status --short` 无输出）。
- **不包含** `app/`、`windows/`、`ios/` 核心源码，也不包含 `HANDOFF.md` / `AI_HANDOFF.md`。
- 推送前必须 `git fetch`；如远端有用户的新提交，先 `git pull --rebase origin main`，绝不 force push。
- 本机直连 DNS 失败；访问 GitHub/官网需代理 `127.0.0.1:7890`。不要打印 token。

### 5.4 线上渠道

- 官网：`https://superreader.828696.xyz/`
- GitHub raw 清单：`https://raw.githubusercontent.com/ZSOF-Rui/SuperReader/main/site/data/releases.json`
- 镜像站：`https://superreader-update-ch09cuq83vg.qoder.website/`
- 三路均已复核与本地清单字节一致；下载 APK 实算哈希一致。
- 官网与 GitHub 由公开仓库的 GitHub Pages 自动部署；镜像站是 `dist/qsite/` 的独立发布。
- `dist/qsite/` 只含 `index.html`、`assets/`、`data/releases.json` 与 stable/preview 两个 APK；`check-qsite.mjs` 通过。

### 5.5 GitHub Release

| Release | 类型 | Release ID | 发布时间（UTC） | 资产 |
| --- | --- | --- | --- | --- |
| `v1.7.1` | latest | 430406949 | 2026-11-01T06:37:37Z | `SuperReader-1.7.1.apk` 11,839,137 B + `SHA256SUMS` |
| `v1.8.0-preview3` | prerelease | 430407074 | 2026-11-01T06:37:59Z | `SuperReader-1.8.0-preview3.apk` 13,508,918 B + `SHA256SUMS` |

- 链接：`https://github.com/ZSOF-Rui/SuperReader/releases/tag/v1.7.1`、`https://github.com/ZSOF-Rui/SuperReader/releases/tag/v1.8.0-preview3`。
- 资产大小已通过 GitHub API 与本地哈希复核。
- D39 的 `v1.6.0` 仍是更早的历史 Release；不要把它当作 latest。

### 5.6 Qoder 镜像站

- 描述文件：根目录 `.卡阅更新镜像.qoder.site`；`projectId=01a191f0-c297-7253-ab0d-f760d6cbc0a1`，`siteId=01a191f0-c298-73dc-a17f-44b8e1349a8f`。
- 本次发布 action：`e3d0b985-ad7d-4369-8829-f968e089147a`；publish operation：`01a195d1-717a-770f-93f9-088cb8bd87c7`；状态 `published: true`、`readiness: publication_completed`。
- **注意**：根描述文件里可能仍记录 D39 的旧 action `f57759d3-1ce2-4e52-9c0f-9b4b9cfeaf32`。判断当前发布状态要用 `get_publish_status` 查本次 action，不要只看描述文件里的旧 ID。
- 后续更新复用同一 project/site，不要新建站点；镜像站总量必须 ≤ 50 MiB（当前约 24.2 MiB）。

## 6. 本次发布已执行步骤（复核 / 下次发版复用）

> **状态：A–E 已执行完毕，F 本次进行中（本文与 HANDOFF 更新）。** 命令与预期值已与最终产物核对；新发版时不要覆盖旧 APK、不要动历史清单。

### 阶段 A：改代码与测试

1. 三个 flavor 共用主源码，无需改 flavor 分支。
2. 跑三 flavor 单测：

```bash
export JAVA_HOME=<PROJECT_ROOT>/.tools/jdk17
export GRADLE_USER_HOME=<PROJECT_ROOT>/.gradle-home
cd /f/Program/SuperReader
.tools/gradle-8.9/bin/gradle testOfficialDebugUnitTest testPreviewDebugUnitTest testDevDebugUnitTest --offline --rerun-tasks -q
```

预期退出码 0，每个 flavor 148 tests / 19 classes / 0 failures / 0 errors。测试数变化时先查是新增/删除了测试，不要直接改断言。

3. 构建三个 debug 包：

```bash
.tools/gradle-8.9/bin/gradle assembleOfficialDebug assemblePreviewDebug assembleDevDebug --offline -q
```

### 阶段 B：升版本并校验

1. `app/build.gradle`：official `16` / `1.7.1`，preview `27` / `1.8.0-preview3`，dev `29` / `1.9.0-dev3`。
2. 用 `aapt` 验包：

```bash
.tools/android-sdk/build-tools/35.0.0/aapt.exe dump badging app/build/outputs/apk/official/debug/app-official-debug.apk | head -3
.tools/android-sdk/build-tools/35.0.0/aapt.exe dump badging app/build/outputs/apk/preview/debug/app-preview-debug.apk | head -3
.tools/android-sdk/build-tools/35.0.0/aapt.exe dump badging app/build/outputs/apk/dev/debug/app-dev-debug.apk | head -3
```

3. 复制新包（用新文件名，不覆盖旧包）：

```bash
cp app/build/outputs/apk/official/debug/app-official-debug.apk site/downloads/SuperReader-1.7.1.apk
cp app/build/outputs/apk/preview/debug/app-preview-debug.apk site/downloads/SuperReader-1.8.0-preview3.apk
cp app/build/outputs/apk/dev/debug/app-dev-debug.apk dist/SuperReader-1.9.0-dev3.apk
```

4. 计算并记录真实大小/哈希：

```bash
stat -c '%s %n' site/downloads/SuperReader-1.7.1.apk site/downloads/SuperReader-1.8.0-preview3.apk dist/SuperReader-1.9.0-dev3.apk
sha256sum site/downloads/SuperReader-1.7.1.apk site/downloads/SuperReader-1.8.0-preview3.apk dist/SuperReader-1.9.0-dev3.apk
```

### 阶段 C：站点、镜像与检查

1. `site/data/releases.json`：stable latest 换 1.7.1，原 1.7.0 移入 history 最前；preview latest 换 preview3，原 preview2 移入 history 最前；`updatedAt` 用真实时间。
2. `site/index.html`、`site/README.md`、根 `README.md` 与公开仓库 `CHANGELOG.md` 同步版本与自定义名称文案。
3. 同步镜像：

```bash
cp site/data/releases.json dist/qsite/data/releases.json
cp site/downloads/SuperReader-1.7.1.apk dist/qsite/downloads/
cp site/downloads/SuperReader-1.8.0-preview3.apk dist/qsite/downloads/
# 删除清单不再引用的旧包，check-qsite.mjs 会拒绝 stale 文件
rm -f dist/qsite/downloads/SuperReader-1.7.0.apk dist/qsite/downloads/SuperReader-1.8.0-preview2.apk
```

4. 跑检查：

```bash
node scripts/check-site.mjs
node scripts/check-qsite.mjs
```

`UpdateCheckerTest` 会直接读取 `site/data/releases.json` 与 `dist/qsite/data/releases.json`，清单与 APK 必须在跑测试前同步好。

### 阶段 D：公开仓库与 Release

1. `cd /f/Program/SuperReader/.tmp/public-repo && git fetch origin`；如远端有新提交先 `git pull --rebase origin main`。
2. 只复制公开内容：`site/`、根 `README.md`、`CHANGELOG.md`、公开 `docs/`、`scripts/`。不要复制 `app/`、`windows/`、`ios/`、`HANDOFF.md`、`AI_HANDOFF.md`、`.tools/`、`.tmp/`、`dist/`、密钥或真实卡片数据。
3. 提交并推送（本机需代理）：

```bash
export HTTPS_PROXY=http://127.0.0.1:7890
export HTTP_PROXY=http://127.0.0.1:7890
git add site README.md CHANGELOG.md
git commit -m "发布 1.7.1 与 1.8.0-preview3：结果页显示自定义卡名称"
git push origin main
```

4. GitHub Release：`v1.7.1` 为 latest、`v1.8.0-preview3` 为 prerelease；上传对应 APK 与 `SHA256SUMS`。不要覆盖历史 Release。
5. 等 Pages Actions 完成后用代理复核三路清单与 APK 哈希。`curl` 直连失败不代表部署失败。

### 阶段 E：Qoder 镜像重新发布

1. 按 `sites-hosting` 流程，复用 `.卡阅更新镜像.qoder.site` 的 project/site，产物目录 `<PROJECT_ROOT>\dist\qsite`。
2. prepare → publish，确认 `published: true`。
3. 用代理复核 `https://superreader-update-ch09cuq83vg.qoder.website/data/releases.json` 与两个 APK 哈希。

### 阶段 F：交接文档

1. 更新 `HANDOFF.md`：第 0 节版本/指纹、第 1 节现状、新增 D40、第 6 节发布状态、附录 A.1/A.4/A.5。
2. 更新本文与 `docs/handoff/2026-11-01-custom-name/README.md`。
3. 给用户汇总 APK、哈希、站点链接、Release 链接与未完成项（QQ、真机验收）。

## 7. 硬约束（不可违反）

1. **只读**：不写卡、不克隆、不模拟、不圈存、不破解密钥。六张实验卡（八达通、澳门通、悠游卡、T-money、Suica、EZ-Link）只有只读命令。
2. **不泄露凭据**：不要打印 GitHub token、代理密码、keystore/base64。公开仓库不要提交 `*.jks`、`*.keystore`、base64 密钥。
3. **公开仓库不含核心源码**：`app/`、`windows/`、`ios/` 的核心源码只留在主仓库；公开仓库只放站点、公开文档、参考资料索引、脚本与安装包。
4. **不伪造真实卡结论**：六张实验卡、163 家银行产品名、全球 BIN、香港/境内外币 BIN、回乡证/台胞证都没有真卡验收。只能写“代码/合成测试/公开数据推断”，不能写“已支持/已修复/官方确认”。621790 没有等级数据，不能编。模拟器截图中的 `SalaryCard` 是注入的合成数据，不能写成真实读卡。
5. **不擅自扩大联网**：`INTERNET` 只用于用户手动“检查更新”的三路 HTTPS 清单 GET（官网、GitHub、镜像站）；开发版另用于局域网手机桥接。不要加自动检查、后台任务、遥测、卡片数据上传。
6. **不覆盖旧产物**：`site/downloads/`、`dist/` 的旧 APK 保留回滚；新版本用新文件名。镜像站例外：只保留清单引用的最新两个包。
7. **临时文件放 `.tmp`**，不要占用 C 盘；不要删除用户的未提交改动；不要 `git reset --hard` / `git clean -fd`。
8. **推送前先 fetch/rebase**，绝不 force push；用户可能用网页/GitHub Desktop 直接改远端。
9. **QQ 交付不要假装成功**：当前没有可用 QQ 工具。只能提供 APK 路径与哈希，让用户手动发送，并明确写“未发送”。
10. **不要安排关机**：上一轮关机任务已完成；除非用户再次明确要求，不要再调度关机。

## 8. 已知坑与排错

### 8.1 构建环境

```bash
export JAVA_HOME=<PROJECT_ROOT>/.tools/jdk17
export GRADLE_USER_HOME=<PROJECT_ROOT>/.gradle-home
export ANDROID_SDK_ROOT=<PROJECT_ROOT>/.tools/android-sdk
export ANDROID_AVD_HOME=<PROJECT_ROOT>/.tools/avd
```

- Gradle 必须加 `--offline`，依赖缓存已在 `.gradle-home`。
- `app/build.gradle` 是 Groovy，不是 `.kts`。
- `UpdateCheckerTest` 读真实清单；清单没同步时会失败，这是预期。
- APK 哈希每次构建都可能变化；交接与清单必须填实际值，不能凭记忆。

### 8.2 模拟器与截图

- `scripts/start-emulator.cmd` 一键启动；手动见 `docs/emulator.md`。
- 720×1280；首页演示按钮坐标会随头部/滚动变化，先 `uiautomator dump` 或截图确认再点。
- `adb shell cat /sdcard/...` 在 Git Bash 会被路径转换，必须加 `MSYS_NO_PATHCONV=1`。
- 模拟器没有 NFC；演示卡 `report.demo = true` 不能保存。想验证“自定义名标题”只能注入 `saved_cards.json` 合成条目，且必须在材料中标明。
- 注入路径（dev 包）：`/data/data/com.superreader.app.dev/files/saved_cards.json`；测试条目见第 4.1 节。

### 8.3 标题与命名

- 不要把 `lineBreak` 传给 `Text`，它只属于 `TextStyle`；`LineBreak.Heading` 会拆断产品名，已被用户否决。
- 自定义名生效条件是“非空且不等于原标题”；改这个条件前先想清楚默认名带后 4 位的情况。
- 历史/卡包标题是保存时的字符串；旧记录不会自动重算，除非重新读卡或做迁移。
- 重命名只同步“当前正在显示的卡”（`savedId == id`）；不要改成全局覆盖。

### 8.4 网络

- 本机直连 DNS 解析 `github.com` / `superreader.828696.xyz` 失败；用 `127.0.0.1:7890` 代理。
- `curl` 直连失败 ≠ 部署失败；先查 Actions、Pages 与代理访问结果。
- GitHub raw 在部分网络可能被阻断；镜像站是第三路回退。
- 真机网络是否可达官网仍需用户验证。

### 8.5 数据/BIN

- 用户报过的 543464“0 个支付应用”是 PPSE/AID 探测问题，BIN 表不能补救。
- 同卡号多支付应用按“协议 + 卡号”合并，只有合成测试，真卡未复验。
- `卡等级` 存在 `fields` 里而不是 `CardIdentity` 独立字段，旧历史能保留。
- 产品名匹配是 `(prefix, bankName)` 精确匹配；新增数据必须同时保证 BIN 主表号段与银行名一致。

## 9. QQ 交付：未完成，APK 已备好

- 当前会话没有可操作 QQ 的工具，**没有发送**，不要声称已发送或已群发。
- 待发送文件：`<PROJECT_ROOT>\dist\SuperReader-1.9.0-dev3.apk`
  - 包名 `com.superreader.app.dev`，版本 `1.9.0-dev3 (29)`
  - 大小 13,508,922 B
  - SHA-256 `d68f14cd2d0880c35a5c9dbec58aa6ae5f959253aba470c56815c25e200138c9`
- 建议用户手动拖入 QQ“文件传输助手”；如果下一个会话具备 QQ 文件发送工具，先确认发送对象与文件哈希，再执行并如实回报。

## 10. 代码地图（本次相关）

| 文件 | 作用 |
| --- | --- |
| `app/src/main/java/com/superreader/app/ui/screens/ResultScreen.kt` | 结果页；第 112、190–197、232–238、467–476、585–631 行是自定义名重点 |
| `app/src/main/java/com/superreader/app/ui/ReaderViewModel.kt` | `savedName` 状态、保存/重命名/删除同步；第 67、278–342 行 |
| `app/src/main/java/com/superreader/app/data/SavedCardStore.kt` | 卡包持久化、名称裁剪、默认名；第 49–63、107、115–125 行 |
| `app/src/main/java/com/superreader/app/ui/screens/SavedCardsScreen.kt` | 卡包列表与重命名入口 |
| `app/src/main/java/com/superreader/app/protocol/EmvReader.kt` | 银行卡标题/字段构造（D39） |
| `app/src/main/java/com/superreader/app/data/DemoCards.kt` | 演示数据（不可保存） |
| `app/build.gradle` | 三 flavor 包名、版本号、BuildConfig |
| `site/data/releases.json` | 官网/应用内更新/GitHub/镜像站共用清单 |
| `site/index.html` | 官网下载与文案 |
| `scripts/check-site.mjs` / `scripts/check-qsite.mjs` | 发布前检查 |
| `docs/handoff/2026-11-01-custom-name/` | 本次截图与索引 |
| `HANDOFF.md` | 全量历史、D1–D40、真机/真卡验收清单 |

## 11. 真机/真卡验收仍待用户完成

以下都不是本次能解决的，必须保持“未验证”口径：

- 自定义名称完整链路：真实读卡 → 保存并命名 → 结果页主标题变化 → 退出重进 → 卡包重命名 → 重启应用后名称仍在。
- 自定义名与证件：护照、回乡证、台胞证的保存/重命名与标题展示。
- 621790：确认标题显示 `中国银行 · 借记IC联名卡`，且确实没有卡等级；需要等级时必须补可靠数据源，不能猜。
- 400221 演示卡只用于 UI，不代表真实 400221 卡。
- 六张实验卡：八达通余额、澳门通余额/交易、悠游卡默认 Key A、T-money、Suica、EZ-Link。
- 163 家银行产品名/等级、全球 BIN 兜底、香港与境内外币 BIN、同卡号多应用合并。
- 回乡证/台胞证 BAC 与 DG1/DG11。
- 三路更新检查在真机网络下的单路/两路/全失败回退。
- 设置页在小屏/大字体、自动保存开关的实际读卡行为。

用户用真机 NFC + 真卡验收；模拟器只能验证 UI 与演示/注入数据。

## 12. 任务状态

| 任务 | 状态 |
| --- | --- |
| 三 flavor 自定义卡名称 | 已完成（共用主源码，结果页主标题 + 副标题） |
| 构建并测试三 flavor | 已完成（148 × 3 全通过） |
| 同步官网、GitHub、镜像站 | 已完成并三路复核 |
| GitHub Release | 已完成（v1.7.1 latest、v1.8.0-preview3 prerelease） |
| 交接文档与材料 | 已完成（本文、HANDOFF D40、截图索引） |
| QQ 文件传输助手发送 dev3 | **未完成**（无工具，APK 已备好） |
| 真机 + 真卡验收 | 待用户执行（模拟器无 NFC） |

发布工作到此结束。下一会话若没有新的用户需求，不要重复发版；先读 `HANDOFF.md` 第 0 节与 D40，确认线上版本后再决定是否修改。
