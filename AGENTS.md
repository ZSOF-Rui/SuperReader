# 卡阅 SuperReader — 给 DSH 的项目手册

- 交接日期：2026-12-08
- 交接来源：Qoder Desktop 会话（项目已完成 D64 全量发布）
- 适用对象：DeepSeek Harness（DSH）。DSH 会自动加载项目根的 `AGENTS.md`；本文件即项目指令。
- 先读完本文件，再按需读 `HANDOFF.md`（完整决策与发布日志）、`SKILLS-AGENTS-HANDOFF.md`（Skill/Agent 盘点）。

## 0. 一句话使命

卡阅（SuperReader）是一个**只读**的 Android NFC 读卡器：把交通卡、银行卡、电子证件贴近手机，读取并解释芯片里的公开信息；发行正式版与预览版两个公开渠道，开发版与实验室版只用于内部验证。

长期目标：在不写卡、不克隆、不上传卡片数据的前提下，尽可能覆盖更多城市交通卡、银行卡与电子证件的公开读取能力，并把每个版本稳定地送到官网、GitHub 与镜像站。

## 1. 硬边界（不可违反）

1. 正式版、预览版、开发版一律**只读**：不写块、不克隆、不模拟、不充值、不破解密钥、不上传卡片数据。
2. lab（实验室版）是唯一例外：仅限用户本人卡片、显式开关 + 二次确认、一次性空白块写入—校验—恢复；**lab 永远不发布、不分发、不进入站点/镜像/清单/公开仓库/Release**。
3. 不打印、不提交任何密钥、令牌、代理密码、keystore、base64 数据；涉及 GitHub 操作时用 `git credential fill` 取令牌，禁止回显。
4. 当前所有 APK 都使用 Android Debug 测试证书（证书 SHA-256 `c5446d7d…`），**不可上架应用商店**，也不要把“测试签名”说成生产签名。
5. 只有用户本人完成的真机/真卡测试才算验证。模拟器、单元测试、DEX 字符串检查只能证明代码与产物，不能证明某张卡可用；对外汇报必须区分“已实现 / 已测试 / 已真卡验证”。
6. 已发布的 `dist/SuperReader-*.apk` 不得覆盖；发新版必须升版本号并保留旧包。唯一例外是用户明确要求“保持版本号合并发布”（D63 先例），此时必须在 HANDOFF 里写清楚。
7. 推送前先 `git fetch` + rebase，保留用户通过网页/桌面端做的修改；**绝不 force push**。
8. 临时文件放项目 `.tmp/`，软件与缓存优先 D 盘；不要用 C 盘临时目录；关机/重启/休眠必须用户明确同意。启动模拟器还要把 `USERPROFILE`、`LOCALAPPDATA`、TEMP 指向项目目录，否则新版 Emulator 会因写主机目录受限而退出。
9. 删除、覆盖、发布、推送、改共享配置等不可逆或对外可见的操作，先向用户确认；用户已明确授权的范围才可执行。D67 已获用户明确授权：完成多轮脱敏审查与模拟器运行自审后，将完整原创源码提交并推送到 `ZSOF-Rui/SuperReader`；不包含真实卡/证件数据、用户日志、密钥、keystore、代理凭据、第三方 APK/PDF 与第三方角色素材。

## 2. 当前状态（2026-12-08）

### 2.1 版本矩阵

| flavor | 包名 | 版本 | 公开分发 |
| --- | --- | --- | --- |
| official | `com.superreader.app` | 2.0.4 (24) | 是 |
| preview | `com.superreader.app.preview` | 2.0.4-preview1 (44) | 是（预览） |
| dev | `com.superreader.app.dev` | 2.0.4-dev1 (48) | 否 |
| lab | `com.superreader.app.lab` | 0.1.0-lab15 (9015) | **绝不** |

- 最新正式包：`dist/SuperReader-2.0.4.apk`，13,820,470 字节，SHA-256 `a7b15208e585aa38ca0655bf4afb94243be53d2762d88146606f28f9657f52dc`
- 最新预览包：`dist/SuperReader-2.0.4-preview1.apk`，13,820,486 字节，SHA-256 `db22270f84015bb9a9f897bbb145f52e2bd8e48dfc2a8f1c5cfa769c9a7c5cd5`
- 最新开发包：`dist/SuperReader-2.0.4-dev1.apk`，13,820,486 字节，SHA-256 `40cdd41f4c80a31f81fab49f1884b1a453848805acdeed8c216f23b43101186a`
- 最新实验室包：`dist/SuperReader-0.1.0-lab15.apk`，13,820,486 字节，SHA-256 `22e4d6b5024512e2b52a30336f766f17c006a90dbacd6dbdb2761f4002c4e350`
- 四包 `BUILD_ID=20261222T152707Z`、`BUILD_TIME=1797953227924`，仍为 Android Debug 测试证书 `c5446d7d…`。
- 上一版 2.0.0 正式包仍在 `dist/`，SHA-256 `46977fc1…`，不得覆盖。

### 2.2 本轮修复（D67，2026-12-22 深夜）

针对用户第三组反馈：

- 首页多应用号码：结果页顶部新增 `TransitAppNumbersPanel`“应用卡号”面板，主应用号码与副应用号码都直接显示；不再只放在“卡片信息”字段里。
- 八达通真实卡号：纠正上一轮把 `FeliCa IDm` 当八达通号码的口径。八达通卡面 8/9 位卡号与 IDm 不同，卡内免密公开余额块不包含卡面卡号，官方 OCAP 查询需要联网。保持离线只读，`OctopusCardNumber` + `OctopusNumberStore` 支持在结果页补录卡面卡号，仅保存本机并按 IDm 关联，之后作为“八达通卡号”显示；界面把 IDm 明确标注为芯片识别码。
- 启动与首连：移除 `ReaderViewModel.init` 中对大型 BIN 表的启动预热；`CardReader`/`EmvReader` 改为 `bankBinsProvider`，只有真正读到银行卡应用与卡号时才加载 BIN 表。交通卡路径不再触发 BIN 解析；命中已有交通应用后跳过旧澳门通 AMTJAVACARD 回退探测。保留站点表预热、连续空白记录停止、ISO-DEP 1.5 秒超时、命中后跳过无关私有/海外探测、600ms 回调冷却。
- 开源与脱敏：公开仓库纳入受控源码/文档/站点（Android、Windows、iOS、测试、promo、docs）；真实 UID（`<已脱敏 UID>` 等）与真实交通联合卡号（北京/八达通全国通测试夹具）替换为合成数据；文档中本机路径、真实 UID 与厂商块已脱敏；不公开 `dist/`、`.tools/`、`.gradle*`、日志、keystore、真实卡/证件数据、第三方 APK/PDF 与 `04-deepseek` 第三方角色素材。
- GitHub Actions：CI 增加 lab 单测；Pages 部署前通过 GitHub API 清理同一 run 的旧 `github-pages` artifact，修复重跑时重复 artifact 失败；公开仓库只保留 CI + Pages 工作流，不引入依赖私有签名 secret 的 tag 发布工作流；另移除依赖上游已删除 `tools` 包的 `android-actions/setup-android@v3`，改用 runner 自带 SDK 的 sdkmanager 安装 platform 35/build-tools 35；同步更新 UpdateCheckerTest 的 2.0.4 清单断言，并在公开 CI 没有 dist/qsite 时回退同源站内清单。
- 验证：四个 flavor 各 **324 项 JVM 单测 / 0 失败 / 0 错误**；四包 clean 构建，ZIP 138=138、zipalign、apksigner 通过（Android Debug 测试证书 `c5446d7d…`）。用 SDK 自带 AVD `superreader`（重定向 `USERPROFILE`/`LOCALAPPDATA`/TEMP 到项目目录）安装并启动 2.0.4，首页 UI 层级与截图自审通过，无应用崩溃；模拟器无 NFC，不替代真卡验证。

### 2.2.1 上一轮修复（D66，2026-12-22 晚）

针对用户第二组真机体验反馈：

- 多标卡应用号码：新增 `TransitChannelFields`，在合并的交通卡字段中按应用列出各自号码标签（如“八达通 · FeliCa IDm”“澳门通 · 卡号”），同时接入 `CardReader` 多通道合并与 `PairedCardMerger`。
- 首次贴卡速度：`ReaderViewModel` 启动时后台预热站点/BIN 表；`TUnionReader`/`CityUnionReader` 连续两条空白记录即停止；`CardReader` 命中交通或银行卡后跳过无关私有 DF/Calypso/海外 AID 探测；`IsoDepTransport` 单次超时由 3 秒缩至 1.5 秒。
- 防重复回调：新增 `TagDiscoveryGate`（同一标签 600ms 冷却），`MainActivity` 读卡期间忽略重复回调、双标卡二次 NFC-F 轮询时放行；`ReaderViewModel` 返回首页/结果页清理八达通等待任务。
- 非交联消费：澳门通零售记录显示商户终端并归类零售，T-money 显示商户/终端、Suica 商户/物贩、悠游卡商户位置码/机器、PBOC 日志商户名优先显示；`transactionRoute` 修复副标题被摘要吞掉的问题。
- 地铁/公交显示：`mergeTrips` 在站点未解析时仍保留“进站 → 出站”；交易摘要识别“卡内线路码 N”与“线路/站点码”；核对随包站点表 26,473 行，上游 34 TU/5 CU 城市数据与上海、大连、太原公交表已导入。

四个 flavor 各 **320 项单元测试 / 0 失败 / 0 错误**。公开仓库 `f3ff17b` 已推送，GitHub Pages 经 workflow_dispatch 重新部署成功；Qoder 镜像站仍停在 2.0.1，待 Qoder 端发布。本轮改动尚待用户用 2.0.3 新包真机复测。

### 2.2.2 上一轮修复（D65，2026-12-22）

依据用户 2026-12-18 的五份 lab11 真卡日志完成代码修复：

- 中信 AMEX 人民币借记卡：`CardReader.paymentVariantGroupKey()` 在 AMEX 下按发卡行 + 归一化卡种合并境内/境外两套 AID，即使 PAN 不同也只展示一个变体。
- 北京Pass：`TUnionReader` 识别 `MOT_T_CASH` 为“交联拓展钱包”，单独列出 EC 钱包并更新主身份字段；北京互通卡复合卡标题显示“北京Pass（北京互通卡）”，发卡机构标识改取 4 字节。`ReadSession.addWallet` 去重加入标签与币种，避免同余额的 EP/EC 钱包被吞。
- 八达通全国通：`card_names.csv` 将 31048500 映射为“八达通 · 全国通卡”；`PairedCardMerger` + `ReaderViewModel`/`MainActivity` 在读取交通联合后自动切到仅 NFC-F 轮询再读 FeliCa 八达通，15 秒无应答则保留交通联合结果并提示；合并两套钱包。
- 悠游卡/MIFARE Classic：补充 MAD 公开 Key B `89ECA97F8C2A`；EasyCard/GlobalClassic/CampusClassic/LabProbe 在认证通过但读块失败时尝试 Key A/Key B 两侧，并以实际读到 16 字节块为准；`MifareClassicTransport` 把 2 字节 `10 B2` 当读取失败。仍只用公开/出厂默认与用户导入密钥，不破解。
- 数字人民币硬钱包：邮储日志所有公开 AID 返回 `6A82`，本轮不添加猜测性 AID 或专有协议。

四个 flavor 各 **310 项单元测试 / 0 失败 / 0 错误**；四包构建指纹见上，ZIP 138=138、zipalign、apksigner（同一 Debug 测试证书）与站点/镜像检查均通过。**上述真卡问题尚未由用户在真机上复测**，下一轮请用 2.0.2 系列新包逐张验证；D64 的港澳通行证 BAC 修复也仍待真卡复测。

### 2.3 分发渠道

| 渠道 | 地址 | 说明 |
| --- | --- | --- |
| 官网（GitHub Pages） | https://superreader.828696.xyz | 仓库 `site/`，push 到公开仓库即自动部署 |
| 公开仓库 | https://github.com/ZSOF-Rui/SuperReader | D67 起含完整原创源码、测试、公开数据、站点与文档 |
| GitHub Release | `v2.0.4`（latest）、`v2.0.4-preview1`（prerelease）；历史保留 `v2.0.3` 等 | APK + `SHA256SUMS`，发布后四路复核 |
| Qoder 镜像站 | https://superreader-update-ch09cuq83vg.qoder.website | 由 Qoder Sites 从 `dist/qsite` 发布 |

更新清单：`site/data/releases.json`（LF）与 `dist/qsite/data/releases.json`（CRLF），两份内容等价，`stable`/`preview` 各带 latest + history；官网与镜像页面读取同一份字段。

## 3. 仓库结构

```
app/                         Android 主工程（Kotlin + Compose Material3）
  src/main/java/com/superreader/app/
    protocol/                ISO7816/TLV、PBOC/EMV、T-Union、FeliCa、MIFARE、
                             全球卡目录、eMRTD（BAC/DG2）、实验室探测
    data/                    BIN 库、卡种目录、城市线路、账本与备注、密钥库
    ui/                      Compose 页面、主题、组件、ViewModel
    bridge/                  dev/preview 的手机读卡桥接
  src/test/                  JVM 单元测试（四 flavor 共用）
  src/experimental/assets/   实验卡/证件的共享资源
site/                        官网静态站（含 downloads/ 与 data/releases.json）
dist/                        本机构建产物与 qsite/ 镜像目录（不进公开源码仓库）
scripts/                     check-site.mjs、check-qsite.mjs、start-emulator.cmd
windows/                     Windows PC/SC 桌面版（可选）
ios/                         iOS CoreNFC 首切片（未编译、未真机）
docs/                        模拟器、平台可行性、历史交接材料
HANDOFF.md                   权威历史：D1–D64、发布记录、反转决策、排错
AI_HANDOFF.md                较早一次会话的交接（仅作历史参考，勿当现状）
SKILLS-AGENTS-HANDOFF.md     Skill/Agent 盘点（含 DSH 章节）
README.md                    构建入口与版本边界
```

## 4. 构建与测试

环境（本机已就绪）：

- JDK 17：`.tools/jdk17`
- Android SDK 35 / build-tools 35.0.0：`.tools/android-sdk`
- Gradle 8.9：`.tools/gradle-8.9`（也可用 wrapper）
- `GRADLE_USER_HOME=<PROJECT_ROOT>/.gradle-home`，构建加 `--offline`

```bash
export JAVA_HOME="$PWD/.tools/jdk17"
export PATH="$JAVA_HOME/bin:$PATH"
export GRADLE_USER_HOME="$PWD/.gradle-home"

# 四个 flavor 单测（当前各 324 项）
./gradlew :app:testOfficialDebugUnitTest :app:testPreviewDebugUnitTest \
          :app:testDevDebugUnitTest :app:testLabDebugUnitTest --offline

# 构建（发布用 debug 构建，签名即 Android Debug 测试证书）
./gradlew :app:clean
./gradlew :app:assembleOfficialDebug :app:assemblePreviewDebug \
          :app:assembleDevDebug :app:assembleLabDebug --offline
```

- 产物在 `app/build/outputs/apk/<flavor>/debug/`，复制到 `dist/` 时按 `SuperReader-<version>.apk` 命名。
- 先 `:app:clean` 再打包，避免增量 ZIP 空洞；出包后核对 ZIP 的 local header 数 = central entry 数（历史上有 148 ≠ 138 的脏包）。
- 校验：`aapt dump badging` 核对包名/版本；`zipalign -c 4`；`apksigner verify`（证书 `c5446d7d…`）。
- 站点检查：`node scripts/check-site.mjs`；镜像检查：`node scripts/check-qsite.mjs`（会校验 APK 存在、大小、ZIP 头、SHA-256，并拒绝 stale 文件）。
- Windows 版：`powershell -ExecutionPolicy Bypass -File windows/build.ps1`；iOS 需要 macOS/Xcode，当前未编译。

## 5. 发布流程（四渠道）

沿用 D60/D64 的固定顺序：

1. **改代码 + 补测试**：先写失败用例，再修；四 flavor 测试全绿。
2. **升版本**：`app/build.gradle` 四个 flavor 全部提升；`versionCode` 单调递增（lab 使用 9xxx 段）。
3. **构建与校验**：clean → 四包 → badging/zipalign/apksigner → DEX 关键字符串确认。
4. **更新站点与镜像**：`site/downloads/`、`dist/qsite/downloads/` 放入新 APK；改写两份 `releases.json`（latest + history，`updatedAt`/`buildId`/`builtAt`）；`site/index.html` 更新版本、哈希、说明；跑两个检查脚本。
5. **公开仓库（分发仓库）**：把 `site/` 与 README/CHANGELOG/docs 同步到 `ZSOF-Rui/SuperReader`。注意：该仓库 blob 是 CRLF，本地写 LF 会造成整文件 diff；提交前统一转 CRLF。push 前 fetch/rebase，不 force。
6. **GitHub Release**：用本机构建的 APK 通过 REST API 创建/更新 `v<version>` 与 `v<version>-previewN`，上传 APK + `SHA256SUMS`；`make_latest` 用字符串 `"true"`/`"false"`；上传前先查 release 是否已存在。GitHub 走代理 `127.0.0.1:7890`。
7. **Qoder 镜像站（DSH 不能独立完成）**：在 Qoder Desktop 用 Sites MCP 发布 `dist/qsite`（描述文件 `.卡阅更新镜像.qoder.site`，`webDirectory: "dist/qsite"`，新 actionId，保留 projectId/siteId），确认 `published: true`。DSH 只负责准备好 `dist/qsite`，并由用户或 Qoder 会话执行发布。
8. **四路复核**：官网、GitHub raw、Release 资产、镜像站分别下载正式与预览 APK，核对字节数与 SHA-256；核对三份清单版本一致；确认 `GET /releases/latest` 指向新正式版。
9. **回写 HANDOFF**：新增 Dxx 记录（触发、修复、测试、构建指纹、站点、发布 ID、复核、边界），并更新 README 版本表。

## 6. 文档与 Skill 地图（DSH 视角）

- 项目根 `AGENTS.md`：本文件，DSH 自动加载。
- `HANDOFF.md`：先读第 0 节“构建指纹/现状”，再按需检索 D 编号；末尾有反转决策与排错。
- `SKILLS-AGENTS-HANDOFF.md`：第 10 节是 DSH 交接（路径、skill 对齐、agent 模式、能力缺口）。
- DSH skills 位于 `~/.dsh/skills`（实体 `<LOCAL_SKILLS>`），每个目录一个 `SKILL.md`。

SuperReader 常用能力与 DSH 对应：

| 任务 | 建议 Skill |
| --- | --- |
| 读卡协议逆向 / APDU 顺序 / 厂商块 | `reverse-engineer-anything` |
| 读卡器重构、模块拆分 | `codebase-design` → `tdd` |
| 修 bug 先写测试 | `tdd` |
| 官网/镜像站 UI 验收 | `agent-browser`（DSH 无 chrome-devtools MCP） |
| 宣传片/剪辑/字幕 | `remotion-best-practices`、`ffmpeg`、`video-edit` |
| 海报/架构图 | `poster-designer` / `diagram-design` / `drawio` |
| 文档/表格/PPT | `docx`、`xlsx`、`pptx` |
| 方案压力测试 | `grilling` |

已知缺口：DSH 没有 Qoder Sites MCP（镜像发布）、Qoder Collaboration CLI、chrome-devtools MCP、Mobile Use（模拟器操作）与 Office MCP 插件；这些环节需要 Qoder 或等价工具补位。

## 7. 当前待办与未验证事项

- **本轮体验反馈（D67）**：应用卡号首页面板、八达通真实卡面号码本机补录/IDm 区分、BIN 延迟加载与首连精简已完成代码、测试、构建和模拟器首页冒烟；待用户用 2.0.4 新包在真机/真卡上复测。D66/D65 修复仍待真卡复测；Qoder 镜像站需在 Qoder Desktop 发布 `dist/qsite`。
- **港澳通行证**：D64 的 BAC 回退尚未真卡复测，等用户用 2.0.2 正式版确认。
- 六张实验卡、全球卡种目录、两项实验证件（回乡证/台胞证）与 2.0.0 账本跨 30 条，均待真卡逐项验证。
- 键盘弹起后的 `imePadding`、系统长截图画质未在模拟器完成验证。
- iOS 端未编译、未真机；Windows 桌面版桥接未真机验收。
- 生产签名与上架材料未做；当前只适合自用/侧载。
- Qoder 镜像站之外的三个渠道 DSH 可维护；镜像站发布需 Qoder。

## 8. 接手第一步

1. 读本文件与 `HANDOFF.md` 第 0 节，确认版本口径与只读边界。
2. 跑一次四 flavor 单测，确认环境可用（324 项 × 4）。
3. 不要擅自猜测用户真卡结论；用户已明确委托并给出验收与推送范围时直接执行、自审并回报，未明确的对外操作再确认。
4. 任何真卡结论交给用户验证；不要用模拟器或测试替用户下结论。
