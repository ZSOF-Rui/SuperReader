# 卡阅 / SuperReader 交接文档

> 本文件是下一位接手者的入口。仓库没有 `AGENTS.md`、`QODER.md` 或独立 ADR；本文第 2 部分代行决策记录。文档描述的是当前工作区，不是某个 git 提交。
>
> **2026-12-23 当前增量（D69）**：交通卡六类修复已提交并经 GitHub Actions 自动发布 2.0.6 / 2.0.6-preview1（源码提交 `d39870e`，run `51259435611` 四 job 成功，自动提交 `be76330`；Release ids `494080839` / `494080893`）。涵盖 IIN 天津与县级发卡地、天府通本地钱包与 DF 1002 次卡、岭南通 PAY.APPY/PAY.TICL 本地钱包、CityUnion 余额与 0x06/0x19/0x10/0x18/0x1A 流水、TU+CU 双表卡保留、地铁进出站配对与公交实际用卡城市。真实卡片效果待用户逐张复测。
>
> 2026-11-01 的自定义卡名称改动（D40）有独立的增量交接：[AI_HANDOFF.md](AI_HANDOFF.md)，内含精确代码行号、截图材料、证据边界与 1.7.1/preview3/dev3 发布记录。最新的 D41（地方交通卡）、D42（ICOCA/PASMO、NETS FlashPay、源数据卡）、D43（Metrodroid Calypso、NFSee 中国卡/通用标签）、D44（全球 DESFire / FeliCa / MIFARE Classic / Ultralight 卡种识别）、D45（SAK 0x28 双接口校园卡 / MIFARE 兼容区）、D46（按 AN10787 修正 MAD 解析、GPB 与厂商块校验）与 D47（独立包名的卡阅实验室版，只用于本人卡的越界诊断与一次性写入恢复测试）目前只记录在本文；official 1.7.2 (17) 与 preview7 (31) 已于 2026-11-02 发布到官网、公开仓库、GitHub Release 与镜像站（D48），dev7 与 lab2 仍未发布；D41–D44 只完成代码、JVM 测试与本地构建，未真卡验收；D45/D46 已用 dev7 在福师大卡（UID `<已脱敏 UID>`）上验证 MIFARE 兼容区读取与诊断字段；D47 已完成同一张卡的 lab 真机探测，确认其 MIFARE 兼容区为出厂空白、CPU 侧只有空 PSE；lab1 报告因剪贴板复制被截断，lab2 因此增加系统文件选择器导出完整 TXT；2026-11-02 13:31 的完整导出已包含扇区 0–15、读取统计、写入测试与固定尾行，写入测试在扇区 1 块 4 通过并恢复原值。先读 D40–D60 处理当前任务，再回到本文查全量历史。**最新一轮**：D49（版本晋升与启动自动检查更新）、D50（本机导入 MIFARE 密钥、实验室交通卡深读、线路/站点解析修复）、D51（站点表城市名串城修正）、D52（跨城乘车按乘车城市匹配 + 分城市取位规则）都是本地完成，D53（2026-11-05）把 official 1.8.0 (18) 与 preview 1.9.0-preview4 (37) 发布到官网、公开仓库 + GitHub Release 与镜像站，仍沿用同一张测试签名；D54（2026-11-05）只动实验室版，把密钥库/读卡/数据收进二级菜单，并补上实验室报告里的线路/站点取位诊断与 MAD/厂商块字段，出 lab7 (9007) 后仍未发布。D55（2026-11-05）补常州地铁“终端号 5-8 位”取位、把换乘/免费换乘扩展到同交通方式并在记录上标出异地用卡，同时恢复实验室设置页的密钥库入口，出 preview5 (38)、dev12 (40)、lab8 (9008)。dev12 (40)、preview5 (38) 与 lab8 (9008) 只在 `dist/`，不发布。D56（2026-11-05）把换乘/异地用卡推断与密钥库同步到全部四个 flavor（异地标记扩大到出租与小额消费，正式版 1.9.0 起可用本机 MIFARE 密钥库），出 official 1.9.0 (19)、preview6 (39)、dev13 (41)、lab9 (9009)，并把 official 与 preview6 全链发布到官网、公开仓库 + Release 与镜像站；dev13 与 lab9 仍只在 `dist/`。D57（2026-11-05）补上同版本新构建识别与启动检查结果提示，四个 flavor 版本号不变重建，并把 official 与 preview6 同版本重发到官网、公开仓库 + Release 与镜像站；dev13 与 lab9 仍只在 `dist/`，lab 不发布。D58（2026-11-06）把正式版升到 2.0.0 (20)，新增本机交易账本与交易备注：读卡后按卡合并新交易，单卡最多 400 条，卡内只留 30 条也能累计历史，较早记录标「本机留存」，备注最多 120 字且只存本机；出 official 2.0.0 (20)、preview 2.0.0-preview1 (40)、dev 2.0.0-dev14 (42)、lab 0.1.0-lab10 (9010)，并把 official 与 preview1 全链发布到官网、公开仓库 + Release 与镜像站；dev14 与 lab10 仍只在 `dist/`，lab 不发布。D59（2026-11-06）按用户提供的 lab10 诊断修正公交线路码显示（0x1E 第 10–11 字节是十六进制线路号，公交记录折成十进制，地铁保留原打包码），并把 SFI 0x16 持卡人基本信息（姓名/证件号）仅在开发版与实验室版读取、界面脱敏、实验室报告同步解释；出 dev 2.0.0-dev15 (43) 与 lab 0.1.0-lab11 (9011)，两包只在 `dist/`，**本轮仅用于本机验证，不分发外传**，站点、镜像、更新清单与 Release 均未改。D60（2026-11-06）按用户要求把线路号修复保留版本号全量重发：official 仍为 2.0.0 (20)、preview 仍为 2.0.0-preview1 (40)，重建后同步官网、公开仓库 + Release、镜像站与更新清单，并在官网首页右上角新增「网页 NFC」入口（镜像站同步该页）；dev15 与 lab11 不重建、不发布。D41–D60 的卡种、证件、密钥导入、线路/站点解析、交易标记、账本跨 30 条与 0x16 持卡人信息能力仍未真卡验收（账本合并目前只有 JVM 测试与模拟器演示数据；0x16 未在任何真卡上读到过）。

## 0. 必读信息

| 项目 | 内容 |
| --- | --- |
| 交接日期 | 2026-11-06 |
| 移交方 | Qoder AI（2026-10-28 至 2026-11-02 会话） |
| 接手方 | 下一个 AI 实例 |
| 系统版本 | **2026-11-06 D60 当前**：正式版 卡阅 2.0.0 (20)，包名 `com.superreader.app`；预览版 2.0.0-preview1 (40)，包名 `com.superreader.app.preview`；开发版 2.0.0-dev15 (43)，包名 `com.superreader.app.dev`；实验室版卡阅实验室 0.1.0-lab11 (9011)，包名 `com.superreader.app.lab`。四个包可同时安装，历史/卡包/设置互不共享。实验室版是用户授权的一次性例外：可读 MIFARE 尾块、全量探测 AID/文件树，并可选对空白块做写入-校验-恢复测试；不进入官网、镜像、更新清单或 Release，正式/预览/开发三包仍保持只读。正式版自 1.8.0 起承接此前只在预览版的能力：163 家银行、1,215 个号段的产品名与卡等级、全球 6 位 BIN 兜底、四套配色（8 组明暗）与回乡证/台胞证两项实验证件，并保留六张实验卡、三家银行产品名与合并后的「支持与隐私」；四个 flavor 都可导入本机 MIFARE Classic 密钥（最多 32 把，只存本机 JSON、掩码显示，不做字典爆破）；预览版与开发版另有手机读卡桥接（只监听本机局域网、只传脱敏诊断文本）与开发设置项；开发版与预览版同源，实验室版另有深度探测与写入-校验-恢复测试。三个 flavor 都支持 SAK 0x28 双接口 CPU 卡的 MIFARE 兼容区回退读取（新增实验路径，只读公开扇区）；D46 按 NXP AN10787 修正 MAD 目录/CRC/GPB 解析，并展示厂商块 BCC/SAK/ATQA，只增诊断字段，不改变只读边界。正式/预览/开发三 flavor 均声明 `NFC` + `INTERNET`；`INTERNET` 用于启动后与手动检查更新，预览版与开发版另用于局域网桥接；实验室版声明相同权限，按预览通道检查更新但不启用桥接。**D53 已把 official 1.8.0 (18) 与 preview 1.9.0-preview4 (37) 全链发布**：官网（Pages 提交 `f55063d`）、公开仓库 `site/downloads/` + Release、qsite 镜像站三处的清单与 APK 哈希已逐一体下载复核一致；dev 1.9.0-dev11 (39) 与 lab 0.1.0-lab6 (9006) 只在本机 `dist/`，不发布（D55 后预览版、开发版与实验室版分别升到 1.9.0-preview5 (38)、1.9.0-dev12 (40)、0.1.0-lab8 (9008)，均未发布）。四个包仍是同一张测试（debug）签名证书，1.7.2 / preview7 用户可直接覆盖安装；仍未配置 release 签名、未上架商店（N3 继续有效）。D49 的 1.8.0 (18) 与 1.9.0-preview1 (32) 构建从未对外分发，已移入 `dist/legacy/` 并从清单历史剔除。lab 是独立实验室包，未发布、不可分发（见 D47/D49）；lab2 的完整 TXT 导出与一次性写入恢复测试已于 2026-11-02 在福师大卡上真机验证（扇区 1 块 4 写入校验通过并恢复原值）。**D54（2026-11-05）**：实验室版升到 0.1.0-lab7 (9007)，界面改为密钥库/读卡/数据二级菜单，报告新增线路/站点取位诊断与 MAD/厂商块字段；仍只在本机 `dist/`，未发布。**D55（2026-11-05）**：常州地铁按终端号 5-8 位取站点码；换乘/免费换乘扩展到同交通方式，并新增“异地用卡”推断；恢复实验室设置页的密钥库入口；出 preview5 (38)、dev12 (40)、lab8 (9008)，仍只在本机 `dist/`，未发布。**D56（2026-11-05）**：换乘/异地用卡推断与密钥库同步到四个 flavor（异地标记同时覆盖出租与小额消费；正式版 1.9.0 起也有本机 MIFARE 密钥库）；出 official 1.9.0 (19)、preview6 (39)、dev13 (41)、lab9 (9009)；official 与 preview6 已全链发布到官网、公开仓库 + GitHub Release 与镜像站；dev13 与 lab9 只在 `dist/`，不发布。**D57（2026-11-05）**：补上同版本新构建识别与启动检查结果提示，四个 flavor 版本号不变重建，并把 official 1.9.0 与 preview6 同版本重发到官网、公开仓库 + Release 与镜像站；dev13 与 lab9 仍只在 `dist/`。**D58（2026-11-06）**：正式版升到 2.0.0 (20)，新增本机交易账本与交易备注——读卡后按卡合并新交易、单卡最多 400 条、指纹去重、较早记录标「本机留存」、备注 120 字只存本机、设置可查看与一键清空；账本对演示数据、证件与源数据卡不生效；三个公开 flavor 仍全程只读。出 official 2.0.0 (20)、preview 2.0.0-preview1 (40)、dev 2.0.0-dev14 (42)、lab 0.1.0-lab10 (9010)；official 与 preview1 已全链发布到官网、公开仓库 + GitHub Release 与镜像站；dev14 与 lab10 只在 `dist/`，不发布；**D59（2026-11-06）**：公交线路码改为十进制显示、地铁保留原打包码，SFI 0x16 持卡人信息只在开发版/实验室版读取并在界面脱敏；出 dev15 (43) 与 lab11 (9011)，两包只在 `dist/`，仅用于本机验证、不分发外传。**D60（2026-11-06）**：线路号修复保留版本号全量重发，official 2.0.0 (20) 与 preview 2.0.0-preview1 (40) 重建并同步官网、公开仓库 + Release、镜像站与更新清单，官网首页右上角新增「网页 NFC」入口；dev15/lab11 不重建、不发布 |
| 代码基线 | 本地 git 仓库 `main` 基线提交 `19ee6cc`（无 remote），当前版本晋升、三路更新检查、D41–D59 源码与文档改动**尚未提交**（含未跟踪的 `GlobalCardCatalog.kt`、`CampusClassicReader.kt`、`GlobalClassicReader.kt`、`LabProbe.kt`、`LabScreen.kt`、`LabProbeTest.kt`、`TUnionCardholder.kt`、`TUnionCardholderTest.kt`、`TransactionLedgerStore.kt`、`TransactionLedgerStoreTest.kt` 与对应测试）。公开仓库 `ZSOF-Rui/SuperReader` 最新提交 `66fcefa`（D58 发布 2.0.0 与 2.0.0-preview1：同步站点、清单、CHANGELOG、README/SECURITY/docs 与两个 APK，fast-forward 推送，无强推；前一提交 `748f76a` 补充“同版本新构建识别从本构建起生效”的站点说明，再前一提交 `07779c5` 为站点提示文案补充，`24099a0` 为 D57 同版本重发 1.9.0 与 1.9.0-preview6、修复启动更新提示并同步站点与安装包；三者均 fast-forward 推送，无强推）；再前一提交 `0078b18`（D56 发布 1.9.0 与 1.9.0-preview6：同步站点、清单、校验值、README/CHANGELOG/docs 与两个 APK）；再前一提交 `f55063d`（发布 1.8.0 与 1.9.0-preview4）；上一提交 `e005814`（发布 1.7.2 与 1.8.0-preview7：全球公开卡种目录、ICOCA/PASMO、NETS FlashPay、MAD 解析修正与 MIFARE 兼容区回退，同步站点、清单、校验值、文档与 Release；此前 `3ed7cc8` 发布 1.7.1 与 1.8.0-preview3，`aa4ce4b` 发布 1.8.0-preview2，`c33c674` 发布 1.7.0 与 1.8.0-preview1，`2118ab7` 发布图文案改为正式表述、`ed58187` 加入官网二维码、`224cfd4` 加入发布宣传图、`2a786bf` 增加界面截图）；发布提交只含站点、文档、参考资料索引与安装包，不含核心源码。所谓“dev 分支”是 Gradle flavor，不是 git branch。D54 只改实验室相关源码、测试与 README/交接文档，主仓库仍无 remote、未提交、未推送；公开仓库只收站点/文档/安装包，实验室不发布，因此本轮没有 GitHub 推送。D55 只改共享交通解析/交易标记、实验室设置入口与版本号，主仓库仍未提交、未推送；本轮不涉及公开渠道，站点、镜像与 Release 均未改。D56 改共享交易标记、全部 flavor 的密钥加载/设置入口、站点/清单/README 与版本号，并重建四个 flavor；主仓库仍无 remote、未提交，公开仓库已 fast-forward 到 `0078b18`（只含站点、文档、CHANGELOG 与 official/preview 两个 APK，不含核心源码），dev13/lab9 未推送。D57 只改更新检查、启动提示、构建标识与文档，四个 flavor 版本号不变重建；公开仓库 fast-forward 到 `24099a0`（站点、清单、文档与两个 APK），随后 `07779c5` 与 `748f76a` 仅补充文案。D58 新增本机交易账本与交易备注，改共享结果页、账本存储、设置页与版本号，并重建四个 flavor；主仓库仍无 remote、未提交、未推送，公开仓库已 fast-forward 到 `66fcefa`（只含站点、文档、CHANGELOG 与 official/preview 两个 APK，不含核心源码），dev14/lab10 未推送。D59 只改共享交通线路码显示、0x16 解析/读取门禁、实验室诊断、测试与版本号，重建 dev15/lab11；主仓库仍无 remote、未提交、未推送，公开仓库与站点、镜像、Release 本轮均未改。D60 按用户要求在不改版本号的前提下重建 official/preview 以纳入 D59 线路码修复，并更新站点清单、首页 NFC 入口、镜像页与公开文档；主仓库仍无 remote、未提交、未推送，公开仓库已 fast-forward 到 `7ee2898`（只含站点、文档、CHANGELOG 与 official/preview 两个 APK，不含核心源码），dev15/lab11 未推送；镜像站 actionId `b871e9c5-5b36-4e49-9ff5-8a7501a68b42`，`published: true` |
| 技术栈 | Android / Kotlin / Jetpack Compose Material 3；compileSdk 35，minSdk 26，targetSdk 35；JDK 17；Gradle 8.9 离线 |
| 构建指纹 | **D60 发布构建（2026-11-06，当前线上）**：正式 `site/downloads/SuperReader-2.0.0.apk`（`dist/` 同名副本），13,771,270 字节，SHA-256 `4bc37d6abd1704faa645511c0f71da2dee38b9bdbe41bbe7d9c15c8aad792a06`；预览 `site/downloads/SuperReader-2.0.0-preview1.apk`（`dist/` 同名副本），13,771,290 字节，SHA-256 `68c31073f80acdd0a52e4c57e4eb2b5666bdac9435604f3f3c95667f7da73a9e`。`aapt dump badging` 为 `com.superreader.app` 2.0.0 (20) 与 `com.superreader.app.preview` 2.0.0-preview1 (40)，与 D58 同版本号但重新构建；两包 `zipalign -c 4` 通过、ZIP 各 138 条 central entry 且偏移连续，`BUILD_ID=20261106T141925Z`、`BUILD_TIME=1793974765142`，签名仍是 `C=US, O=Android, CN=Android Debug`（`c5446d7d…`），可覆盖 D58 包。DEX 含「卡内线路码」，但 official/preview 的 `readCardholder` 门禁为 false，不读 0x16。**D59 本地构建（2026-11-06，未发布）**：开发 `dist/SuperReader-2.0.0-dev15.apk`，13,771,294 字节，SHA-256 `dba04aa9b64625480b553ad834e0a0c365620e3ff5a1336aa3bf2d53a0dd0220`；实验室 `dist/SuperReader-0.1.0-lab11.apk`，13,771,298 字节，SHA-256 `443355e735acb09aa69fd49224678d49453bcd9982969d7f12c3ca07e8966f26`；`aapt dump badging` 为 `com.superreader.app.dev` 2.0.0-dev15 (43) 与 `com.superreader.app.lab` 0.1.0-lab11 (9011)，两包 `zipalign -c 4` 通过、签名仍为 `C=US, O=Android, CN=Android Debug`（`c5446d7d…`），`BUILD_ID=20261106T083442Z`；DEX 已确认「卡内线路码」「持卡人基本信息」「请勿导出分享」。**D58 历史构建（2026-11-06，已被 D60 同版本重发取代；dev14/lab10 已被 D59 取代）**：正式 `site/downloads/SuperReader-2.0.0.apk`（`dist/` 同名副本），13,771,270 字节，SHA-256 `0917c8f39158ab1134ff5ba2b4f67686b12d3ead3585261f39f18c8477b7b780`；预览 `site/downloads/SuperReader-2.0.0-preview1.apk`（`dist/` 同名副本），13,771,290 字节，SHA-256 `3bc0cd834a1ed08bd8857a18c2973af990f1350bf9a5f6469ccaacd01a152ac2`；开发 `dist/SuperReader-2.0.0-dev14.apk`，13,771,298 字节，SHA-256 `4739bd65b5619db07e46e3175721d47f648a7bfbafbdd3d6ce9cd6d82cb1d8b4`；实验室 `dist/SuperReader-0.1.0-lab10.apk`，13,771,298 字节，SHA-256 `50bf2b1f680283c1bb0af8e9e55e682881f6ff0839a910d5ccc10de3254c52e7`。`aapt dump badging` 分别为 `com.superreader.app` 2.0.0 (20)、`com.superreader.app.preview` 2.0.0-preview1 (40)、`com.superreader.app.dev` 2.0.0-dev14 (42)、`com.superreader.app.lab` 0.1.0-lab10 (9010)；四包 ZIP 均为 138 条 central entry，逐条按偏移连续（无增量空洞，签名块 4096 B 除外），签名仍是 `C=US, O=Android, CN=Android Debug`（`c5446d7d…`），可覆盖上一版；四个包均带 `BUILD_ID=20261105T172538Z`、`BUILD_TIME=1793899538401`。**D57 历史构建（2026-11-05 同版本重发，已被 D58 取代）**：正式 `site/downloads/SuperReader-1.9.0.apk`（`dist/` 同名副本），13,738,506 字节，SHA-256 `6e4fc3262c9e024a0c827f713e2f46d18d5535edec36a1801eb36ea0cfcb7fd1`；预览 `site/downloads/SuperReader-1.9.0-preview6.apk`（`dist/` 同名副本），13,738,522 字节，SHA-256 `7e8447a46104a996aab63865ce0943a5975f1f10eb042091a823624ee37a6d6b`；开发 `dist/SuperReader-1.9.0-dev13.apk`，13,738,530 字节，SHA-256 `034383d525f9ee1fbd192e0d18b3c7458656ce056e94bb097654e2eea0c37e78`；实验室 `dist/SuperReader-0.1.0-lab9.apk`，13,738,530 字节，SHA-256 `2a81e74b918c72a998b01e2d38fb1bc49820ad296a6f4b813139e3fc6c675b80`。`aapt dump badging` 分别为 `com.superreader.app` 1.9.0 (19)、`com.superreader.app.preview` 1.9.0-preview6 (39)、`com.superreader.app.dev` 1.9.0-dev13 (41)、`com.superreader.app.lab` 0.1.0-lab9 (9009)；四包 ZIP 均为 138 条 central entry（与 local header 相等），签名仍是 `C=US, O=Android, CN=Android Debug`（`c5446d7d…`），可覆盖上一版；四个包均带 `BUILD_ID=20261105T152020Z`。**D56 历史构建（2026-11-05，已被 D57 同版本重发取代）**：正式 13,738,506 字节 / SHA-256 `7d5ede1a02222694b40f62327862166378d75e60691ea21b9dd773278d311959`；预览 13,738,522 字节 / `41bf260e7db070573321c18cc82856936a4d406f23286cc77bb01a0cf1518571`；开发 13,738,530 字节 / `4f1c48af95332144a42ad453c4b658aad77e275bb298f879e0e2f7538161d283`；实验室 13,738,530 字节 / `70c7fce974ddc63a17ce9d2db1d8fe799f6f17975e481b225b9477958503f3da`。**D55 历史构建（2026-11-05）**：预览 `dist/SuperReader-1.9.0-preview5.apk`，13,738,522 字节，SHA-256 `38522848e99764c70ed7698a4cdf989e75c3023be2e158812422200b037881ae`；开发 `dist/SuperReader-1.9.0-dev12.apk`，13,738,530 字节，SHA-256 `680d41f99a135ec6edff633aa2e970b20c9b530981c2a479a02f403198929b86`；实验室 `dist/SuperReader-0.1.0-lab8.apk`，13,738,526 字节，SHA-256 `0cc6a3bc75beb76e62b2105dfad294dd93040d14f9c26e7981f67773233dd26a`。**D54 历史构建（2026-11-05）**：实验室包 `dist/SuperReader-0.1.0-lab7.apk`，13,738,522 字节，SHA-256 `1331f7769c4145c74c4056a8f6498b386009ad59b64b18779726b77b5620f27f`；`aapt dump badging` 为 `com.superreader.app.lab` 0.1.0-lab7 (9007)，同包名同签名，可直接覆盖 lab6（9006）。**D53 发布（2026-11-05，仍是当前线上版本）**：正式包 `site/downloads/SuperReader-1.8.0.apk`，13,689,346 字节，SHA-256 `36076eb99cb1cb15de22d43d6c2d7ddb8df478d4e5aaefd24af8760dd735e3e1`；预览包 `site/downloads/SuperReader-1.9.0-preview4.apk`，13,689,362 字节，SHA-256 `08da5f2158db83c0959c784fa85da150982000ea6ec5a01ee4c4c955fe52a6ae`；未发布的开发包 `dist/SuperReader-1.9.0-dev11.apk`，13,689,370 字节，SHA-256 `0703b77f4c29b879472215aec6b0da4923af0bdb42f90f3278772b5d958abb54`；未发布的实验室包 `dist/SuperReader-0.1.0-lab6.apk`，13,689,370 字节，SHA-256 `5d99f9e5e474dc336ed73d6f010403fe1661dc3e134bc2b98dba23ce89b6d59a`。四个 APK `apksigner verify --print-certs` 都是 `C=US, O=Android, CN=Android Debug`，证书 SHA-256 `c5446d7dc89f4f6474d5de9327a05f855861a62af57408d4d3a439da22ad73ac`，与 D48/D47/D46 各包同一张测试证书，可覆盖安装。**D48 发布（已被 D53 取代，仍在 `site/downloads/` 与公开仓库供回滚）**：正式包 `site/downloads/SuperReader-1.7.2.apk`，11,970,209 字节，SHA-256 `3a4fda823a07afec7103ec792895102bc4c6e0820706b4a711e0004763ffc14d`；预览包 `site/downloads/SuperReader-1.8.0-preview7.apk`，13,639,990 字节，SHA-256 `28ccd164c3cf248d6b9ae86a46055fcb61aaef67fd1f8c72ba5deaf21ff1707c`（镜像站与公开仓库同名副本一致）。**历史指纹**：正式包 `site/downloads/SuperReader-1.7.1.apk`，11,839,137 字节，SHA-256 `9b25e037360a8f0258901302e37c5b12db00861252324aa4b7b94018ca436269`；预览包 `site/downloads/SuperReader-1.8.0-preview3.apk`（镜像站与公开仓库同名副本一致），13,508,918 字节，SHA-256 `211e1fe26f2845a23f87466b2a69829cf1d7fc38e31f5bf2b0f8a355eb26d604`；开发包 `dist/SuperReader-1.9.0-dev3.apk`，13,508,922 字节，SHA-256 `d68f14cd2d0880c35a5c9dbec58aa6ae5f959253aba470c56815c25e200138c9`（与 `app/build/outputs/apk/dev/debug/app-dev-debug.apk` 同一文件）。**2026-11-02 D41/D42 历史未发布构建**：official `app-official-debug.apk` 12,110,920 B / SHA-256 `869f2f6906f316707009a00bd31d92c44fa45587b555966aa6c227adca01e35c`（1.7.1/16）；preview `app-preview-debug.apk` 13,525,302 B / SHA-256 `0f99e609c297766bd2264f7cc6977d9bbd74cdfe33b6a442484271483593c694`（1.8.0-preview4/28）；dev `app-dev-debug.apk` 13,525,306 B / SHA-256 `dee69047c671d53a4398b5e46548a9c4f5ad926c9afb09d0a73828e808c5544e`（1.9.0-dev4/30）。**D44 重建后（历史构建，未发布）**：official 12,112,108 B / SHA-256 `cc76dc618222ca359281ed5b4dcbd1ad4f3beee0b02011f6033c9d7e522c91d2`（1.7.1/16）；preview 13,590,838 B / `7361e7d84ee4688447ab3ebb7276b2797983b9e153cf6363b24973b02b187e95`（1.8.0-preview5/29）；dev 13,590,838 B / `ad1ec60b031b4f6c331373cf248866e8f74f6c7df31a6f9af899f0cf845acbcf`（1.9.0-dev5/31）。dev5 已复制为 `dist/SuperReader-1.9.0-dev5.apk`；preview5 仅在 `app/build/outputs/apk/`。**D45 校园卡/双接口卡适配后（历史构建，未发布）**：official 12,112,314 B / SHA-256 `05539295c90994590551c1a02c5e31e28d4e45089aa4098621759d6c96a98c69`（1.7.1/16）；preview 13,837,164 B / `aa48ce5c5c2b1d68a5580d16b5b9c8baa5405f24e073230cd67f5ffe48c34ea7`（1.8.0-preview6/30）；dev 13,837,156 B / `f0ecdba62d65957f6789cf4bd65319ac148ca0307038abf5184e4e469feb6fca`（1.9.0-dev6/32）。dev6 已复制为 `dist/SuperReader-1.9.0-dev6.apk`；preview6 仅在 `app/build/outputs/apk/`。这些 D45 新包未复制进 `site/downloads/`，已被 D46/D48 取代。**D46 MAD/GPB/BCC 修复后（历史构建；dev7 仍未发布）**：dev 13,607,222 B / SHA-256 `84a06336bf36104f4f1aaa19e8b005732ad629d6ae6bb878334834cadd6e7c21`（1.9.0-dev7/33），已复制为 `dist/SuperReader-1.9.0-dev7.apk`；**D46 同步重建**：official 11,970,209 B / SHA-256 `3a4fda823a07afec7103ec792895102bc4c6e0820706b4a711e0004763ffc14d`（1.7.2/17），preview7 13,639,990 B / SHA-256 `28ccd164c3cf248d6b9ae86a46055fcb61aaef67fd1f8c72ba5deaf21ff1707c`（1.8.0-preview7/31），均已复制到 `dist/SuperReader-1.7.2.apk`、`dist/SuperReader-1.8.0-preview7.apk`。**D47 实验室版（独立包名，未发布）**：lab1 真卡探测包 `dist/SuperReader-0.1.0-lab1.apk`，13,933,902 字节，SHA-256 `b2469a90da2b2405c5294d8c15a34c3af04a714e1183bce67ab8b37bc5c3e946`（0.1.0-lab1/1）；**lab2 增加报告导出**：`dist/SuperReader-0.1.0-lab2.apk`，13,639,990 字节，SHA-256 `8a70a31423e2dcecc7c51f5e955e177dbbdfee8b2ef58481c69bef3cd68c74cc`（0.1.0-lab2/2，与 `app/build/outputs/apk/lab/debug/app-lab-debug.apk` 同一文件）。D43 的构建指纹保留：official 12,111,080 B / `ec8b461ab079c1d624a2c439991b04ec126011e41533884e30286a8d9d228c1c`；preview 13,798,507 B / `f88a20ed3b65cabaa19226f9501041535cf3beb1212f21ca13d711a9faea4156`；dev4 13,799,188 B / `81ba11e1236d36fa7be8068326a2c9b42167d074889e9dae54288d931d24e709`（已按用户请求复制为 `dist/SuperReader-1.9.0-dev4.apk`）。2026-11-01 最终构建后，已用 `check-site.mjs` / `check-qsite.mjs` 校验站点与镜像哈希；当天 `site/data/releases.json` 与 `dist/qsite/data/releases.json` 字节一致，SHA-256 为 `8ea652218111847d49b78753c1dc281924495aba1746c820f546832a80a059e7`。同日通过本机代理 `127.0.0.1:7890` 实网复核官网、GitHub raw 与镜像站的清单和两个线上 APK，哈希一致。**2026-11-02 D48 发布**：official 1.7.2（11,970,209 B）与 preview7（13,639,990 B）已上站；`site/data/releases.json` 与 `dist/qsite/data/releases.json` 字节一致，SHA-256 `67c188d42742bf2158553d2d0002a44be27e89d5d9b341b97b253966d7f7d940`；公开仓库提交 `e005814`，Release `v1.7.2`（latest）与 `v1.8.0-preview7`（prerelease）各含 APK 与 `SHA256SUMS`；镜像站 actionId `16a8ab5c-78d2-464f-b489-828e5751c7bf`，发布后 `published: true`。GitHub Pages 与 site-check 工作流均针对 `e005814` 运行成功；raw.githubusercontent 复核清单字节一致、两个 APK 哈希一致。旧的 `v1.7.1` 与 `v1.8.0-preview3` 仍在，但 latest 已切到 v1.7.2；更新检查不依赖 Release。历史包 1.7.0、1.8.0-preview2、1.8.0-preview1、1.6.1、1.7.0-preview3、1.7.0-preview2、1.6.0、1.7.0-preview1、1.5.0 与 1.6.0-preview1 仍在 `site/downloads/`，用于回滚。**2026-11-05 D53 发布**：`site/data/releases.json` 与 `dist/qsite/data/releases.json` 仍是逐字节相同的同一份清单；GitHub Pages 与 site-check 两个工作流针对 `f55063d` 均 success；Release `v1.8.0`（id 435144399，latest，非 prerelease）与 `v1.9.0-preview4`（id 435144427，prerelease）各含 APK + `SHA256SUMS`（`<sha>两空格<文件名>\n`），`target_commitish: main`；官网、GitHub raw、Release 资产、qsite 镜像四处逐个下载复核，1.8.0 与 preview4 的字节数与 SHA-256 全部与清单一致。D49/D50 那次从未上站的构建（official 18 → `219326bd95ad12fc2b3b98c1c6fa3f6b7be987f4a304b58375024d76cd4d4218`、preview 1.9.0-preview1/32 → `2c1f8d63db6bf1fd6e07ac8776b866515c3aa0c2493edb90f44a77969ddb3aff`）已移出 `site/downloads/` 与 `dist/qsite/downloads/`，改名存放在 `dist/legacy/*-unpublished-20261103.apk`，不进清单历史 |
| 阅读顺序 | ① 本文档 → ② 规则文件：不存在 → ③ ADR：不存在，读本文第 2 部分 → ④ 按需读代码 → ⑤ Skill/Agent 清单：`SKILLS-AGENTS-HANDOFF.md` |

本文中的“已验证”只指代码、单元测试或本地构建层面的验证。真机结论以用户实际反馈为准；模拟器没有 NFC，演示卡不能代替真实卡片。

## 1. 项目快照

- 产品：只读的 Android NFC 读卡器，读取交通联合/城市一卡通、PBOC/EMV 银行卡、ICAO 电子护照与港澳台通行证；三个 flavor 都实验读取八达通、澳门通、悠游卡、T-money、Suica / PASMO / ICOCA、EZ-Link / NETS FlashPay、岭南通/深圳通/天府通/苏州通/北京一卡通/武汉通/苏州市民卡等地方交通卡，以及 Metrodroid 风格的 Calypso 公开文件（Navigo、Tisséo、Mobib 等，只读原文），并按 Metrodroid 公开标识识别全球 DESFire / FeliCa / MIFARE Classic / Ultralight 卡种（只读公开应用/文件/服务/块，见 D44）（预览版与开发版另有四套配色与回乡证/台胞证实验入口，开发版另含手机读卡桥接）。未识别出发行方应用的普通门禁、校园、会员、NTAG 卡只显示 UID、射频技术与可读 NDEF 源数据，不读取受保护扇区；实验路径还会识别清华校园卡扩展、二代身份证 GUID/管理号、MIFARE Ultralight/NTAG 公开存储区与 DESFire GetVersion，均不读取个人资料或受密钥保护的数据。读卡与解析全在本机；只有用户手动点“检查更新”时才通过 HTTPS 读取官网、GitHub 与镜像站的版本清单（见 D33、D34、D41–D44）。
- 现状：本地工作区为正式版 2.0.0 (20)、预览版 2.0.0-preview1 (40)、开发版 2.0.0-dev15 (43)、实验室版 0.1.0-lab11 (9011)（D49 晋升、D50 迭代、D51 站点表城市名修正、D52 跨城乘车解析修正、D53 出包并全链发布、D54 二级菜单与诊断增强、D55 常州取位与换乘/异地标记、D56 交易标记与密钥库同步到四个 flavor 并发布 official/preview、D57 同版本新构建识别与启动提示补全并同版本重发 official/preview、D58 本机交易账本与备注并发布 2.0.0/preview1、D59 公交线路码十进制与开发版/实验室 0x16 持卡人信息、D60 线路号修复保留版本号全量重发并新增网页 NFC 入口））；**线上官网、公开仓库 + Release 与镜像站已切到 2.0.0 (20) / 2.0.0-preview1 (40)**（D60 同版本重发，公开仓库快速推送；官网、GitHub raw、Release 资产与镜像站四处逐个下载复核哈希为 `4bc37d6a…` / `68c31073…`）；dev15 与 lab11 只在本机 `dist/`，不发布。D56 把换乘/免费换乘/异地用卡推断同步到全部交通卡记录（异地用卡同时覆盖出租与小额消费），并去掉正式版的密钥库开关限制，使 official 也能导入/使用本机 MIFARE Classic 密钥；四个 flavor 重新构建，official 与 preview6 全链发布。D57 补上启动检查的同版本新构建识别：清单新增 `buildId` / `builtAt`，`versionCode` 相同也能发现重新发布的包；同一构建只提示一次，首次启动已最新或查询失败会短暂提示一次结果；四个 flavor 版本号不变重建，official 与 preview6 同版本重发，dev13 与 lab9 仍只在 `dist/`。D41 给三个 flavor 增加地方交通卡私有 DF 探测（岭南通、深圳通、天府通、苏州通、北京一卡通，实验）；D42 增加 ICOCA / PASMO 品牌区分、NETS FlashPay 协议标签，以及未识别卡片的 UID/NDEF 源数据只读展示；D43 再补武汉通/苏州市民卡/北京根文件回退、清华校园卡扩展、二代身份证 GUID/管理号、Calypso 公开文件、MIFARE Ultralight/NTAG 公开存储区、DESFire GetVersion 与实验性 NfcV 源数据；D44 新增全球卡种目录（21 个 DESFire、8 个 FeliCa、5 个 MIFARE Classic、8 个 Ultralight 条目）、4 个内置公开 MIFARE Classic 密钥与 DESFire / FeliCa / Classic 三个只读识别器，并扩展 Ultralight 识别；Calypso 目录补 TaM Montpellier；D45 在 ISO-DEP 全部失败后回退读取 SAK 0x28 双接口卡的 MIFARE 兼容区公开扇区、厂商块与 MAD，并让普通 MIFARE 门禁/校园卡也走同一读取器（见 D41–D45）；D46 按 NXP AN10787 重写 MAD 解析（CRC-8、发行方扇区、特殊管理码），读取扇区 0 块 3 的 GPB，并校验/展示厂商块 BCC、SAK 与 ATQA，只增诊断字段，不改变只读边界（见 D46）。D47 另出独立包名 `com.superreader.app.lab` 的实验室版（0.1.0-lab2/2，应用名“卡阅实验室”）：可读 MIFARE 尾块、枚举 ATS/全量公开 AID/文件树，并可在用户勾选后对“扇区 ≥1、非尾块、全零、由全 F/全零出厂默认密钥打开”的块做一次性写入-校验-恢复测试；报告可经系统文件选择器导出完整 TXT，避免剪贴板截断；实验室版按预览通道检查更新、不启用手机桥接，只用于用户本人的卡；lab1 已在真机对福师大双接口卡（UID `<已脱敏 UID>`）完成首次探测，确认 MIFARE 兼容区为出厂空白、CPU 侧只有空 PSE（lab1 报告仅到扇区 7；lab2 的完整 TXT 导出与写入恢复测试已在真机验证），未发布；正式/预览/开发三包的行为仍是只读（实验室代码随主源码编译，但所有入口由 `BuildConfig.LAB` 拦截）。正式版自 1.8.0 起承接 163 家银行产品名与卡等级、全球 6 位 BIN 兜底（精选表优先）、四套配色（8 组）与回乡证（CR 机读码）/台胞证（CT 机读码）两项实验证件入口，并保留六张实验卡、三家银行产品名、东莞银行（国际）/ 中信银行（国际）万事达卡与中信/广发/平安美国运通卡的发卡行修正，银行卡结果标题显示“发卡行 · 卡产品名 · 卡等级”（有数据时）；四个 flavor 都可导入本机 MIFARE Classic 密钥（最多 32 把、掩码显示、不做字典爆破）；预览版与开发版另有手机读卡桥接与开发设置项；开发版与预览版同源；三个 flavor 的结果页都把保存时的自定义卡名称显示为主标题、原卡片名作为副标题，卡包重命名当前卡后立即同步（见 D35、D37、D38、D39、D40、D50）。同卡号同网络的多个支付应用合并为一个变体，避免中信 Amex 出现“储蓄卡/借记卡”两条。设置页把原“支持的卡片与限制”和“隐私与数据”合并为“支持与隐私”，媒体、证件入口与帮助文案同步改用官方全称。更新检查仍为官网 + GitHub + 镜像站三路 HTTPS 并发，任一成功即可比较，按渠道比较 versionCode，同版本按官网 > 镜像站 > GitHub 取下载地址；公开仓库 `ZSOF-Rui/SuperReader` 已发布站点、文档、参考资料索引与安装包（不含核心源码），最新提交 `f55063d`（发布 1.8.0 与 1.9.0-preview4：同步站点、清单、校验值、README/SECURITY/CHANGELOG/docs 与两个 APK）；上一提交 `e005814`（发布 1.7.2 与 1.8.0-preview7；此前 `3ed7cc8` 发布 1.7.1 与 1.8.0-preview3、`aa4ce4b` 发布 1.8.0-preview2、`c33c674` 发布 1.7.0 与 1.8.0-preview1，`2118ab7` 发布图文案改为正式表述、`ed58187` 加入官网二维码、`224cfd4` 发布宣传图、`2a786bf` 界面截图），GitHub Pages 已部署，自定义域名 DNS 已解析到 Cloudflare；本机直连 DNS 失败，但通过 `127.0.0.1:7890` 代理访问官网、GitHub raw 与镜像站均成功，2026-11-05 D53 发布后官网、GitHub raw、Release 资产与镜像站四处的清单与两个 APK 已逐个下载复核，字节数与 SHA-256 一致。六张卡、地方交通卡、Calypso 卡、清华校园卡、二代身份证、Ultralight/NTAG、DESFire、全球 DESFire/FeliCa/Classic/Ultralight 目录卡、双接口校园卡、ICOCA/PASMO、NETS FlashPay、源数据卡、全部产品名、全球 BIN、新增 BIN 行与两种新证件仍未真卡验收（见 D27、D28、D30、D32、D33、D34、D35、D36、D37、D38、D39、D40、D41、D42、D43、D44、D45、D46）。
- 最近验证（2026-11-05 D57 后）：四 flavor 单测各 **279 项 / 0 失败 / 0 错误**（D56 时 275；新增同版本新构建可更新、同版本旧/当前构建不更新、无 `buildId` 时同版本不更新、`buildId`/`builtAt` 解析 4 项）。四 flavor debug 构建成功；首次增量打包出现 ZIP 空洞，`:app:clean` 后一次性重建；四包 `aapt dump badging`、ZIP 138 = 138、签名（`c5446d7d…`）与 DEX 构建标识均已核对；`check-site.mjs` 与 `check-qsite.mjs` 通过；发布后从官网、GitHub raw、Release 资产与镜像站分别下载 official 1.9.0 与 preview6，字节数与 SHA-256 全部一致，三处清单解析后逐字段相等。本轮没有模拟器/真机 UI 或真卡验收。
- 最近验证（2026-11-05 D56 后，历史）：四 flavor 单测各 **275 项 / 0 失败 / 0 错误**（D55 时 273；新增 `TransactionFlagsTest` 2 项：出租/小额消费异地用卡、充值不误标）。`assembleOfficialDebug`、`assemblePreviewDebug`、`assembleDevDebug`、`assembleLabDebug` 全部成功；四包 `aapt dump badging` 为 `com.superreader.app` 1.9.0 (19)、`.preview` 1.9.0-preview6 (39)、`.dev` 1.9.0-dev13 (41)、`.lab` 0.1.0-lab9 (9009)，ZIP 均 138 = 138，`apksigner` 证书同为 `c5446d7d…`；DEX 已确认四个包都含 `MIFARE 密钥库`、`粘贴密钥`、`异地用卡`、`免费换乘` 与 `换乘/时段/异地为推断`。`node scripts/check-site.mjs` 与 `check-qsite.mjs` 通过；发布后从官网、GitHub raw、Release 资产与镜像站分别下载 official 1.9.0 与 preview6，四个来源的两个 APK 大小与 SHA-256 全部一致；三处清单内容逐字段相等（官网/raw 为 LF、qsite 为 CRLF，仅行尾不同）。本轮仍没有模拟器/真机 UI 或真卡验收。
- 最近验证（2026-11-05 D55 后）：四 flavor 单测各 **273 项 / 0 失败 / 0 错误**（D54 时 266；新增 `TransactionFlagsTest` 4 项、`TransitRealRecordTest.huangshanRidesOnTheBeijingCardAreMarkedOutOfCity` 1 项、`TransitCodeRulesTest` 常州 2 项）。`assemblePreviewDebug`、`assembleDevDebug`、`assembleLabDebug` 成功，三个 APK 的 `aapt dump badging`、ZIP 138 = 138 与 `apksigner` 证书（`c5446d7d…`）均已核对；已复制为 `dist/SuperReader-1.9.0-preview5.apk`、`dist/SuperReader-1.9.0-dev12.apk`、`dist/SuperReader-0.1.0-lab8.apk`。lab8 的 DEX 已确认含 `异地用卡`、`换乘/时段/异地为推断`、`MIFARE 密钥库` 与“与实验室 → 密钥库共用同一份数据”，APK 内 `transit_code_rules.csv` 已含 `3040,terminal,5,8,,`。本轮没有 official 新包，也没有模拟器/真机 UI 或真卡验收。
- 最近验证（2026-11-05 D54 后）：四 flavor 单测各 **266 项 / 0 失败 / 0 错误**（D53 时 259；新增 `LabTransitDiagnosticsTest` 6 项与 `LabProbeTest.reportsMadAndManufacturerBlock` 1 项，直接加载 `app/src/main/assets` 的真实城市/站点/取位规则表）；`assembleLabDebug` 成功，lab7 APK 13,738,522 B，`aapt dump badging` 为 `com.superreader.app.lab` 0.1.0-lab7 (9007)，ZIP 138 = 138，`apksigner` 证书仍是 `CN=Android Debug`（`c5446d7d…`）；已复制为 `dist/SuperReader-0.1.0-lab7.apk`，SHA-256 `1331f776…`。本轮没有重建 official/preview/dev 包，也没有做模拟器/真机 UI 或真卡验收；二级菜单导航、密钥导入、线路/站点诊断与 MAD/厂商块字段目前只有 JVM 测试与构建验证。
- 最近验证（2026-11-05 D53 发布后）：四 flavor debug 构建成功，`assembleOfficialDebug` 需先删除增量打包产出的坏包（14,116,766 B、148 个 local header 对 138 条 central directory）再重跑，得到 13,689,346 B / 138=138 的干净包；四 flavor 单测各 **259 项 / 0 失败 / 0 错误**（`UpdateCheckerTest` 两处清单断言同步到 1.8.0/13689346 与 1.9.0-preview4/37/13689362）；`apksigner verify --print-certs` 四包同一张 `CN=Android Debug` 证书（`c5446d7d…`）；`aapt dump badging` 包名与 versionCode/versionName 与清单一致；`check-site.mjs` 与 `check-qsite.mjs` 均通过；发布后从官网、GitHub raw、Release 资产、镜像站分别下载两个 APK，SHA-256 与清单逐条一致；Pages 与 site-check 工作流对 `f55063d` 均 success。仍未做真机/真卡验收。
- 最近验证（2026-11-05 D50 后）：四 flavor 单测各 242 个 JVM 测试 / 0 失败 / 0 错误；preview2 在 720×1280 模拟器验收“MIFARE 密钥库”面板的粘贴导入、掩码显示、清空确认与非法输入提示四条路径（截图 `.tmp/keys.png`），验收后已关闭模拟器；preview2 / dev9 / lab4 三个 APK 的 DEX 已确认包含 `本机导入`、`值不导出`、`密钥库`、`线路` 字符串。线路/站点解析、实验室交通卡深读、导入密钥读取真实扇区均未做真卡验收。
- 最近验证（2026-11-02 D47 后）：lab1 构建时四 flavor（official/preview/dev/lab）单测各 222 个 JVM 测试 / 30 个类 / 0 失败 / 0 错误；lab2 只改 `LabScreen` 与版本号，本轮 `assembleLabDebug`、lab 单测（222 / 30 类 / 0 失败 / 0 错误）与 official/preview/dev 的 `compile*DebugKotlin` 均通过。随后按 D46 当前源码同步重建 official 1.7.2 (17) 与 preview7 (31)：`assembleOfficialDebug`、`assemblePreviewDebug` 成功，两 flavor 单测各 222 / 30 类 / 0 失败 / 0 错误；DEX 已确认含 `MAD CRC`、`发行方扇区`、`BCC 校验失败`。dev7 仍是最新 D46 开发包；official、preview、dev 的 DEX 虽随主源码包含实验室类与文案，但 `BuildConfig.LAB=false` 使实验室入口与写入路径不可达，lab2 是唯一能进入实验室页的包。lab2 的 `LabScreen` 用 SAF `CreateDocument("text/plain")` 导出 UTF-8 TXT，默认名 `卡阅实验室-yyyyMMdd-HHmmss.txt`，成功/失败用 Toast 提示；DEX 已确认含 `CreateDocument`、`卡阅实验室-`、`报告已导出`、`无法打开导出界面`、`长报告请点右上角`；导出未在真机上实际点按验证。新增/修改测试覆盖：Suica 卡种代号 3 → ICOCA、代号 2 → Suica / PASMO、未知代号回退；EZ-Link / NETS FlashPay 按 CAN 前缀分流；FeliCa/MIFARE/ISO-DEP 未识别时回退 UID/NDEF 源数据（含 512 字节截断）、源数据不自动保存；MIFARE 非悠游卡与认证失败只显示源数据且不尝试其他密钥；地方交通卡探测顺序与禁止 PIN/写命令；深圳通整数卡号、武汉通私有 DF、苏州市民卡无 PIN 且跳过交易、北京根文件回退；清华校园卡与普通 CityUnion 边界；二代身份证 GUID/管理号；DESFire GetVersion；Calypso Navigo 网络 ID/合约/日志与通用回退；Ultralight NTAG213/215/EV1；全球 DESFire 目录的 required/anyOf 语义与探测回退、FeliCa 系统码/公开服务、MIFARE Classic Oyster/TAP 魔数与 4K 高扇区、Ultralight HSL/MRT 签名、GlobalDesfireReader 不发送认证/文件读命令、GlobalClassicReader 公开密钥与认证上限。D46 新增/改写：CRC 目录校验值 `0x99`、AN10787 Table 11 样本 CRC `0x89`、AID 小端 7+8 布局、特殊管理码、GPB 缺失/`0x69`/MAD2-on-1K、厂商块 BCC/SAK/ATQA、块 3 不可读且不保存原文。D47 新增/修改：AID 目录唯一且大写、报告文本包含分区与告警、MIFARE 全量 dump 含尾块、写入测试写入/校验/恢复、关闭时绝不写、MAD 密钥打开的扇区跳过写入、受保护扇区不出现成功写入；四 flavor 各 222 个测试。DEX 已确认包含 `NETS FlashPay`、`Suica / PASMO`、`ICOCA`、`门禁 / 校园 / 会员卡`、`仅源数据`、`卡种代号`、`受保护扇区`、`PAY.APPY`、`MOT.BMAC001`、`AP1.WHCTC`、`SUXIN.DDF01`、`Navigo`、`NTAG213`、`MIFARE DESFire`、`Calypso`、`居民身份证`、`Opal`、`Myki`、`AT HOP`、`PRESTO`、`Oyster`、`Go card`、`Transit Access Pass`、`HSL`、`Request System Code`、`Metrodroid 公开应用 ID`、`公开密钥`、`TaM · 蒙彼利埃`、`MAD CRC`、`发行方扇区`、`BCC 校验失败`、“地方交通卡（实验）”文案，以及实验室版的 `写入恢复测试`、`实验室深度探测`、`MIFARE 尾块` 文案。模拟器与 D40 的合成卡包截图（`docs/handoff/2026-11-01-custom-name/`）仍是 UI 证据，**不是真实读卡**。D48 已完成站点与镜像校验、清单更新、公开仓库推送和 Release；未发送 QQ；**未做真机 UI 或真实银行卡验收；D44 的全球卡种仍未真卡验收；D46 的 BCC/SAK/ATQA/GPB/MAD 字段已在福师大卡上真卡确认（BCC `5D`、GPB `69h`、MAD CRC 失败）；D47 在同一张卡上跑通 ISO-DEP + 扇区 0–7 转储，dev7 另覆盖 16 / 16 个数据块，lab1 报告被剪贴板截断，lab2 的 TXT 导出已在真机完整导出（13:31 报告含扇区 0–15、读取统计、写入测试与固定尾行），写入测试在扇区 1 块 4 写入校验通过并恢复原值**。此前 2026-11-01 的发布事实保留：官网 / GitHub raw / 镜像站三路清单一致（SHA-256 `8ea652…`），Release `v1.7.1`（latest）与 `v1.8.0-preview3`（prerelease）已建；这两条只对应旧包，不代表 preview4/dev4 已发布。
- 视觉交付：`docs/visuals/functional-overview.png`（3200×1960，SHA-256 `3b521b737da831159fd2fb40db5f1a53c46fd6299fd0b8b1a2af7c432058926b`）与 `docs/visuals/test-benchmark.png`（3200×2200，SHA-256 `9ed3ff14535d218aeeb970735e3005795f98545c91418d60b1a78f62a2fe298d`）；同目录 HTML 为源文件，2026-10-30 用 Edge headless 2x 渲染，测试基准图时间戳为最新一次全绿运行 22:11。
- 宣传介绍图：`docs/visuals/promo/` 下四张 3200×4000（1600×2000 @2x）——`01-brand.png` 本风格（`95c44639…`）、`02-business.png` 商务（`c1faed76…`）、`03-tech.png` 科技（`0f143fca…`）、`04-deepseek.png` DeepSeek 娘（`e2cc4f3b…`）；HTML 同目录，角色素材 `assets/deepseek-girl.png`。均为宣传示意：卡面与数据虚构，动漫角色为同人风格，不代表官方。
- 官网与发布：`site/` 是零外部依赖的静态站，发布 **Android 正式版 + 预览版**两个版本通道，并在下载区保留 **Windows 测试版**面板。`site/data/releases.json` 的 `stable` 为 1.9.0 (19)、`preview` 为 1.9.0-preview6 (39)（预览标记 `experimental: true`、独立包名 `com.superreader.app.preview`；`updatedAt` `2026-11-05T22:10:00+08:00`；stable 的 `history` 从 1.8.0 起、preview 从 1.9.0-preview4 起，均保留此前条目）；`site/downloads/` 保留 1.9.0、1.9.0-preview6、1.8.0、1.9.0-preview4、1.7.2、1.8.0-preview7、1.7.1、1.8.0-preview3、1.7.0、1.8.0-preview2、1.8.0-preview1、1.6.1、1.7.0-preview3、1.7.0-preview2、1.6.0、1.7.0-preview1、1.5.0、1.6.0-preview1 十六个 APK 与 Windows ZIP；Windows 不走版本清单，也不参与 Android 版本比较。应用内更新检查并发请求官网、GitHub raw 与镜像站三份同名清单，按渠道比较 versionCode，同版本按官网 > 镜像站 > GitHub。`scripts/check-site.mjs` 扫描 `site/**/*.html`、按页面目录解析链接，并要求恰好存在 `stable`/`preview` 两个渠道；`scripts/check-qsite.mjs` 校验镜像清单、APK 与主站一致且总量不超过 50 MiB。镜像产物在 `dist/qsite/`（只含首页、清单与最新正式/预览两个 APK，26.1 MiB），不提交公开仓库；部署地址 `https://superreader-update-ch09cuq83vg.qoder.website/`。主站已移除跨平台对比区、导航“跨平台”、Windows/Web 开发进展卡、页脚 Web NFC/平台报告入口与网页版 FAQ；`site/lab/web-nfc.html` 保留为未列入导航的直接 URL 实验页；站点端更新检查按所选渠道比较，`localStorage` 同时记住 versionCode 与渠道。GitHub Actions 的 site-check 与 Pages 工作流已实际运行成功；2026-11-05 推送 `f55063d` 后两个工作流再次均成功，经代理复核自定义域名 `superreader.828696.xyz` 与 raw.githubusercontent 的清单都是 1.8.0 / 1.9.0-preview4，两个站点 APK 下载回来哈希一致（2026-11-02 推送 `e005814` 那轮复核只对应旧的 1.7.2 与 preview7；本机直连自定义域名 DNS 仍失败，需走 `127.0.0.1:7890`）。镜像站 D53 用**新** actionId `9c8733b5-a855-4702-9868-830e2d4d9d58`（同 projectId `01a191f0-c297-7253-ab0d-f760d6cbc0a1`、`webDirectory: dist/qsite`）重新 prepare/publish，返回 `published: true`，线上清单与两个 APK 均经实际下载复核；首次 prepare 返回 `descriptorStatus: pending`，按同 action 同输入重试一次即 `written`。D48 的旧 actionId 是 `16a8ab5c-78d2-464f-b489-828e5751c7bf`。dev 包与实验室版不写入站点。D54 只出 lab7，未改站点、`site/data/releases.json`、`dist/qsite/`、公开仓库或 Release；线上仍是 D53 的 1.8.0 (18) / 1.9.0-preview4 (37)。D55 只出 preview5/dev12/lab8，未改站点、清单、镜像与 Release；线上版本不变。**D56（2026-11-05）已把线上切到 1.9.0 (19) / 1.9.0-preview6 (39)**：`site/data/releases.json` 与 `dist/qsite/data/releases.json` 本地逐字节相同（22,696 B，Git 存储为 LF 22,352 B），`updatedAt` `2026-11-05T22:10:00+08:00`；`dist/qsite/` 只保留这两个 APK（26.2 MiB，旧的 1.8.0 与 preview4 从镜像下载目录删除，原包仍在 `site/downloads/` 与 `dist/`）；公开仓库 fast-forward 到 `0078b18`，Pages 与 site-check 两个工作流对 `0078b18` 均 success；Release `v1.9.0`（id 435289767，latest，非 prerelease）与 `v1.9.0-preview6`（id 435290293，prerelease）各含 APK + `SHA256SUMS`；镜像站新 actionId `8d1fe7ff-7a3c-4ac0-8508-33a0f8aecdb2`（同 projectId、`webDirectory: dist/qsite`）首次 prepare 为 `pending`，状态显示 `canPublish: true` 后按同 action 重试即 `written`，`publish_site` 返回 `published: true`、operation `succeeded` 且 `committed`；发布后从官网、GitHub raw、Release 资产与镜像站逐个下载复核，两个 APK 的字节数与 SHA-256 都与清单一致。**D57（2026-11-05）同版本重发**：四个 flavor 版本号保持不变（official 1.9.0/19、preview 1.9.0-preview6/39、dev 1.9.0-dev13/41、lab 0.1.0-lab9/9009），`site/data/releases.json` 与 `dist/qsite/data/releases.json` 切到新 SHA（stable `6e4fc3262c9e024a0c827f713e2f46d18d5535edec36a1801eb36ea0cfcb7fd1`、preview `7e8447a4…`）并加入 `buildId=20261105T152020Z` / `builtAt=1793892020802`，`updatedAt` 与 `releasedAt` 改为 `2026-11-05T23:22:00+08:00`；旧 D56 包备份在 `dist/legacy/d56/`。公开仓库 fast-forward 到 `24099a0`（随后 `07779c5`、`748f76a` 为站点文案补充），site-check 对三个提交均 success，Pages 对 `24099a0`、`07779c5` success（`748f76a` 只改 `site/README.md`，其 Pages 部署收尾时仍 in_progress，不影响线上内容）；Release `v1.9.0`（id 435289767）与 `v1.9.0-preview6`（id 435290293）更新说明并重传资产（APK 资产 id 713855529 / 713856000，`SHA256SUMS` id 713855458 / 713855927）；镜像站 actionId `05461682-118f-44f2-ada0-b90d3b52ab4f`（同 projectId、`webDirectory: dist/qsite`），`publish_site` 返回 `published: true`、operation `succeeded` 且 `committed`；发布后从官网、GitHub raw、Release 资产与镜像站四处下载复核，两个 APK 的字节数与 SHA-256 都与清单一致，三份清单 JSON 逐字段相等（Git 行尾为 LF）。dev13 与 lab9 只重建并留在 `dist/`，lab 不发布。
- 跨平台交付：Windows 1.1.0-preview2 与 1.1.0-dev1 已统一正式版视觉（品牌标、松绿/琥珀配色、圆角药丸按钮）。原始 `dist/windows/SuperReader-Windows-1.1.0-preview2.zip`（23,709,513 B，SHA-256 `78e9265e4d2ef66162945a25556a0917dbaedf7c62761102b4c4d693abb9dbec`）保留；站点发布的是更新包内 README 后的 `SuperReader-Windows-1.1.0-preview2-r2.zip`（23,709,516 B，SHA-256 `8021fd016e19af19b9a3bd3c2ac88534f44206449e65b8e5e701c95b1dd6c20e`）。`SuperReader-Windows-1.1.0-dev1.zip`（23,709,568 B，SHA-256 `f0df6d32d2ed31733dea3e941423bb6066e8ac6cf63940c8a8daac26f8d59ce9`）保留；dev1 另有“手机读卡”桥接（局域网 GET `/scan` 长轮询，只收脱敏诊断文本，不转发 APDU）。本机无读卡器、无真实手机卡片联调，**未做真实读卡验证**，无代码签名。iOS 仍只有源码脚手架（SwiftUI + CoreNFC，仅护照 EF.COM），**未编译、未签名、无 IPA**。Web 端确认完整读卡不可行，交付 NDEF 只读实验页；桌面已验证支持状态检测与模拟记录渲染，**未用真实 NDEF 标签与 Android Chrome 实测**。主站不介绍跨平台对比，只在下载区提供 Windows 测试版包与边界说明；实验页仅保留直接 URL。
- 安全边界：四个 flavor 的 Manifest 都声明 `NFC` 与 `INTERNET`，没有存储权限，`allowBackup=false`；正式/预览/开发三包的 `INTERNET` 用于启动后与手动触发的“检查更新” HTTPS GET（官网、GitHub 与镜像站版本清单），预览版与开发版另用于手机读卡桥接；实验室版按预览通道检查更新、禁用桥接入口。**实验室版是唯一的写卡例外**：仅在用户显式打开开关并二次确认后，对扇区 ≥1、非尾块、全零、且由全 F/全零出厂默认密钥打开的块写入测试标记并恢复原值；不破解专有密钥、不写 CPU 应用、不发送 PIN。读卡与后台都不联网；启动时只发起一次版本清单 GET，不上传卡片数据或设备标识。**仅开发版**在前台监听局域网 `8848–8857` 的 GET `/status`、`/scan`、`/last`，返回脱敏诊断文本，不接收或转发 APDU。六张实验卡、地方交通卡与日本/新加坡实验卡读取均为只读命令，不做密钥破解、写卡、圈存或克隆；未识别卡片只读 UID/NDEF，不认证或遍历受保护扇区，也不尝试其他密钥。D42 移除了 Reader Mode 的 `SKIP_NDEF_CHECK`，以便 `Ndef.get(tag)` 能拿到 NDEF 技术对象；代价是每次贴卡会多一次系统 NDEF 检查。D43 的苏州市民卡路径明确不发送 PIN VERIFY（测试断言无 `0020`），北京根文件回退只在尚未识别出 TU/CU 应用时尝试；Calypso、清华校园卡、二代身份证、Ultralight/NTAG 与 DESFire 只读公开文件或公开版本信息。
- 交易标记：`换乘 / 免费换乘 / 异地用卡 / 清晨用卡 / 夜间用卡` 为**推断标记**（同一天且间隔 ≤90 分钟的连续乘车；同交通方式用终端号或线路/站点判断是否同一趟；异地用卡比较发卡城市与记录乘车城市，覆盖交通、出租与小额消费；清晨 05:00–07:00、夜间 22:00–次日 05:00），四个 flavor 共用同一套推断，不是城市优惠规则的确认结果；界面统一标注“推断”。
- 下一里程碑：确认真机能否直接打开 `https://superreader.828696.xyz/`（DNS 已解析，本机需经代理访问，真机网络尚待确认）；真机验收正式版/预览版/开发版的六张实验卡（正式版至少抽验一张）——八达通（仅余额）、澳门通、悠游卡、T-money、Suica / PASMO / ICOCA、EZ-Link / NETS FlashPay；用 dev7 复核五张地方交通卡的 SELECT/FCI/余额单位与交易布局，以及普通门禁/校园/会员/NTAG 卡的 UID+NDEF 源数据展示与“受保护扇区未读取”边界；用 dev7 复核武汉通、苏州市民卡（确认全程无 PIN VERIFY）、北京根文件回退、清华校园卡（并用普通城市卡确认不误判）、二代身份证 GUID/管理号、Calypso 公开文件（至少 Navigo / Opus / Mobib 各一张）、MIFARE Ultralight/NTAG 公开存储区与 DESFire GetVersion；用 dev7 贴全球 DESFire / FeliCa / MIFARE Classic / Ultralight 卡各至少一张，确认卡名、应用 ID / 系统码 / 扇区 / 页面识别与“仅识别、未解析余额与交易”的文案，Oyster、TAP、Opal、AT HOP、PRESTO、Myki 等目录卡种尽可能抽验；福师大卡已用 dev7 与 lab 重贴：确认为双接口卡、16 / 16 扇区可读、BCC `5D` 通过、GPB `69h`、MAD CRC 失败、48 个数据块全 0、PSE 目录为空，MIFARE 兼容区没有校园业务数据；不要重复贴同一张卡追求不同结果；若要继续校园业务，只能依赖发卡方公开资料或授权；用真实银行卡抽验预览版的 163 家银行产品名/卡等级与全球 BIN 兜底，并确认精选表仍优先；用真实的东莞银行（国际）Mastercard（BIN 543464）、中信银行（国际）Mastercard（546099）与中信美国运通卡复核发卡行、卡种和同卡号应用合并，若 543464 仍显示 0 个支付应用，请从结果页导出诊断文本（含 PPSE/AID 探测 APDU）；用真实回乡证/台胞证在预览版或开发版复核 BAC 与 DG1/DG2/DG11；Windows 需要 PC/SC 读卡器做真卡验收，手机桥接需要真实 Android 手机 + 卡片联调；Web NDEF 需要 Android Chrome + 真实 NDEF 标签；四套配色目前只在模拟器验收，需真机确认深色可读性。用真机分别验证三路检查中单路失败、两路失败与全失败的回退表现；福师大卡已由 lab 读取全量块（含扇区 0–7 尾块）与 AID/文件树，确认没有隐藏数据；实验室版的写入测试已在福师大卡扇区 1 块 4 完成一次真卡写入-校验-恢复（已恢复全零），不要再重复写同一块；该能力仅用于一次性恢复验证，不用于日常写卡。D50 还需：用 lab4 重贴用户的黄山卡（EP `A000000632010105`、EC `A000000632010106`，FCI 内 `9F4D020B0A` / `DF4D020C0A` 指向纯 PBOC SFI `0x0B`/`0x0C`）确认 0x15/0x17/0x18/0x1A/0x1E 与两本日志都能读出、单次深读落在 20 秒预算内，并核对 0x17 的管理城市码到底是 `3710` 还是 `3937`；用 preview2 在真实校园/门禁卡上导入 Key A，确认只有对应扇区新增可读、实验室报告与诊断导出都不出现密钥值。D54 还需：用 lab7 在真机检查实验室二级菜单（密钥库/读卡/数据）的进入、系统返回与读卡后自动跳到数据页；用一张有线路/站点的交通卡确认报告里的城市、取位规则、候选与命中线路/站点，以及 MAD/厂商块区块；lab7 仍未真卡/真机验收，且未发布。D55 还需：用一张常州地铁卡确认终端号 5-8 位能出线路/站点（常州目前只有地铁 1/2 号线 46 行，公交无站点表，不能承诺公交线路名）；用北京卡在黄山重贴，确认同交通方式连续乘车出现“换乘/免费换乘”与“异地用卡”，并核对北京本地乘车不误标异地；用 lab8 确认设置页密钥库入口与实验室 → 密钥库共用同一份数据。D56 还需：用正式版 1.9.0 在真实交通卡上确认换乘/免费换乘/异地用卡标记（含出租与小额消费的异地标记），并确认同城消费不误标；用正式版导入自己的 MIFARE Classic 密钥，确认设置页入口、掩码显示、对应扇区可读，以及读卡报告与诊断导出都不出现密钥值。D57 还需：同版本新构建识别从 D57 构建起才生效，仍安装上一版 1.9.0 (19) / preview6 (39) 同版本包的手机会认为已是最新，需手动下载安装一次；换上新构建后确认真机启动即可看到检查结果（已最新时一次性短暂提示、发现新构建时弹窗且只弹一次），再手动检查更新确认同版本同构建不再重复提示。
- 关键未决：六张实验卡**均未在真实卡片上验证**，目前只有协议帧测试、公开资料与合成回放；预览版与开发版新增的回乡证（CR）与台胞证（CT）机读码解析同样只基于公开样卡图片与公开号码规则，**尚未用真卡验收**，BAC 顺序、DG11 附加姓名与 29 字符机读区第 2 行都需真卡确认；八达通交易记录位于加密专用服务，无密钥不读取；澳门通余额扣 MOP 10 备用金是资料推断；悠游卡只尝试公开默认 Key A；T-money/Suica/EZ-Link 的余额与记录解析均按公开规范与样本构造；东莞银行（国际）BIN 与信银国际 BIN 来自卡圈公开报告或公开 BIN 查询，未获银行确认；中信/广发/平安美国运通与国内外币借记卡 BIN 行按公开借记卡资料核对，未逐卡验证；用户报告的 543464 在 preview2 上“0 个支付应用”尚未拿到新版本诊断，BIN 修正只能覆盖读到卡号后的显示，不能证明该卡的 PPSE/AID 探测已通；PBOC 日志修复尚未真机复验；双应用/双通道只有合成测试；BIN 库未逐张对照；预览版的 163 家银行产品名/卡等级和 131,926 条全球 BIN 都是公开离线数据推断，**没有真卡逐一核对**；四套配色（8 组）只在模拟器验证，开发版手机桥接未接真实卡片，Web NDEF 未接真实标签；Windows 未接真实读卡器；iOS 未编译、未签名、未真机测试；自定义域名 DNS 已解析，2026-11-01 经本机代理访问成功，但本机直连 DNS 解析失败、2026-11-02 Cloudflare 直连被重置，真机网络与页面可达性仍待用户确认；GitHub Release 已建 `v1.8.0`（latest）与 `v1.9.0-preview4`（prerelease），上一轮 `v1.7.2` 与 `v1.8.0-preview7` 以及更早的 `v1.7.1`、`v1.8.0-preview3`、`v1.6.0` 保留；更新检查不依赖 Release；自定义卡名称（真实读卡后的保存、重命名、重启持久化）只在代码与模拟器注入数据上检查，尚未真机验证；dev3、dev4 与 dev5 均尚未通过 QQ 文件传输助手发送。**D44 新增能力均未真卡验收**：全球 DESFire 应用 ID、FeliCa 系统码、MIFARE Classic 扇区 0 魔数与 Ultralight 页面签名全部来自 Metrodroid 公开源码的识别常量，但目录中的 21 + 8 + 5 + 8 个卡种只有合成测试；真实卡的 GetApplicationIDs 是否可枚举、SelectApplication 是否被拒绝、文件列表是否可读、FeliCa 公开服务是否可读、Classic 公开密钥是否被接受、Ultralight 页面布局是否一致都未验证。DESFire 只读 GetVersion / 应用枚举 / 文件 ID / 文件设置，不认证、不读文件数据；FeliCa 只读系统码与公开服务块，不认证；MIFARE Classic 只尝试 MAD / NDEF / 全 F / 全零四个公开或出厂默认 Key A，不暴力破解、不写卡；受厂商密钥保护的卡片只会显示部分扇区或无法识别。目录中的卡名/发卡方/城市来自 Metrodroid 公开常量与公开资料，未获各发行方确认；余额与交易解析尚未接入。**D41/D42 新增能力均未真卡验收**：ICOCA 只按属性块卡种代号 3 识别，代号 2 的 PASMO 与 Suica 没有公开字段可区分；NETS FlashPay 只按 CAN 前缀 `111` 推断，未读取发卡行确认；五张地方交通卡的私有 DF 选择、FCI、余额单位与交易布局只有合成测试；普通门禁/校园/会员卡的 UID/NDEF 展示尚未在真机与真实 NDEF 标签上验证，MIFARE Classic/DESFire 的加密扇区明确不读取；preview4/dev4 与 preview5/dev5 均未上站、未进清单、未建 Release。六张实验卡共用文案已统一改为“实验功能，尚未在真卡上验收”，全球 BIN 来源改为“全球公开离线库”。**D43 新增能力均未真卡验收**：武汉通、苏州市民卡、北京根文件、深圳通整数卡号的 DF 名称、FCI、余额单位与记录布局只有合成测试；苏州市民卡无 PIN 读取是按 NFSee 公开实现推断，真卡若要求认证，只记录状态字、不发送 PIN；清华校园卡靠 8–12 位数字学号区分普通 CityUnion，边界需真卡确认；二代身份证只读 GUID/管理号，芯片是否允许该命令、管理号长度与编码均待真卡；Calypso 只读公开文件，网络 ID 位偏移、ICC 序列号位置与各城市合约/日志布局未逐城验证，也未做 EN1545 逐笔交易翻译；Ultralight/NTAG 的 GET_VERSION 与公开区长度、DESFire GetVersion 的三段响应均按公开资料构造；实验性 NfcV Reader flag 尚未在真机确认能否触发源数据读取。**D45 已在福师大卡上真卡验证兼容区读取**：同一 UID `<已脱敏 UID>` 在 dev7 上显示 16 / 16 个扇区可读、厂商块可读、GPB `69h`、MAD CRC 失败、48 个数据块全 0；因此 MIFARE 兼容区没有校园业务数据，CPU 应用仍不可读。4K 高扇区寻址与普通 MIFARE 校园卡仍无真卡样本；`MifareClassic.get(tag)` 在部分机型上的重连兼容性未验证；应用不会自动识别“福建师范大学”，发卡单位需用户保存后重命名。**D46 已在福师大卡上真卡确认诊断字段**：扇区 0 可读，BCC `5D` 通过，SAK `28h`，ATQA `0004h`，块 3 GPB `69h`（非个性化），块 1/2 全 0、MAD CRC 失败、无有效 AID；这些是空白兼容区的正确结果，不代表有业务数据。MAD2 只检测不读取；official 1.7.2 与 preview7 已按 D46 当前源码同步重建并包含该修复（dev7 仍是最新开发包）。**D47 实验室版已在真机上跑过两次**：2026-11-02 13:08 的 lab1 对福师大双接口卡（UID `<已脱敏 UID>`）完成 ISO-DEP 探测与扇区 0–7 转储，确认尾块为出厂传输配置；lab1 报告缺少扇区 8–15、统计、写入测试与固定尾行，说明复制/保存被截断（扇区 8–15 的数据块已由 dev7 覆盖为全 0，尾块未观察）；lab2 的 SAF 导出完整 TXT 已在真机验证（13:31 报告含扇区 0–15、读取统计、写入测试与固定尾行）；写入恢复测试已在同一张福师大卡的扇区 1 块 4 执行，写入校验通过并成功恢复全零，仍只应视为一次性的单卡验证，不是通用写卡能力，实验室版未发布、不可分发。**D57 的启动更新提示也未真机验收**：同版本新构建比较依赖清单中的 `buildId` / `builtAt`，缺少这两个字段的旧清单或旧客户端仍按 versionCode 判断；首次启动的“已最新 / 查询失败”短暂提示与发现新构建弹窗都只有 JVM 测试覆盖，尚未在真机三路网络（全通、单路失败、全失败）下观察；仍安装 D56 同版本包的用户不会收到本次提示，必须手动安装一次 D57 构建。
- 验收方式：用户用真机 NFC 和真实卡片验收；模拟器只能验证 UI 与演示卡，不能验证 APDU/射频链路。
- 硬约束：正式/预览/开发版不写卡、不克隆、不上传；唯一例外是独立包名 `com.superreader.app.lab` 的实验室版（仅限用户本人卡、显式开关、一次性写入-校验-恢复），且实验室版不发布、不分发。临时文件放 `<PROJECT_ROOT>\.tmp`，不要占用 C 盘。

## 2. 关键决策记录

### 2.1 仍然有效的决策

> 以下决策按时间排列，文中出现的版本号/包大小是当时快照；当前版本与构建指纹以上方第 0 节为准。D15、D20、D27 等涉及“离线更新”“预览包仍是 1.5.0-preview3”的旧表述已被 D33 取代，但保留原文以说明演进过程。

#### D1 只读；联网仅限手动检查更新

- 决策：应用只读卡，不提供写卡/克隆/模拟卡；读到的卡片数据只进应用私有目录，不上传。1.8.0 起三个公开 flavor 都声明 `INTERNET`：启动 900 ms 后自动检查一次，并允许用户在设置里手动复查；两处都并发请求官网、GitHub 与镜像站的 HTTPS 版本清单，只读取版本号、下载地址与校验值。启动检查只在发现更高版本且该版本未提示过时弹窗，同一版本只提示一次；不自动下载或安装，读卡过程不联网。开发版/预览版另把 `INTERNET` 用于局域网手机读卡桥接（D28、D49）。
- 理由：用户明确要求多路更新检查，并在 D49 明确要求启动后自动检查；银行卡 PAN、证件照、证件号属于高敏感数据，因此网络能力仍只限于版本清单读取，不能碰卡片数据。
- 放弃：云端识别、在线分析、后台周期检查、应用内静默下载与安装、崩溃上报、广告/统计，以及任何会把卡片数据或设备标识发出去的联网功能。
- 重新评估：新增任何网络目的地、请求字段或自动触发时机都必须单独征得同意，并同步隐私页、站点文案与本文件。不要把 `INTERNET` 扩展成读卡数据上传或 APDU 转发；`INTERNET` 存在不等于应用“在线”。

#### D2 使用 NFC Reader Mode，而不是前台分发/Intent Filter

- 决策：`MainActivity` 在 `onResume` 中启用 `NfcAdapter.enableReaderMode`，标志为 NFC-A/B/F（D42 起不再带 `SKIP_NDEF_CHECK`，否则 `Ndef.get(tag)` 拿不到 NDEF 技术对象）；`onTagDiscovered` 先尝试 `IsoDep`，不存在时在 `BuildConfig.EXPERIMENTAL` 下依次尝试 `NfcF`（八达通/日本交通 IC）与 `MifareClassic`（悠游卡），都不匹配或读取未识别时调用 `readSourceTag(tag)` 只展示 UID/NDEF 源数据。D33 后三个 flavor 的 `EXPERIMENTAL` 均为 `true`。
- 理由：贴卡即读，不依赖 Activity 的 Intent 过滤；能覆盖 ISO-DEP 的交通卡、银行卡和电子证件；在 `onPause` 关闭，避免后台读卡。两种非 ISO-DEP 传输最初只给开发版验证港澳台三卡，D33 随预览版晋升进入三个 flavor。
- 放弃：`enableForegroundDispatch` + `TAG_DISCOVERED`；MIFARE 密钥破解或写卡。
- 重新评估：非 ISO-DEP 传输服务六张实验卡与后续地方/日本/新加坡卡；新增技术类型需重新评估射频攻击面与兼容性。所有卡片均未真卡验收。代码位置：`MainActivity.kt:133-149`、`MainActivity.kt:165`。

#### D3 历史与“我的卡包”分级保存

- 决策：识别出协议的真实读卡自动写入“历史”，但只保存脱敏摘要；证件和演示卡不自动进历史；完整报告（含证件照、原始 APDU）只在用户明确“保存到本机”时写入卡包。
- 理由：历史用于回看，风险应低；卡包是用户主动收藏，才允许保存完整敏感数据。历史掩码卡号、去除原始 APDU；卡包上限 100 条，历史上限 30 条。
- 放弃：所有读卡结果自动完整保存；历史保存原始 APDU；云备份。`android:allowBackup="false"` 也是同一考虑。
- 重新评估：用户要求“历史也能看完整原始数据”时；届时必须重新设计加密、同意与清理机制。代码：`ReaderViewModel.kt:117-145`、`HistoryStore.kt:90-113,124-141`、`SavedCardStore.kt:34-57`。

#### D4 交联交易合并不是规范级“行程还原”，只是启发式

- 决策：`mergeJourneysAndFares` 把 0x1E 出站行程与 0x18 消费记录按“同一日期 + 终端相同或金额相同 + 时间差 ≤240 秒”配对；配对后保留行程的站点/线路信息。
- 理由：现有卡片的 0x18 记录通常没有站点名，需要借 0x1E 补全；完全按记录逐条展示会重复。
- 放弃：把每条 0x18 和 0x1E 都当独立交易；也放弃按“金额相同”无限匹配。
- 重新评估：实现换乘优惠/免费/进出站标记时必须重新审视。该启发式没有处理跨日、分段计价、同金额多行程、终端号复用；错误合并会让标记张冠李戴。代码：`TransitParsing.kt:207-256`。

#### D5 读卡识途只做互操作参考，公开数据按 CC BY 4.0 使用

- 决策：参考其公开的 `tripreader-data` 数据（CC BY 4.0）用于城市/卡种/站点解析，并在“关于”中署名；不把反编译得到的混淆代码、资源或私有数据库直接搬进项目。
- 理由：数据许可明确；代码是 R8 混淆的第三方作品，直接复制有版权与维护风险；自写实现才能用规范向量和真实卡验证。
- 放弃：把 TripReader 的 APK 代码/SQLite 直接嵌入；无署名使用其数据。
- 重新评估：需要新增城市/卡种数据时，先确认许可和署名；数据只作为解析辅助，不改变“只读、离线”边界。当前署名在 `InfoScreens.kt:136-137`（隐私与数据页）。

#### D6 单 Activity + Compose + 枚举路由

- 决策：只有一个 `MainActivity`；页面状态集中在 `ReaderViewModel` 的 `AppScreen` 枚举（HOME/HISTORY/SAVED/DOCUMENT/SETTINGS/ABOUT/RESULT）；返回键由 `SuperReaderApp` 的 `BackHandler` 统一处理。
- 理由：页面少、状态简单；避免引入 Navigation Compose 和额外依赖；返回栈逻辑集中，读卡进行中可以拦截返回。
- 放弃：多 Activity、Fragment、Navigation Compose、Bottom Navigation。
- 重新评估：新增页面仍按此模式加枚举与 BackHandler 分支即可，不要为此引入导航库。代码：`ReaderViewModel.kt:27-37`、`SuperReaderApp.kt:77-82,137-154`。

#### D7 本地持久化用 `org.json` 手写编解码，不用 Room/序列化库

- 决策：历史与卡包存应用私有目录的 JSON（`read_history.json`、`saved_cards.json`），用 `org.json` 手写 encode/decode；卡包文件带 `version: 1` 字段。
- 理由：数据量小、结构固定、无查询需求；避免额外依赖，便于离线构建；手写编解码能明确控制脱敏字段。
- 放弃：Room、kotlinx.serialization、Gson/Moshi。
- 重新评估：新增交易标记字段时必须给默认值并用 `opt*` 读取，旧 JSON 才不会被破坏。当前 `version` 字段没有迁移逻辑，别误以为它自动处理版本差异。代码：`SavedCardStore.kt:129-353`（私有 `ReportCodec`）。

#### D8 交付物是 debug APK，不是可上架 release

- 决策：为便于用户真机侧载和快速迭代，历次交付使用 debug 产物；引入官方/预览 flavor 后分别构建 `assembleOfficialDebug` 与 `assemblePreviewDebug`，`dist/SuperReader-1.5.0-preview3.apk` 是 `app-preview-debug.apk` 的副本。
- 理由：用户当前是侧载验收，不需要 Play 上架；debug 构建可直接 `run-as` 检查应用私有数据。
- 放弃：当前阶段生成 release keystore、启用 minify/混淆。`app/build.gradle:19-23` 的 release 配置也没有签名。
- 重新评估：公开分发或长期更新前必须创建并备份 release keystore。注意：换签名后覆盖安装会失败，通常要卸载，**会丢本地历史与卡包**；应提前导出或接受丢失。现状验证：`apksigner` 显示 `CN=Android Debug`，`aapt` 显示 `application-debuggable`。

#### D9 演示卡只用于 UI 演示，不作为协议验证

- 决策：首页演示卡（交通卡/银行卡）不写历史、不当作真实读卡结果；协议正确性靠单元测试和真实卡片。
- 理由：演示数据是手工构造的，不能证明 APDU/记录解析正确；用户明确用真卡验收。
- 放弃：用演示卡代替真机验收；把演示卡结果写进历史。
- 重新评估：如果产品需要“无卡体验”，可以保留演示，但必须明确标注“演示”，并且不能作为发布验收依据。代码：`ReaderViewModel.kt:117-160`、`DemoCards.kt`。

#### D10 测试策略是 JVM 单元测试 + 假传输，不做仪器化测试

- 决策：协议层用 `FakeCardTransport` 返回预设 APDU 响应和状态字，并支持按 AID 分层的响应表以模拟双通道交叠 APDU；测试还用 `FakeFelica` / `FakeMifare` 回放 FeliCa 帧与 MIFARE 块。测试覆盖 TLV、DOL 日志、MRZ/BAC、交易解析、UI 文案映射、交易标记推断、交通+银行双应用合并、交通联合+城市一卡通双通道合并、BIN 长前缀/重复前缀匹配、全球 BIN 兜底与精选表优先、诊断导出脱敏，以及八达通偏移回退/澳门通/悠游卡/T-money/Suica/EZ-Link 协议解析。当前 148 个测试（19 个类，含 `UpdateCheckerTest`），三 flavor 各 0 失败；正式版只断言三家银行（中行/建行/工行）的产品名，预览版与开发版断言 1,215 行产品名/等级与全球 BIN 资源确实被打包。
- 理由：模拟器没有 NFC，仪器化测试也读不到真卡；假传输能精确构造边界和错误路径；测试运行快、可离线。
- 放弃：依赖模拟器 NFC 的仪器化测试；把真实卡 APDU 直接写进仓库（隐私）。
- 重新评估：引入真实卡采集文件时，先脱敏并只保留协议字段；不要把完整 PAN、证件号、照片提交进仓库或测试资源。

#### D11 证件照另存使用 SAF，不申请存储权限

- 决策：证件照另存走 `ActivityResultContracts.CreateDocument("image/jpeg")`，由用户选择目标位置；应用只写入用户选中的 JPEG，不声明存储权限。
- 理由：Android 10+ 的分区存储已足够；证件照是高敏感数据，不应让应用获得整盘/相册访问权；与“只读、离线”的最小权限原则一致。
- 放弃：`MediaStore` 直接写相册、`WRITE_EXTERNAL_STORAGE`、固定应用目录后要求用户手动找文件。
- 重新评估：需要批量导出或相册集成时再评估 `MediaStore`；不要为单张照片扩大存储权限。代码：`ResultScreen.kt:119-127`、`247`。

#### D12 主题用 `AppPalette` token 化，夜间模式跟随系统/手动切换

- 决策：`Theme.kt` 定义浅色/深色两套 `AppPalette`，通过 `staticCompositionLocalOf` 提供；旧的 `Ink`/`Pine`/`Paper` 等名字保留为 `@Composable @ReadOnlyComposable` 属性，屏幕代码几乎不改。`ThemeMode`（SYSTEM/LIGHT/DARK）存 SharedPreferences；`MainActivity` 按最终明暗重新设置系统栏，另有 `values-night/themes.xml` 兜底启动窗口。
- 理由：原界面 60 余处硬编码色；只换 `darkColorScheme` 会出现浅色卡片叠白字、状态栏图标不可读。保留旧 token 名能把改动集中在主题层。
- 放弃：仅依赖 Material `colorScheme`；为每个页面写两套颜色；动态取色（Material You）。
- 重新评估：新增颜色必须同时加到浅色与深色 `AppPalette`，不要在屏幕里写死 `Color(0xFF...)`。这些 token getter 只能在 `@Composable` 里读，非 Composable 工具函数要显式传色。代码：`Theme.kt:20-164`、`SettingsStore.kt`、`MainActivity.kt`、`SettingsScreen.kt`。

#### D13 换乘/免费/清晨是“推断标记”，不是已确认的城市优惠规则

- 决策：`TransactionFlag` 有 FREE、TRANSFER、FREE_TRANSFER、DAWN、NIGHT；`inferTransactionFlags` 在展示时按卡内记录重新计算：仅统计地铁/公交/轮渡的消费；05:00–06:59 为清晨、22:00 以后或 05:00 前为夜间；同一天、不同交通方式、间隔 0–90 分钟记为换乘；金额为 0 记为免费/免费换乘。UI 在标记后统一显示“推断”，交易区副标题也注明“换乘/时段为推断”。
- 理由：T-Union 0x18 只有金额/类型/终端/日期时间，没有换乘或折扣字段；没有真实记录时给出“换乘优惠”“月度累计优惠”会误导用户。推断标记能先满足“看得见”的需求，同时保留校准空间。
- 放弃：直接实现各城市换乘优惠/免费换乘/月度累计规则；把 TripReader 的混淆逻辑照搬。
- 重新评估：等用户提供真实 T-Union 记录与同卡 TripReader 截图后，把城市规则做成可测试的策略表；不要再往推断函数里堆城市特例。标记在展示时重算，旧历史/卡包 JSON 不需要迁移。代码：`TransactionFlags.kt`、`Common.kt:202-290`、`ResultScreen.kt:160-170`。

#### D14 诊断导出走 SAF，卡号类字段统一脱敏

- 决策：结果页“导出”生成纯文本诊断报告，通过 `ActivityResultContracts.CreateDocument("text/plain")` 让用户选位置；导出前弹窗说明会包含原始文件和 APDU。卡号、应用序列号、PAN 类字段与 `sensitive` 字段用 `Hex.maskNumber` 脱敏，原始 APDU/原始文件仍按诊断目的保留。
- 理由：用户需要把真实卡记录发给开发者校准算法，但不应直接暴露完整 PAN；SAF 不需要存储权限，符合最小权限。
- 放弃：自动写入固定目录、申请存储权限、上传到服务器。
- 重新评估：若以后导出需要包含完整 PAN，必须单独确认并默认关闭；不要把脱敏逻辑散落到 UI，保持 `DiagnosticExport.kt` 单一入口。注意原始 APDU 仍可能反推出卡号，导出文件末尾有明确提醒。代码：`DiagnosticExport.kt`、`ResultScreen.kt:136-150,478-510`、测试 `DiagnosticExportTest`。

#### D15 检查更新：从“对比内置版本号”升级为双路 HTTPS 清单（已被 D33 取代）

- 原决策：1.4.0–1.7.0 期间，设置页“检查更新”只把 `BuildConfig.VERSION_NAME/CODE` 与内置常量比较，并说明应用没有网络权限、请从原安装渠道更新。
- 理由：当时不破坏“无 INTERNET”的产品边界，也比“点了没反应”诚实。
- 当前状态：用户已提供官方域名与 GitHub 仓库并明确要求双路检查，1.8.0 起改为 D33 的实现；内置常量与“无法在线检查”文案已删除。保留本条只为解释历史与旧截图，不要再按本条改回离线提示。
- 重新评估：联网检查的边界见 D1/D33；不要把自动检查、应用内下载或卡片数据上传重新加回来。`UpdateChecker` 的网络请求只读 JSON 版本清单。

#### D16 交通联合 + 银联双应用卡采用合并视图

- 决策：读卡顺序固定为 T-Union EP/EC → CityUnion → EMV/PBSE；`EmvReader.filterApps` 排除 `A000000632*` 与城市一卡通 AID，避免把交通应用当银行卡重读。两边都有身份时 `combineTransitBank` 合并为 `CardCategory.DUAL`，协议取并集，钱包/交易取并集，卡片信息追加“另含应用 / 银行卡号（脱敏）/ 银行卡有效期”。
- 理由：一张卡同时带交通与银行应用时，用户主要看交通余额与记录，但不能丢银行卡信息；只有一个银行应用时不加切换器，避免出现两份重复视图。
- 放弃：默认显示银行身份；为“交通 + 单个银行应用”做双视图切换；把两个应用拆成两份报告。
- 重新评估：只有多个银行应用时才生成 `CardVariant` 切换器（如万事达 + 银联双标）。若真机上银行应用被交通读取挤占时间，先看警告“读卡时间已用尽”，再评估给 EMV 预留固定时间。测试：`CardReaderTest.readsTransitAndUnionPayDualApplicationCard`（合成卡，非真机）。代码：`CardReader.kt:69-80,123-181,225-235`、`EmvReader.kt:104-170`、`ResultScreen.kt:851-855`。

#### D17 交通联合 + 城市一卡通双通道：合并阅读，交易按 TU/CU 标注

- 决策：读卡顺序仍是 T-Union EP/EC → CityUnion → EMV；`ReadSession.transitIdentities` 按协议保留每一份交通身份。两边都有身份时 `combineTransitChannels` 合并为单份 `TRANSIT` 身份：协议取并集，字段追加“另含交通应用 / 另含应用类型 / 副应用序列号（脱敏）/ 另含应用城市 / 另含应用有效期 / 交易通道（TU 交通联合 · CU 城市一卡通）”，并追加说明双通道已合并。交易记录仍全部合并展示，`TransactionInfo.protocol` 决定行首的 TU/CU 徽标；仅当报告里出现一种以上交通通道时才显示徽标（`ResultScreen.kt` 的 `showChannel`）。
- 理由：双标卡的两个应用本来都会被读到，但旧逻辑只保留先读到的 T-Union 身份，副应用的城市/序列号会丢失；用户明确要求“双通道合并阅读并在记录中展示交易通道是 CU 还是 TU”。合并视图避免两张卡式的重复页面。
- 放弃：把 TU 和 CU 拆成两份报告/切换器；只在交易行标注而不展示副应用信息；给单通道卡也加 TU/CU 徽标（会变成噪音）。
- 重新评估：真实双通道卡可能让 22 秒预算更紧；若出现“读卡时间已用尽”，先看告警再决定是否为第二个交通应用预留时间。诊断导出已带每笔交易的通道字段。测试：`CardReaderTest.readsTUnionAndCityUnionDualChannelCard`（`FakeCardTransport` 分层响应，合成卡，非真机）。代码：`ReadSession.kt:41-65`、`CardReader.kt:185-258`、`Common.kt:140,219-260`、`ResultScreen.kt:296,824-837`、`DiagnosticExport.kt:60`。

#### D18 银行卡发卡行/卡种：内置离线 BIN 库推断，不联网

- 决策：打包 npm `bankcard` 3.1.9 的中国银行卡 BIN 数据（MIT License，Copyright (c) 2019 caijf）为 `assets/data/bank_bins.tsv`，并经 `card-bin-db`、`banks-db`、公开汇总与银行公告扩充，现共 7,149 条记录、6,298 个号段、845 个多银行号段；运行时只在本机做 4–10 位最长前缀匹配。命中后把发卡行写进 `CardIdentity.issuer`（标注“BIN 推断”），卡种写进 `cardType`，并在卡片信息里展示 `卡 BIN`、`卡种（BIN）`；号段重复时按卡号长度消歧并标注 `BIN 匹配`，长度不符时标注 `BIN 校验`；未收录时保留 `卡 BIN`（前 6 位）与 `BIN 识别：离线库未收录该卡号段`。电子现金仍显示“电子现金”，发卡行标题改为“银行 · 电子现金”。卡产品名已在 1.5.0 移除（见 D21 反转说明）。
- 理由：芯片里没有发卡行名称，用户要求“通过 IIN 识别银行信息”和“识别 BIN 识别银行卡种名”；离线库能覆盖大部分国内卡，且不破坏“无 INTERNET、只读、本地”的产品边界。
- 放弃：在线 BIN API（需要 `INTERNET`，还会把卡号前缀发给第三方）；把 BIN 结果当权威结论；从 TripReader 复制数据/代码；引入体积更大的国际 BIN 库。
- 重新评估：BIN 数据是第三方静态快照，可能过期、缺行或误标；只用于显示参考，不参与金额/风控/扣款判断。真卡复核时以卡面为准，不一致就记录卡号前 6–10 位（可只记前 6 位）和导出文本。代码：`BankBins.kt:19-80`、`EmvReader.kt:357-394,422-438`、`CardReader.kt:24,81,267-268`、`ReaderViewModel.kt:61`、测试 `BankBinsTest`（8 个）与 `CardReaderTest` 的 3 个 BIN 用例。许可与来源：`assets/data/bank_bins_LICENSE.txt`、`InfoScreens.kt` 隐私页里的 “bankcard 3.1.9 / card_bin 公开整理 / 发卡行公开公告” 署名。

#### D19 设置/关于重排：设置做入口，关于只讲应用本身

- 决策：设置页改为三段——“外观”（主题）、“读卡与数据”（自动保存历史开关、清空读卡历史）、“支持与关于”（支持的卡片与限制、隐私与数据、检查更新、关于卡阅）。关于页只保留品牌、版本/预览标识、协议标签、三条原则和一句定位；标准清单、读写范围、隐私说明、数据来源与许可、法律提醒分别迁到 `SupportScreen` 与 `PrivacyScreen`，从设置页进入。
- 理由：用户反馈“设置太简单、关于太复杂”。从用户视角，设置页应该放能改的选项和明确的入口；关于页只回答“这是什么应用”。把长清单拆成两个按需打开的说明页，既不让设置页变成文档，也不用把隐私/许可删掉。
- 新增功能：`SettingsStore.autoSaveHistory`（默认开，键 `auto_save_history`）；关闭后 `readTag` 不再自动写入历史，结果页仍显示，也可手动保存到卡包。设置页显示历史条数，可在确认后清空，明确提示“我的卡包不受影响”。
- 放弃：把所有说明继续堆在关于页；把全部文档内联进设置页；为了“简洁”删掉隐私、BIN 许可或数据来源；新增联网/账号类设置。
- 重新评估：以后再增加设置项时继续按组添加，保持每行至少 56–64dp 触摸高度；不要把“自动保存历史”默认改成关闭（会破坏现有用户的历史连续性），也不要把清空历史做成无确认的一键操作。代码：`SettingsScreen.kt:57-245`、`AboutScreen.kt:44-138`、`InfoScreens.kt`、`SettingsStore.kt:25-33`、`ReaderViewModel.kt:52,75,130-134,302-311`、`SuperReaderApp.kt:82,137-154`。
- 验证：模拟器已验证浅色/深色、设置滚动、开关跨进程持久化、清空历史确认框（用临时 JSON 历史，验证后已清空）和预览版检查更新弹窗；**没有真机/厂商 ROM/大字体/横屏验证，也没有用真实卡片验证关闭自动保存后的读卡路径**。

#### D20 预览版使用独立包名与版本号

- 决策：`app/build.gradle` 增加 `official` / `preview` 两个 flavor（`dev` 见 D22）。`official` 为 `com.superreader.app`、1.5.0 (9)；`preview` 使用 `com.superreader.app.preview`、1.5.0-preview3 (11)、应用名“卡阅预览版”，并通过 `BuildConfig.PREVIEW` 区分“检查更新”文案、版本角标与产品名开关。三个 flavor 可同时安装，历史/卡包/设置互不共享。
- 理由：用户明确要求“预览版版本号和包名与正式版相独立”。只加 `versionNameSuffix` 仍会覆盖正式版；只改包名又会让版本号混淆。独立 applicationId 同时解决覆盖和数据串用问题。
- 放弃：预览版继续用 `com.superreader.app`；用两个代码库分叉；把预览版伪装成正式版同版本号。
- 重新评估：D33 已完成顺序转正，D34 又重出为正式版 1.6.1 (14)、预览版 1.7.0-preview2 (23)、开发版 1.8.0-dev2 (24)；内置“最新正式版”常量与离线更新提示已被三路清单取代。以后仍必须先提升 `official` 的 versionCode/versionName 再构建正式包；预览包仍是 debug 签名，不能对外称商店正式版。代码：`app/build.gradle`、flavor `resValue`。

#### D21 境内发行的外币单标卡 BIN 与银行定义的卡产品名（已反转：产品名不再显示）

- 原决策：在 D18 的离线 BIN 表上增加第 6 列“卡产品名”，命中时标题显示“发卡行 · 卡产品名”（例如“中国银行 · 长城电子借记卡”），并展示 `卡产品（BIN）`。
- 反转原因：用户反馈预览版里匹配到的“卡产品名”不准，明确要求“预览版的卡产品名匹配不要”。1.5.0 起已移除第 6 列与所有产品名展示；当前标题是“发卡行 · 卡组织+卡种”（例如“中国银行 · 银联借记卡”）。
- 当前状态：`bank_bins.tsv` 固定 5 列（号段、发卡行、类型码、卡种、可选卡号长度），`BankBins.parse` 忽略第 6 列及以后；`BankBinsTest.ignoresExtraColumnsBeyondCardType` 覆盖该行为。2026-10-30 用户反馈“工行和中行匹配卡产品名正常”，但代码中并没有银行定义的产品名；如果用户指的是“发卡行+卡种”标题，那是当前行为；如果要恢复真正的银行产品名，必须重新提供可信数据源并单独确认。
- 保留的数据工作：1.5.0 仍保留此前扩充的境内 Visa/万事达/AMEX/JCB 号段与港澳台号段，只是不再展示产品名。
- 重新评估：只有拿到银行官方产品名与号段的对应表（或用户明确接受低置信度社区数据）时才恢复；不要把 `amosnothing/card_bin` 的产品名字段重新加回，也不要为单张卡手写产品名。

#### D22 开发版独立 flavor 与港澳台三卡实验读取

- 决策：新增 Gradle flavor `dev`（工作区不是 git 仓库，所以没有真正的 git 分支），applicationId `com.superreader.app.dev`、当前 1.6.0-dev8 (18)、应用名“卡阅开发版”、`BuildConfig.DEV=true`；official/preview 的 `DEV=false`，保持原有 ISO-DEP 行为。开发版在 `MainActivity` 中于 IsoDep 缺失后依次尝试 NfcF / MIFARE Classic；`CardReader` 只在 `experimental = BuildConfig.DEV` 时进入 FeliCa/MIFARE 分支或追加澳门通/ T-money / EZ-Link 应用读取。
- 八达通：FeliCa System Code `0x8008`（线上字节 `08 80`，低字节在前）；余额服务 `0x0117`、块 0；前 4 字节大端原始值，cents = `(raw - offset) × 10`；不再按扫描时间选择 offset，默认按新版 500 解析，`raw < 500` 时回退旧版 350（见 D26）。帧格式为 `LENGTH + CMD + IDm(8) + PARAMS`（Android 的 `NfcF.transceive` 不传 SoD/EoD）；读块帧 `10 06 IDm 01 17 01 01 8000`。只读余额，**交易记录未实现**。注意：`OctopusReader.SYSTEM_CODE` 只用于展示/日志/应用 AID，真实射频选择由 Android 的 `NfcF` tag 完成，所以早期写错成 `0x0880` 不会导致“读不到卡”，但常量本身已按 JIS X 6319-4 修正。
- 澳门通（仅 PBOC/ISO-DEP 卡种；MIFARE 版未支持）：ISO-DEP AID `B0C4C3C5CDA8C7AEB0FC`；失败时选择 `414D544A41564143415244`（AMTJAVACARD）后再回选主 AID；基本信息优先取 FCI 内的 `9F0C`，否则 `00 B0 95 00 00`（SFI 0x15）；余额 `80 5C 00 02 04`，余额单位为 0.1 MOP，cents = `raw × 10 - 1000`（先换分再扣 MOP 10 备用金）；交易用 `00 B2 n C4 17` 读 SFI 0x18，最多 10 条。若卡上已有其他交通身份，只并入澳门通钱包/交易并告警，不覆盖原身份。MIFARE Classic 版澳门通的扇区布局没有可验证资料，**没有实现猜测性解析**；支持页已写明只覆盖 PBOC/ISO-DEP 版。
- 悠游卡：MIFARE Classic 1K；扇区 0 块 1 标识为 `0E140001070208030904081000000000`；余额在扇区 2 块 0 的小端 4 字节（整 TWD），加值在扇区 2 块 2，交易在扇区 3 块 1–2、扇区 4/5 块 0–2；记录时间戳为小端 epoch 秒，金额为整 TWD，位置码 1 零售、5 公交、其他按捷运。只尝试公开默认 Key A `FF×6`，认证失败即停止，不做密钥破解。
- 理由：用户要求“再做一个 dev 分支，尝试适配接入八达通，澳门通，悠游卡”；用独立 flavor 隔离未经验证的协议，避免影响已交付的正式/预览包和用户数据。
- 放弃：真 git 分支（工作区非 git 仓库）；在正式版/预览版直接启用新传输；写卡、圈存、密钥破解；八达通交易记录（目前资料不足）；为三卡新增网络权限或云端解析。
- 重新评估：三卡均**未在真实卡片上验证**；若用户实测失败，先保留卡类型、IDm/UID、原始 APDU 或 MIFARE 块与告警，再改解析。澳门通备用金、悠游卡记录布局来自公开资料与样本，可能因卡版/城市不同而变化；不要为单张卡臆造字段。代码：`FelicaFrames.kt`、`FelicaChannel.kt`、`OctopusReader.kt`、`MacauPassReader.kt`、`EasyCardReader.kt`、`NfcFTransport.kt`、`MifareClassicTransport.kt`、`CardReader.kt:41-70,101-116`、`MainActivity.kt:133-151`。测试：`FelicaFramesTest` 6 个、`OctopusReaderTest` 6 个、`MacauPassReaderTest` 3 个、`EasyCardReaderTest` 3 个；三 flavor 共 120 个测试全部通过。构建：`dist/SuperReader-1.6.0-dev8.apk`；包名/版本/权限用 `aapt dump badging/permissions` 核验，当时仅 NFC 权限。
- 后续变更（D33）：六张实验卡随预览版晋升进入三个 flavor，读取门控由 `BuildConfig.DEV` 改为 `BuildConfig.EXPERIMENTAL`；三 flavor 的 Manifest 都增加 `INTERNET`，但仅用于手动更新检查，开发版另用于手机读卡桥接。正式版 1.6.0 只保留三家银行产品名，不加载全球 BIN 表。

#### D23 开发版新增 T-money / Suica / EZ-Link，并补东莞银行（国际）港卡 BIN

- T-money（韩国，KS X 6924）：ISO-DEP AID `D4100000030001`；余额 `90 4C 00 00 04`，4 字节大端韩元；交易记录读 SFI 4，记录类型 1 为乘车、2 为充值，BALEP/NTEP/票价/终端/BCD 时间戳按公开规范解析；purse info 标签 `B0` 解析卡号（CSN）、发卡日、到期日、用户码等。只读，不写卡。
- Suica（日本，FeliCa System Code `0x0003`）：先用 `0x008B` 属性块读余额（偏移 11 的小端日元），再用 `0x090F` 读最近 20 个历史块；由于 NfcF 帧只有 1 字节长度、响应不能超过 255 字节，按 14 块分片读取。历史按“新→旧”解析日期/线路/站点/余额，票价 = 上一条余额 − 本条余额；最旧一条没有上一条余额，跳过而不是显示 ¥0。八达通的 `0x0117` 余额服务优先，未命中才尝试 Suica。
- EZ-Link / NETS FlashPay（新加坡，CEPAS）：选择文件 `4000`；余额 `90 32 03 00 00`；历史首条 `90 32 03 00 01 00 00`、后续 `90 32 03 00 01 NN 00`。钱包解析版本/状态/24 位有符号余额/CAN/CSN/有效期/创建日/记录数/最后一笔；历史 16 字节记录解析类型、24 位有符号金额、纪元秒（1995-01-01 Asia/Singapore）和 ASCII 用户数据；类型 48 地铁、49 巴士、117/3 充值、118 巴士退款、1 零售、4 服务费、0xF0/5 创建。
- 东莞银行（国际）港卡 BIN：新增 8 位号段 `54346440`（Mastercard 借记卡，World，香港）与 `62245442`（银联借记卡，香港）。来源是卡圈公开报告（encmasuta 引用 2025-06-18 Mastercard 发卡行 BIN 表更新、DocOfCard 持卡人投稿），**不是银行官方公布，也没有真实卡复核**；已在 `bank_bins_LICENSE.txt` 单列来源与置信度。两条记录只用于显示发卡行，不做风控或扣款判断。
- 理由：用户要求“dev 版增加 T-money、Suica、EZ-Link 支持，先查技术规范”，以及“多轮推理寻找适配东莞银行（国际）的港卡 BIN”。三张卡都有公开的余额/记录命令，适合放进 dev 隔离验证；港卡 BIN 在公开数据集里没有收录，只能先用社区报告补上并明确标注。
- 放弃：为 T-money/Suica/EZ-Link 加写卡、充值、密钥破解；读取八达通加密交易记录；把东莞银行（国际）的社区 BIN 当官方结论；为单张卡猜造更多号段。
- 重新评估：三张新卡均只有合成帧测试，必须真卡验收；Suica 的分片大小依赖 NfcF 1 字节长度上限，若真机返回 0x6A82 或无响应，先核对服务码与块号；EZ-Link 的 CAN 前缀和记录类型可能因 NETS FlashPay/新卡版不同而变化；T-money 的 purse info 标签布局可能因卡版不同。港卡 BIN 若真卡不匹配，记录卡号前 8 位并删除/修正对应行，不要为迎合单卡改匹配算法。代码：`TMoneyReader.kt`、`SuicaReader.kt`、`EZLinkReader.kt`、`CardReader.kt`、`Common.kt`、`AboutScreen.kt`、`InfoScreens.kt`；测试：`TMoneyReaderTest` 5 个、`SuicaReaderTest` 5 个、`EZLinkReaderTest` 3 个、`BankBinsTest` 新增 1 个（dev5 补的边界用例见 D24，dev6 的零票价与负余额用例见 D25）。
- 后续变更（D33）：三张卡与 D22 的三张卡一起随预览版晋升进入三个 flavor；开发版独有功能只剩四套配色与手机读卡桥接。

#### D24 dev5 协议复核：常量、余额上限、回退边界与日期自洽

- 背景：用户对六张实验卡做了一次逐项复核，要求按“八达通 System Code → Suica 余额上限/符号 → T-money 韩元显示 → 澳门通 MIFARE → EZ-Link 日期偏移 → 回退边界 → 真卡验证”的顺序确认或修正。
- 八达通 System Code：JIS X 6319-4 的八达通 System Code 是逻辑值 `0x8008`，FeliCa 帧按低字节在前发送 `08 80`。早期代码写成 `0x0880`，已改为 `0x8008`/`"8008"`；`FelicaFramesTest` 的轮询帧断言同步为 `060008800100`，`OctopusReaderTest.systemCodeIsOctopus8008` 锁住该值。**重要澄清**：该常量只用于展示、日志与应用 AID，真实选卡由 Android `NfcF` tag 完成，所以它不是“读不到八达通”的原因；不要据此虚构修复过程。
- Suica 余额上限：`MAX_BALANCE_YEN` 从 50,000 改为 20,000（Suica/PASMO 卡内余额上限），并抽出 `isValidBalance(yen)` 供解析与测试复用；超限时告警“日本 IC 卡余额字段异常（N 日元），未按 Suica 解析”，但仍把卡认作 Suica（`read()` 返回 true），不再继续尝试下一个协议。`SuicaReaderTest.balanceLimitMatchesSuicaCap` 覆盖 0 / 20,000 / 20,001 / −1。
- Suica 金额符号：实现本来就是“票价 = 上一条余额 − 本条余额”，负数记 TOP_UP、正数记 SPEND，金额取绝对值，方向由 `direction` 表达。复核未发现符号 bug；新增 `topUpAndSpendDirectionsFollowBalanceDelta` 用两个历史块分别断言 TOP_UP（100,000 分）与 SPEND（20,000 分），防止以后把方向写反。
- T-money 韩元显示：KRW 在卡内按 `won × 100` 存储，`Hex.money` 先除以 100 再对 KRW/JPY 做整数格式化，所以 `123_400` 分显示为 `₩1,234`。这是既有行为，`formatsWonWithoutDecimals` 锁住格式化，`walletBalanceDisplaysWonAsInteger` 从完整 `CardReader` 路径断言 `balanceWon=1234 → balanceCents=123_400 → ₩1,234`；钱包与交易都经 `Hex.money`，KRW 不再有第二套格式。
- 澳门通卡种范围：明确只做 **PBOC/ISO-DEP 卡种**；`MacauPassReader` 类注释写明 MIFARE 版未实现，支持页保留“当前只覆盖 PBOC/ISO-DEP 版澳门通，MIFARE 版尚未支持”。没有找到可公开验证的 MIFARE Classic 版澳门通布局，**没有**新增猜测性解析器。若用户手上是 MIFARE 版，先收集 UID/扇区数据再决定是否立项。
- EZ-Link 日期：偏移保持公开资料的 `[24..25]` 失效日、`[26..27]` 生效日（1995-01-01 起的天数），但真卡未核验。新增自洽保护：失效日早于生效日时两栏都不显示，并告警“CEPAS 钱包的失效日早于生效日，日期字段未展示”；`EZLinkReaderTest.suppressesDatesWhenExpiryPrecedesCreation` 覆盖。
- 回退边界：`OctopusReader`、`SuicaReader`、`MacauPassReader`、`TMoneyReader`、`EZLinkReader` 的 `read()` 现在返回“本协议是否已选中/认领”，`CardReader` 只在这个标记为 false 时才尝试下一个协议。余额字段异常只告警、不回退，避免一张 T-money 被误当 EZ-Link。`TMoneyReaderTest.tMoneyClaimStopsFallbackToEzLink` 与 `MacauPassReaderTest.macauClaimStopsFallbackToTMoney` 覆盖。
- 放弃：把 System Code 常量硬塞进 `NfcF.transceive`（会与 Android tag 选择冲突）；放宽 Suica 上限以“兼容”旧测试；为 EZ-Link 猜新的日期偏移；为澳门通 MIFARE 臆造布局；用“已有交通身份”继续做回退判断。
- 重新评估：真卡若显示“读到了卡但余额/日期为空”，先看告警与原始帧，不要先改回退逻辑；CEPAS 日期顺序需真实卡或官方样本确认后才能去掉自洽保护。代码：`OctopusReader.kt`、`SuicaReader.kt`、`TMoneyReader.kt`、`EZLinkReader.kt`、`MacauPassReader.kt`、`CardReader.kt`、`InfoScreens.kt`；测试：`OctopusReaderTest` 6 个、`SuicaReaderTest` 5 个、`TMoneyReaderTest` 5 个、`EZLinkReaderTest` 3 个、`MacauPassReaderTest` 3 个。

#### D25 dev6 复核补丁：负余额、零票价与字节序

- 背景：用户复核 D24 后提出 A/B/C/D 四项：八达通 `raw < offset` 可能产生负余额；Suica `fare = 0` 的金额/标题语义未明确；T-money 与澳门通记录字段的字节序未在注释中写死。
- 八达通负余额保护（**已被 D26 取代**）：dev6 的 `parseBalance` 先按扫描时间选 `offset`，`raw > 100000 || raw < offset` 返回 `null`；`raw == offset` 返回 0。该策略会把旧卡低余额误判为异常，dev7 起改为 `raw < 500` 回退 350，见 D26。
- Suica 零票价：`fare == 0` 且不是充值/物贩/巴士时，标题改为“日本铁路进出站”，金额保持 0、方向保持 `OTHER`，不再显示成“乘车消费 0 元”；物贩仍为“Suica 购物”，巴士仍为“日本公交乘车”。`SuicaReaderTest.zeroFareRecordIsNotShownAsSpend` 覆盖。
- 字节序：`TMoneyReader` 注释写死记录内余额/金额均为大端；`MacauPassReader` 在交易金额处注明 `[6..9)` 为大端、单位 0.1 MOP。两者仍用 `Hex.long`（大端）读取，未改解析逻辑。
- 版本与交付：dev flavor 提升到 `1.6.0-dev6` (16)，重新构建 `dist/SuperReader-1.6.0-dev6.apk`（11,735,398 字节，MD5 `4a33d96715e4bf49b8a9d8fbbf8bc6f4`，SHA-256 `f941bcf03bc866a875f4e1d38d5a12bb01939270c4f12f3944bcdd56e940e32c`）。dev5 生成于 17:08:30，KRW 测试与注释改动在其后，且本次 A/B 改了运行逻辑，因此 dev5 不再作为当前包。
- 重新评估：关于“偏移按扫描时间选择会让旧卡读空”的担忧已在 D26 修正；真卡验收时若八达通余额为空，仍先看原始块前 4 字节与告警，不要直接把偏移改小。

#### D26 dev7 修正八达通偏移选择：默认 500，raw < 500 回退 350

- 背景：用户复核 dev6 指出，用扫描时间决定 offset 是确定性错误：2017 年前发行且未更新的旧卡今天扫描必然走 500，`raw < 500` 直接判空，`raw >= 500` 则少算 HK$15.00。
- 决策：移除 `clock` / `OFFSET_CHANGE_MS` / `balanceOffset`；`OctopusReader.decodeBalance` 统一默认新版 500，`raw < 500` 时按旧版 350 重算并返回 `legacyFallback = true`；只有 `raw < 350` 或 `raw > 100000` 才判为不可信。结果页“余额偏移”显示“HK$5.00（新版默认）”或“HK$3.50（旧版回退）”，钱包备注与告警同步写明回退。
- 残留歧义：卡内无可读发行日期/版本字段，`raw >= 500` 的旧卡仍可能低 HK$15.00；`raw < 500` 的新版负余额卡会被回退解析成非负值。两类情况都披露，不宣称已完全消解：`raw >= 500` 不走告警，而是在卡片头部身份备注与“卡片信息 → 偏移说明”里以中性提示写明“旧卡若未更新，可能低 HK$15.00”；`raw < 500` 的回退同时写“偏移说明”和告警。
- 测试：`OctopusReaderTest` 保持 6 条，覆盖 500/512 新版、400/350/349 旧版边界、短块/超大值拒绝，以及“当前扫描时间 + raw 360 仍回退为 HK$1.00”和“raw 502 走新版 HK$0.20”；两条分支都断言“偏移说明”与身份备注包含 HK$15 歧义提示，新版分支还断言始终可见的钱包备注含“新版 500”。三 flavor 仍为 117 个测试。
- 版本与交付：dev flavor 提升到 `1.6.0-dev7` (17)，构建 `dist/SuperReader-1.6.0-dev7.apk`（11,735,398 字节，MD5 `03c18059790d917a03eb671f370b5c5f`，SHA-256 `7366122bb1f20c6b9501538bc9aa3f10c0da6f031aa36ada38dd934d025599c7`）。dev6 保留回滚。
- 重新评估：若拿到可读的发行日期/版本字段或真实旧卡样本，再替换 `raw` 启发式；真卡验收时先看原始块前 4 字节、结果页“偏移说明”与告警，不要为单张卡手动改 offset。

#### D27 官网只发正式版；三家银行产品名只进预览/开发版

- 背景：用户要求“这些删掉，网站打包正式版，软件方面预览版和开发版加入之前的 bin 匹配卡产品名，但仅限中行建行工行”。原句“这些”没有点名，按上下文解释为站点上的预览版/开发版下载入口与六张实验卡宣传；应用内的预览/开发 flavor、实验读卡代码和 `dist/` 旧包都保留，不删除。
- 站点：`site/downloads/` 只留 `SuperReader-1.5.0.apk`；`site/data/releases.json` 只保留 `stable` 渠道；预览/开发下载按钮、实验卡介绍从 `index.html`/`app.js` 移除；`check-site.mjs` 明确拒绝非 `stable` 渠道。被移出的站点 APK 副本在 `.tmp/removed-site-apks/`，`dist/` 原件未动。站点**仍未部署**，也没有初始化 git。
- 产品名（版本控制）：只在中国银行、中国建设银行、中国工商银行三家恢复。`bank_products.tsv` 只放在 `app/src/preview/assets/data/` 与 `app/src/dev/assets/data/`（各 268 行），不进 `main`；`BankBins.fromAssets(application, includeProductNames = BuildConfig.PREVIEW || BuildConfig.DEV)` 且硬白名单 `PRODUCT_BANKS = setOf("中国银行","中国建设银行","中国工商银行")`。其它银行即使表里有产品名也不显示；正式版没有资源文件，`BuildConfig` 也不含产品名开关，行为与 1.5.0 相同。
- 展示：只有命中三家银行且产品名非空时，标题才从“发卡行 · 卡组织+卡种”变成“发卡行 · 卡产品名”，并显示 `卡产品（BIN）`；卡片信息仍保留 `卡 BIN`、`卡种（BIN）` 与匹配/校验标注。清单来源与许可仍沿用 D18/D21 的离线数据口径，不新增网络。
- 交付：预览版 `1.5.0-preview3` (11)、开发版 `1.6.0-dev8` (18)；两家都只改了产品名资源与门控，协议解析没有改动。三 flavor 各 120 个测试通过。
- 放弃：把产品名放回正式版；对全部银行展示产品名；为单张卡手写产品名；删除 `dist/` 历史包；在站点继续提供预览/开发下载。
- 重新评估：产品名是离线数据推断，**没有真卡逐一核对**；若用户实测三家银行仍有错，先核对卡号前 6–10 位与表行，再决定是否收窄到更短号段或暂时关闭该行。不要因为一张卡把白名单扩到第四家银行；若以后要扩大范围，必须单独确认并补测试。
- 后续变更（2026-10-31 晚）：用户要求“网页上架预览版，跨平台一堆描述删掉”，本决策中“站点只留正式版”的部分已被 D29 取代；预览版重新上站，开发版仍不上站，三家银行产品名门控不变。
- 后续变更（2026-10-31 晚，D32）：用户要求开发版补全卡产品名，dev 的白名单限制已移除并扩到 162 家银行、1,163 个号段；当时预览版仍只保留三家银行，正式版不加载产品名资源。
- 后续变更（2026-10-31 晚，D33）：版本顺序晋升后，正式版承接三家银行产品名，预览版与开发版承接全量产品名与全球 BIN；本决策的“开发版独占全量产品名”状态已结束。

#### D28 dev 主题、Windows 品牌与手机桥接、Web NFC 实验

- 背景：用户要求“之前四个风格宣传图的风格做成主题放进 dev 分支，原有的 dev 迭代为预览版，更新一下网站……Windows 端做一下安卓稳定版的风格统一……dev 分支加一个调用安卓手机作为读卡器的功能，最后看看能不能单独开发网页版……新版本先给我测试不要急着覆盖到网站”。
- 版本拆分：预览版 `1.6.0-preview1` (12) 承接原 dev 的六张实验卡与三家银行产品名；开发版 `1.7.0-dev1` (19) 在预览版之上加入主题、桥接与开发标识；正式版保持 `1.5.0` (9)，站点与 `releases.json` 都不改。两个测试包只复制到 `dist/` 交付用户，**没有上传站点**。
- dev 主题：把四张宣传图的视觉语言做成 `BRAND` / `BUSINESS` / `TECH` / `DEEPSEEK` 四套风格 × 浅/深共 8 组配色，token 覆盖约 40 个语义色，并分别调整字体、圆角、氛围与 `BrandMark`。主题选择只在 `BuildConfig.DEV` 下可用；正式版与预览版强制 `BRAND`，避免主题代码影响稳定包。
- Windows 手机桥接（仅 dev）：Android dev 前台开启局域网 HTTP/1.1 服务，端口 `8848–8857`，8 位 token，只接受 GET `/status`、`/scan`（30 秒长轮询）、`/last`；仅 loopback / 站点本地地址，只返回脱敏诊断文本，**不接收或转发 APDU**。Windows dev 用 `PhoneBridgeClient` 拉取结果，无 PC/SC 读卡器时也能借手机 NFC 做只读演示。桥接需要 `INTERNET`，因此该权限只存在于 dev Manifest。
- Windows 品牌：1.1.0-preview2 / dev1 统一松绿 `#0B6B5D` + 琥珀 `#B45309` + 纸白配色，加入品牌标、卡片与自定义 `PillButton`（Swing 系统 LAF 会忽略 `setBackground`，所以自绘圆角按钮），对话框结果区改用中文字体避免豆腐块。
- Web：Web NFC 只提供 NDEF，读不了 ISO 7816 / FeliCa / MIFARE Classic，完整交通卡/银行卡/护照网页版不可行；交付 `site/lab/web-nfc.html` 只读实验页（NDEF 文本、网址、MIME、Smart Poster）。真实标签验证需要 Android Chrome + NDEF 标签，当前只用模拟记录验证渲染。
- 放弃：把测试包放上站点；让正式版/预览版携带主题或 `INTERNET`；在桥接里转发 APDU 或写卡；用 WebUSB/WebHID 冒充“手机贴卡网页版”。
- 重新评估：主题需要真机验收深色对比度；桥接需要真实手机 + 卡片联调；Web NDEF 需要真实标签。三者都不能用模拟器或模拟记录替代真机结论。
- 后续变更（2026-10-31 晚）：用户要求网页上架预览版并删除跨平台描述，本决策中“站点与 releases.json 都不改、测试包不上站”的即时状态已被 D29 取代；dev 仍不上站，Windows/iOS/Web 产物保留。
- 后续变更（2026-10-31 晚，D30）：用户认为主题卡片占位过大、风格不正式，dev 主题入口已收进设置弹窗，四套风格改为纯配色并重命名为松绿/墨绿/深青/天青；本决策中“分别调整字体、圆角、氛围与 `BrandMark`”的做法已撤销。

#### D29 站点上架预览版并移除跨平台描述

- 背景：用户要求“网页上架预览版，跨平台一堆描述删掉”。解释为：正式版保持不动，新增预览版下载与版本检查；主站不再介绍 Windows/iOS/Web 跨平台内容，但底层产物和 NDEF 实验页不删除。
- 站点：`site/data/releases.json` 增加 `preview` 渠道（`packageName: com.superreader.app.preview`、`experimental: true`、1.6.0-preview1 / 12），`site/downloads/` 增加 `SuperReader-1.6.0-preview1.apk`（11,804,149 B，SHA-256 `ea44ce203fca555dfdaac192b4949b93d4f955fc13233dc601d71083632719f1`）。首页改为两个下载面板，预览面板标明独立包名、测试签名、六张实验卡未真卡验证、八达通无交易记录、悠游卡只试公开默认密钥。
- 更新检查：新增渠道选择；只在同一渠道内比较 versionCode，避免把 `com.superreader.app` 的 9 与预览包 12 直接比较；`localStorage` 同时保存 versionCode 与渠道。`check-site.mjs` 要求恰好存在 `stable`/`preview` 两个渠道，并继续校验 APK 大小/ZIP 头/SHA-256。
- 移除：`#platforms` 区、导航“跨平台”、开发进展里的 Windows/Web 卡片、页脚 Web NFC 与平台报告链接、网页版 FAQ、隐私说明中的手机桥接段落。`site/lab/web-nfc.html` 保留为未列入导航的直接 URL 实验页，仍由 `check-site.mjs` 校验。
- 边界：开发版仍不上站；正式版 1.5.0 未改；站点仍是本地静态文件，**未部署、未初始化 git**。预览版六张实验卡仍**没有真卡验收**，测试签名的 debug APK 不是商店包。
- 放弃：用预览版替换正式版；把开发版也放上站；跨渠道比较 versionCode；为了“跨平台”保留主站入口；删除 NDEF 实验页。
- 重新评估：拿到真机验收结果前，不把六张实验卡写成“已适配”；若用户要求公开预览版，需先确认实验风险已知，再执行 Pages 发布。
- 后续状态（2026-10-31，D33）：站点已部署到 GitHub Pages，公开仓库已建立；但自定义域名 DNS 未配置，`zsof-rui.github.io/SuperReader/` 会 301 到未解析域名。

#### D30 dev2 主题收敛为四套正式配色，入口收进设置菜单

- 背景：用户反馈“主题风格做的太大了”，要求整合进设置菜单、恢复原有空间秩序，并把主题改成正式的颜色名称，明确否定“DeepSeek 娘”这类不正经命名。
- 入口：删除设置页顶部 2×2 主题卡片，改为“外观”面板内一行“主题颜色”，点击后弹出 `AlertDialog` 选择；四套配色各显示名称、说明与三个代表色，选中项打勾。选择后立即生效并关闭弹窗。
- 命名：`BRAND` 松绿（默认 · 松绿与琥珀）、`BUSINESS` 墨绿（深绿与黄铜）、`TECH` 深青（深色底与青色高光）、`AZURE` 天青（浅蓝与薄荷）。旧偏好值 `DEEPSEEK` 读取时映射为 `AZURE`，不会回落到默认。
- 视觉：主题只改颜色。四套统一使用 `AppTypography` 与 `AppShapes`；删除 `BusinessTypography`/`TechTypography`/`DeepSeekTypography`、三套自定义圆角、`ThemeAtmosphere` 背景装饰，以及按主题切换字距/字形的 `BrandMark`。`BrandMark` 仍随调色板换色，但结构一致。
- 版本与交付：dev flavor 提升到 `1.7.0-dev2` (20)，产物 `dist/SuperReader-1.7.0-dev2.apk`，11,804,177 字节，SHA-256 `59c43b867a0bc12382207b02430d936ee11603d0b3f6fe50ecba6ec054aceb86`；dev1 保留回滚。正式版 1.5.0 与预览版 1.6.0-preview1 未改，继续强制松绿。
- 验证：`assembleDevDebug` 与 `testDevDebugUnitTest` 通过；模拟器确认设置页首屏只剩“外观”，弹窗列出四套配色，并检查了松绿深色、墨绿深色与松绿浅色的界面；**未做真机验收**。
- 放弃：拟人化/动漫化主题名；按主题切换字体、圆角、背景氛围或品牌标造型；设置页顶部大面积主题预览；把主题开放给正式版或预览版。
- 重新评估：若后续还要增加配色，只加调色板与正式色名，不恢复字体/形状/装饰差异化；真机重点确认深色模式下松绿与墨绿的可读性。

#### D31 GitHub 仓库整理与 Windows 测试版下载

- 背景：用户问“网站为什么没有电脑版，另外 GitHub 仓库应该放哪些东西”，随后说明桌面有 GitHub Desktop 并要求“直接开干”。解释为：把现有源码整理成可发布仓库，同时在站点补一个 Windows 测试版下载入口；不恢复完整的跨平台对比区。
- 仓库：新增根 `README.md`（版本矩阵、构建命令、权限边界、发布说明）、`LICENSE`（原创代码与文档保留所有权利，第三方条款另列）、`THIRD_PARTY_NOTICES.md`、`.gitattributes`，并生成 Gradle Wrapper 8.9。`.gitignore` 排除 `dist/`、`.tools/`、`.gradle-home/`、`.tmp/`、签名文件、根目录第三方 APK/PDF、`tripreader-data-master/`、含第三方角色形象的宣传素材。`gradle.properties` 删除本机代理配置，CI/Release 中对应的代理清理步骤也一并移除。
- 站点：下载区新增 Windows 面板，发布 `SuperReader-Windows-1.1.0-preview2-r2.zip`（23,709,516 B，SHA-256 `8021fd016e19af19b9a3bd3c2ac88534f44206449e65b8e5e701c95b1dd6c20e`；仅更新包内 README 到 dev2），并明确标注“无代码签名、未真卡验收、需要 PC/SC 读卡器”。Windows 不写入 `releases.json`，不参与 Android 版本比较；Android 两个通道与正式版/预览版 APK 未改。
- 二进制策略：为让 GitHub Pages 首次部署即可下载，当前 `site/downloads/` 随仓库提交正式版 APK、预览版 APK 与 Windows ZIP；后续版本建议上传 GitHub Releases，并让 Pages 从 Release 拉取，避免版本历史持续膨胀。`dist/` 继续只留在本机。
- 许可边界：原创代码采用“保留所有权利”，不默认授予再分发权；BIN 表的 `bankcard`/`card-bin-db` MIT、`banks-db` CC BY 4.0 与 `card_bin` 无明确许可证的风险继续保留在 `bank_bins_LICENSE.txt` 和 `THIRD_PARTY_NOTICES.md`。第三方 APK、规范 PDF 与 DeepSeek 娘同人素材不进入公开仓库。
- 验证：`node scripts/check-site.mjs` 通过；本地初始化 `main` 分支并提交，未推送、未创建远端、未部署 Pages。Windows 包仍未在真实读卡器与真实银行卡上验收。
- 放弃：把 Windows 加进 Android 更新清单；恢复完整跨平台对比区；把 `dist/`、第三方 APK/PDF、同人素材或签名文件提交到仓库；替用户选择开源许可证。
- 重新评估：Windows 完成真卡验收并获得代码签名后，再考虑独立下载通道；若之后发布频率上升，优先把 `site/downloads/` 的大文件迁到 Releases。
- 后续状态（2026-10-31，D33）：本地仓库已推送为公开仓库（仅站点/文档/参考资料/安装包快照），Pages 部署成功，Release `v1.6.0` 已创建；完整源码仍未公开。

#### D32 dev3 补全卡产品名并增加全球 BIN 兜底

- 背景：用户要求“开发版补全卡产品名，另外补充全球卡bin匹配”。解释为：只改开发版，预览版维持三家银行，正式版完全不变；新增数据用于开发参考，不宣称官方或权威。
- 产品名：移除 `BankBins` 里的三家银行硬白名单，`app/src/dev/assets/data/bank_products.tsv` 扩到 1,163 行、162 家银行（如招商 `622588 一卡通`、工行 `622202 E时代卡`）。预览版资源文件保持三家银行 268 行不变，正式版没有产品名资源。生成方式：以精选表 `bank_bins.tsv` 的号段/银行名为准，从既有 6 列中间表按“前缀 + 归一化银行名”匹配产品名，0 条跳过。
- 全球 BIN：新增 `GlobalBankBins`，把 `card-bin-db` 1.0.2 `bindb/bincheck.csv` 压成“元数据字典 + 排序的 6 位 BIN 索引”：131,926 个 BIN、56,652 条元数据、41 个卡组织、213 个国家/地区，约 5.9 MB 资源。运行时二分查找，只读 6 位；负元数据编号预留给同号段多发行方（本次数据为 0 条）。精选表先查，只有未命中才落到全球表，避免覆盖中国内地/港澳台既有结果。
- 过滤：排除中国内地、香港、澳门、台湾（由精选表覆盖）、UATP/私有标签/EBT/加油卡/积分/PayPal 等非银行卡、银行名明显是处理机构/占位符的行，以及与精选表冲突的 6 位号段；卡组织采用允许列表。普通 6 位 BIN 原样保留，范围型记录最多展开 2,000 行，避免运行期对象膨胀。
- 展示：`BankBin` 增加卡等级、卡组织、国家代码/名称、`global` 标记。结果页新增 `卡等级`；当 EMV 未给出卡组织且 BIN 有值时显示 `BIN 卡组织`；全球命中显示 `BIN 来源 = 全球公开库（开发版）`，发卡行标题标注“（全球 BIN 推断）”；EMV 无发卡国时用 BIN 国家兜底并显示 `BIN 发卡地`。同号段多发行方时提示“该号段对应多个发行方，已显示其中一个”，与精选表的长度消歧提示区分。
- 许可与署名：全球表沿用 `card-bin-db` 的 MIT（Copyright (c) 2025 checkv4，数据整理自 BinCheck）；产品名主要来自无明确许可证的 `amosnothing/card_bin` 与发卡行公告，仅开发版实验使用并保留可移除声明。`bank_bins_LICENSE.txt` 新增第 7、8 节，`THIRD_PARTY_NOTICES.md` 与关于页同步。全球表不进入正式版/预览版，不新增网络请求。
- 版本与交付：dev flavor 提升到 `1.7.0-dev3` (21)，产物 `dist/SuperReader-1.7.0-dev3.apk`，13,732,615 字节，SHA-256 `622c039299c268dc5cdac1a735e9216f0cd4fc9d4bb509eec464870adf74c797`；dev2 保留回滚。预览版 1.6.0-preview1 与正式版 1.5.0 未重建、未改行为。
- 验证：三 flavor 各 124 个测试、18 个类、0 失败；官方/预览/开发 APK 均构建成功。dev3 包含三个开发版数据资源，official 不含产品名与全球表，preview 产品名仍为 12,523 字节；dev3 权限仍为 NFC + INTERNET，签名仍是调试证书。**未做真机 UI、真实银行卡或全球卡产品名验收。**
- 放弃：把全球表放进正式版/预览版；用全球表覆盖精选表；按 4–5 位前缀模糊匹配全球表（误报高）；把全球 BIN 结果写成权威结论；为控制体积而只收录少数国家（会失去“全球兜底”的意义）。
- 重新评估：全球表是 2026-10-31 的静态快照，卡组织/发卡行/国家可能过期或误标；若真卡显示错误，先记录卡号前 6 位与卡面信息，再决定修正元数据或收窄号段，不要为单卡改匹配算法。产品名同理，不得因一张卡扩大或手写数据。
- 后续变更（2026-10-31，D33）：全量产品名与全球 BIN 随 dev3 晋升到预览版 1.7.0-preview1；正式版 1.6.0 只承接三家银行产品名，仍不包含全球表。本决策中“仅开发版”的打包范围已结束；结果页的 BIN 来源文案随后由“全球公开库（开发版）”改为“全球公开库（预览/开发）”，预览版也会命中全球表。

#### D33 版本顺序晋升、官网 + GitHub 双路更新检查与公开仓库边界

- 背景：用户要求“软件加入检查更新，对应路径为 superreader.828696.xyz（GitHub 托管站点域名）后接文件路径，同时加入 GitHub 路径，双路同步检测更新，预览版设置页关于的四个标签卡简化和正式版一样，然后发布为正式版，开发版迭代为预览版”；另要求公开仓库只放网站、文档、参考资料与安装包，**核心代码不放进去**，并按开源项目惯例补齐 README、LICENSE、CONTRIBUTING、SECURITY、行为准则、CHANGELOG 与 issue/PR 模板。
- 版本晋升（严格顺序，不跳版）：原预览版 `1.6.0-preview1` (12) → 正式版 `1.6.0` (13)；原开发版 `1.7.0-dev3` (21) → 预览版 `1.7.0-preview1` (22)；开发版继续迭代为 `1.8.0-dev1` (23)。正式版包含六张实验卡与三家银行产品名；预览版包含 162 家银行产品名与全球 6 位 BIN 兜底；开发版在预览版之上保留四套配色与手机桥接。`official` 的 `UPDATE_CHANNEL=stable`，`preview` 与 `dev` 为 `preview`；开发版不上站。
- 双路更新检查：`UpdateChecker` 在 `coroutineScope` 内对两个来源各起一个 `async`，并发 GET 官网 `https://superreader.828696.xyz/data/releases.json` 与 GitHub `https://raw.githubusercontent.com/ZSOF-Rui/SuperReader/main/site/data/releases.json`；仅 HTTPS，连接 8 秒/读取 10 秒，`HttpURLConnection` 跟随重定向，`User-Agent` 只带版本名与包名。解析时校验 `schemaVersion=1`、目标渠道存在、`packageName` 与当前应用一致、`file` 为不含 `..`/反斜杠/绝对路径的 `.apk` 相对路径，并读取可选的大小与 SHA-256。两条路径都成功时取 versionCode 更高者，相同则优先官网；只有高于当前 versionCode 才提示更新，否则显示已是最新。任一路径失败不影响另一条；两条都失败时 UI 分别列出错误，不伪装成最新。检查只在用户点击时发生，没有后台定时任务。
- 预览版关于页：设置 → 关于由预览版额外标签收敛为与正式版相同的四项——“支持的卡片与限制”“隐私与数据”“检查更新”“关于卡阅”；版本号独立显示为 `1.7.0-preview1 (22)`。
- 公开仓库边界：`ZSOF-Rui/SuperReader` 为公开仓库，只含 `site/`（含 `site/downloads/` 四个 APK 与 Windows ZIP）、`docs/`、`references/`（开源项目与数据来源索引）、`scripts/check-site.mjs`、开源项目标准文件与两个部署工作流；**不包含 `app/`、`windows/`、`ios/` 的核心源码**。站点与文档采用 MIT，APK/ZIP 与核心源码为专有（`APP-LICENSE.md`）；BIN 数据与第三方材料沿用原许可并在 `THIRD_PARTY_NOTICES.md` 署名。本机仍保留完整源码仓库，公开仓库只是发布快照。
- 发布状态：首个发布提交 `9415a28`，最新文档提交 `47a4e49`；Pages 通过 Actions 部署成功，自定义域名已写入仓库设置，但 Cloudflare 侧尚无 `superreader` 的 CNAME，因此域名不解析，GitHub 默认地址会 301 到该未解析域名。GitHub Release `v1.6.0` 附正式 APK 与 `SHA256SUMS`，GitHub 计算的摘要与本地一致。当前网络对 `raw.githubusercontent.com` 有阻断，GitHub 更新路径未能实网验证，官网路径仍是主路径。
- 放弃：跳版晋升（例如直接把 dev3 当正式版）、只保留 GitHub 路径、后台自动检查、应用内下载/安装、把核心源码或第三方 APK/规范 PDF/同人素材放进公开仓库、把 APK 以 MIT 授权、在更新请求里附带卡片数据或设备标识。
- 重新评估：发布新版本时必须同时更新 `site/data/releases.json`、`site/downloads/`、GitHub Release 与公开仓库快照，并确保 `UpdateCheckerTest.shippedSiteManifestMatchesPublishedChannels` 通过；该用例直接读取实际清单，防止代码与站点发布脱节。若以后启用自动检查，必须重新做隐私评估并同步 D1。DNS 配置完成前，不要对用户宣称“官网已可访问”或“更新检查已实网验证”。
- 后续：来源数已由 D34 扩到三路，本条的双路细节作为历史快照保留。

#### D34 Qoder 镜像站作为第三更新源，产物目录独立于公开仓库

- 背景：用户要求“新产物目录呢，部署 qsite，作为第三更新源，然后调用桌面 GitHub Desktop 部署 GitHub 仓库”。目标是在官网 DNS 仍未配置、GitHub raw 在部分网络被阻断时增加一条可用回退路径。
- 决策：新增 `UpdateSource.QSITE`，清单 `https://superreader-update-ch09cuq83vg.qoder.website/data/releases.json`，下载根路径同名；`UpdateChecker` 对三个来源各起一个 `async` 并发请求，任一路成功即可比较，三路都失败才显示失败。版本号相同时按官网 > 镜像站 > GitHub 选择下载地址。
- 产物目录：`dist/qsite/` 只放镜像首页、同一份 `data/releases.json` 与当前正式版/预览版两个 APK，约 24.2 MiB，低于 Qoder Sites 50 MiB 限制；历史包留在 `site/downloads/`，不进入镜像。该目录不提交公开仓库，避免重复占用仓库空间。
- 校验：`scripts/check-qsite.mjs` 对比主站与镜像清单的 versionName/versionCode/file/sizeBytes/sha256，检查 APK 存在、ZIP 头、大小、SHA-256、未被引用的旧包与第三方脚本，并限制总量 50 MiB；脚本已随公开仓库发布。
- 发布状态：Qoder Site 已发布并设为公开，远端清单与本地逐字节一致；正式包 11,837,625 B / `90fed5aa…`、预览包 13,506,766 B / `c11c6d67…` 下载后哈希一致。公开仓库提交 `6767a17` 已推送，raw 清单与正式包哈希复核一致；其后的 `2a786bf` 加入模拟器演示截图、`224cfd4` 加入发布宣传图、`ed58187` 给发布图加官网二维码并修正版本徽章文字、`2118ab7` 将宣传文案改为正式表述并重制（仅文档与图片，卡片数据为演示；源文件在 `docs/visuals/release/`，含离线生成的 `qr-site.svg`；两张 PNG 的二维码在 640px 缩放下用 zxing-cpp 解码通过，当前 banner SHA-256 `d228f8f3…`、poster `72f91e49…`）；GitHub.com 的 DNS 当前间歇超时，推送用 `git -c http.curloptResolve=github.com:443:<已知 IP>` 完成，不修改系统 DNS 或 hosts。
- 放弃：把镜像做成完整站点副本（超出 50 MiB）、把 `dist/qsite/` 提交公开仓库、为镜像单独维护一份不同清单、在镜像上放开发版或历史版本。
- 重新评估：每次发版都要同步镜像清单与最新两个 APK，跑 `check-qsite.mjs` 后重新发布；镜像只应作为回退，不替代官网与 GitHub。新增第四个来源前必须单独评估隐私、超时和 UI 状态展示。

#### D35 回乡证与台胞证：仅开发版实验入口，按 CR/CT 专用机读码解析

- 背景：用户贴出两种证件的能力对照表并要求“加上这两个然后迭代 dev”。两者都是带芯片的 ICAO 电子机读旅行证件，支持被动/主动认证与 BAC/PACE；桌面读卡器项目也把回乡证列入支持范围。此前应用只认 2014 版往来港澳通行证与 2016 版往来台湾通行证（`CN_CARD`，CS/CD 码）。
- 决策：新增 `DocumentKind.HOME_RETURN`（回乡证）与 `DocumentKind.TAIWAN_COMPATRIOT`（台胞证），新增 `MrzFormat.CN_HOME_RETURN`（CR）与 `MrzFormat.CN_TAIWAN`（CT）。解析时在 `CN_CARD` 之前识别 CR/CT；BAC 先试“号码 + 有效期 + 出生日期”的通行证顺序，失败再回退护照顺序；读取 EF.DG1、EF.DG2 与 EF.DG11 附加姓名，不读取指纹等扩展访问控制数据。两个入口与“支持范围”说明只在 `BuildConfig.DEV` 下显示；正式版与预览版的 UI 不变，但若用户在“自动识别”下读到 CR/CT 芯片，仍会按芯片内容显示，并提示所选类型与芯片不一致。
- 机读码布局（来自公开样卡图片，未见公开规范原文）：两个格式均为 3×30。第一行 `CR`/`CT` 后接号码（回乡证 9 位：H/M + 8 位数字；台胞证 8 位数字）、号码校验位、换证/签发次数、有效期（15–20）、有效期校验（21）、性别（22）、出生日期（23–28）、出生校验（29）。第二行为姓名内码字母 + 号码 + 校验位，回乡证 9 位号码时为 30 字符，台胞证 8 位号码时只有 29 字符；`chinesePermitLines` 用第 2 行末位是否为数字判断真实分行，避免把第 3 行首字母吞进第 2 行。第三行为拉丁姓名（台胞证只取前 26 字符，末尾 4 位是号码类代码）。
- 失败边界：布局校验或校验位不匹配时不强行套用新格式，回退到标准 TD1/Raw 解析并在界面提示“机读区校验位不完全匹配”；证件类型以芯片内容为准，不以用户选择为准；新增文案明确标注“实验、尚未完成真卡验收”，不写入“已支持”结论。
- 验证：公开样卡字符串 `CRH1234567830002212119F8108038…` 与 `CT00000000<00262006084F8108038…` 已加入单元测试，覆盖号码、日期、性别、姓名、校验位与证件类型推断；三 flavor 各 143 个测试通过；开发包 1.8.0-dev3 (25) 构建成功，模拟器确认六个证件按钮与“支持范围”两条实验说明，开发版联网提示改为“仅在手动检查更新与局域网读卡桥接时联网”。**没有真实回乡证/台胞证做 BAC 与读卡验收**，模拟器也没有 NFC。
- 放弃：把两种证件放进正式版/预览版；按标准 TD1 解析 CR/CT；按样卡号码前缀硬编码识别；读取指纹、签发记录或写入任何数据；在未真卡验收时宣称“已支持”。
- 重新评估：真卡到手后先看是否能通过 BAC，再核对 EF.DG1 实际行宽、第 2 行是否带尾随 `<`、DG11 姓名与机读区姓名是否一致，以及台胞证第 3 行末尾 4 位代码的含义；若真实芯片使用 90 字符固定布局，需确认 `chinesePermitLines` 的 29 字符分支仍能正确回退。代码：`CardModels.kt`、`EmrtdMrz.kt`、`EmrtdReader.kt`、`DocumentScreen.kt`、`EmrtdTest.kt`。

#### D36 官方证件名、设置合并与港卡/外币卡 BIN 补正

- 背景：用户一次反馈六项问题：回乡证/台胞证按钮使用俗称；证件号码占位里的顿号不美观；设置页入口过多；预览版读东莞银行（国际）香港万事达卡（BIN 543464）显示 0 个支付应用；中信美国运通卡只识别为“美国运通”，且同一张卡出现“储蓄卡 / 借记卡”两个支付应用；信银国际万事达卡（BIN 546099）读不出发卡行；要求按公开借记卡资料补国内外币卡 BIN。
- 决策：
  - 证件：`DocumentKind.HOME_RETURN` 显示名统一为“港澳居民来往内地通行证”，`TAIWAN_COMPATRIOT` 为“台湾居民来往大陆通行证”；开发版两个按钮独占整行，避免与四个短类型两列混排。报告标题与机读码名称同步去掉“（回乡证）/（台胞证）”。号码占位改为“机读区中的号码，如 E12345678 或 H12345678”。
  - 设置：删除独立 `PrivacyScreen` 与 `AppScreen.PRIVACY`，`SupportScreen` 顶部标题改为“支持与隐私”，在支持标准/限制后追加“隐私与数据”小节（联网与权限、本机保存、数据来源与致谢、授权卡说明），设置页只保留“支持与隐私 / 检查更新 / 关于卡阅”。
  - BIN：`54346440` 改为 6 位 `543464`（东莞银行（国际），Mastercard debit）；新增 `546099`（中信银行（国际），借记卡）；`377138` 从“美国运通”改为“中信银行”，`370330`/`374819` 改为“广发银行”，`370129` 改为“平安银行”；新增兴业银行 `3705086`/`37050861`、平安 `52737522`/`54299720`、工行 `545901`/`558288`、邮储 `552688`/`558680`；把中行 `529774/538113/533228/524880/529775/559756/559212` 等原“—/银行卡”行明确为借记卡，依据是公开资料标题即“国内国际借记卡分析”。
  - 变体：`buildVariants` 分组键从“网络 + 卡种文案”改为“网络 + 卡号（无卡号时用 AID）”，同 PAN 的中信 Amex 两应用合并；多应用提示区分“不同卡组织可切换”和“同卡组织同卡号会合并”。
  - 读卡回退：PPSE/PSE 都无应用时，主动探测列表增加 `A0000000043060`（Maestro），覆盖只暴露 Maestro 应用的港版借记卡。
- 理由：BIN 只能修正“已读到卡号”后的发卡行/卡种；0 个支付应用属于射频/PPSE 层，不能靠 BIN 表解决，因此同时补充 Maestro 探测并保留诊断入口。
- 验证：三 flavor 各 145 个 JVM 测试通过（新增港卡/外币卡 BIN 用例与同卡号不同卡种文案合并用例）；开发包 1.8.0-dev4 (26) 安装模拟器，确认六个证件按钮、官方全称、占位文案、设置“支持与隐私”与合并后的隐私小节。**新增/修改的 BIN 行、Maestro 探测与中信 Amex 合并均未用真实卡片验收**；用户报告的 543464 预览版 0 应用问题尚未拿到新版本诊断导出，不能宣称已修复。
- 放弃：为东莞银行（国际）猜 AID 或写死专有逻辑；把 BIN 表改成在线查询；把 Notion 页面文字/图片打包进应用（只取号段与发卡行事实）。
- 重新评估：用户用 preview3/dev4 重读 543464 后导出诊断；若仍 0 应用，按 PPSE 选择响应、AID 探测 APDU 与射频技术类型逐步排查。中信 Amex 真卡确认两个应用的 AID/PAN 是否确实相同；若 PAN 不同则不应合并。BIN 数据来源许可说明见 `bank_bins_LICENSE.txt` 第 6、9 节。

#### D37 顺序晋升 1.7.0 / 1.8.0-preview1 / 1.9.0-dev1；主题名与晋升门槛调整

- 背景：用户要求“同步修复剩下版本然后 dev 主题名优化一下，dev 迭代预览，预览迭代正式，GitHub 和网站同步”。D36 的修复此前只进入 preview3/dev4，正式版仍停在 1.6.1；四套主题只在 dev，回乡证/台胞证也只在 dev。
- 决策：
  - 版本：`official` 升到 1.7.0 (15)，承接 D36 的六项修复，但保持保守数据（三家银行产品名、无全球 BIN）；`preview` 升到 1.8.0-preview1 (25)，承接 dev4 的四套配色与 CR/CT 两项实验证件，保留全量产品名与全球 BIN；`dev` 升到 1.9.0-dev1 (27)，保留手机读卡桥接与开发标识。
  - 门槛：主题入口从 `BuildConfig.DEV` 改为 `BuildConfig.PREVIEW`（预览版与开发版可见）；`MainActivity` 的主题门控同步改为 PREVIEW；CR/CT 证件入口与支持范围同样改为 PREVIEW；手机读卡桥接仍为 DEV-only。
  - 主题名：`BRAND` 松岚、`BUSINESS` 墨檀、`TECH` 曜石、`AZURE` 霁青；tagline 保留“默认 · 松绿与琥珀”等。旧偏好值 `DEEPSEEK` 仍映射为 `AZURE`，存储 key 不变。
  - 文案：主题弹窗说明改为“四套配色都支持浅色、深色与跟随系统；主题只改变颜色，不改字体、圆角与页面结构”；设置页预览版页脚写明四套配色、两项实验证件与全量产品名；预览版证件页的联网提示如实写成“仅在手动检查更新时访问版本清单”。
  - 站点：`site/data/releases.json` 与镜像同步更新；下载面板、路线图、FAQ 改为 1.7.0 / 1.8.0-preview1 / 1.9.0-dev1；路线图主题卡改为“预览版已包含”；六张实验卡与两项实验证件继续标注未真卡验证。
- 理由：沿用 D33 的顺序晋升模型；正式版只接收预览中验证过的稳定修复，数据仍保守；预览版接收 dev 中已验证的 UI 与证件入口；桥接依赖桌面端与局域网联调，继续留在开发版。
- 验证：三 flavor 各 145 个 JVM 测试通过（0 失败/0 错误）；清理构建目录后重建，避免 debug 打包残留对齐填充；`check-site.mjs` 与 `check-qsite.mjs` 通过；模拟器确认正式版 1.7.0 (15) 无主题入口、证件 4 类，预览版 1.8.0-preview1 (25) 主题弹窗列出松岚/墨檀/曜石/霁青、证件 6 类，开发版 1.9.0-dev1 (27) 另有桥接入口。**主题、CR/CT、六张实验卡均未真机/真卡验收**。
- 发布结果（2026-11-01）：公开仓库推送到 `c33c674`，同步站点、清单、README、CHANGELOG、校验文档与三个新 APK（1.7.0、1.8.0-preview1、历史 1.7.0-preview3），未包含核心源码；GitHub Pages 已更新，官网 `/data/releases.json` 为 1.7.0 (15) / 1.8.0-preview1 (25)。镜像站用 actionId `3aaa8cba-a3a0-4d46-98fc-8d1eb0adf007` 重新 prepare/publish，返回 `published: true`。经本机代理 `127.0.0.1:7890` 实网复核官网、GitHub raw 与镜像站的清单和两个 APK，SHA-256 均一致。GitHub Release 未新建，仍为 `v1.6.0`；更新检查不依赖 Release。
- 放弃：把手机读卡桥接提升到预览版；把全球 BIN 与全量产品名放进正式版；给四套配色恢复字体、圆角或装饰差异。
- 重新评估：真卡验证 CR/CT 后再考虑提升正式版；若预览版配色在真机深色模式可读性不足，先改调色板再晋升正式版；桥接只有在 Windows 端完成真机与真卡联调后才考虑提升。

#### D38 证件号码示例、卡产品名/等级适配与长证件名单行显示

- 背景：用户提出三项修改：“1.证件号码例如只要一个不要两个 2.卡产品名进行适配，之前有数据，另外Notion里也有产品名和等级都做一下适配 3.回乡证和台胞证名字太长了要一整行要不重新改一下？”
- 决策：
  - 证件号码：输入框占位符从“E12345678 或 H12345678”改为单个示例“机读区中的号码，如 E12345678”。
  - 产品名与等级：`bank_products.tsv` 增加可选第 4 列卡等级；`BankBins` 以 `(BIN 前缀, 银行名称)` 精确匹配，同时填充 `productName` 与 `cardLevel`。正式版表 294 行/3 家银行（26 行等级），预览版与开发版全量表 1,215 行/163 家银行（50 行等级）。
  - Notion：从公开页《可能是全网最全的国内国际借记卡分析》提取 52 条产品名/等级事实，合并重复号段（如“长城跨境通（VISA） / 公派留学专用卡”），并补 5 条 8 位精选 BIN（`52079088`、`52079089`、`53318500`、`53318580`、`37012998`）以区分同 6 位号段的不同等级卡；只存事实字段，不存页面文字或图片。
  - 长证件名：保留官方全称；`DocumentKind` 增加短别名“回乡证 / 台胞证”，证件类型行改为“官方全称 + 别名药丸”单行显示，等待页标题用短别名、下行再给全称；结果页证件标题按可用宽度自动收缩并强制单行。
- 理由：用户只要一个示例，两个示例容易被误读为号码必须属于这两种格式；产品名和等级同源匹配可避免“产品名与等级对不上”；官方全称不能改，但可以用短别名和单行自适应兼顾可读性。
- 验证：三 flavor 各 148 个 JVM 测试通过（0 失败/0 错误），19 个测试类；`assembleOfficialDebug` / `assemblePreviewDebug` / `assembleDevDebug` 成功；模拟器确认号码占位符只有一个示例，回乡证/台胞证类型行显示为“港澳居民来往内地通行证 [回乡证]”“台湾居民来往大陆通行证 [台胞证]”且各占一行。**新增产品名/等级来自离线表与 Notion 公开整理，未用真实银行卡逐张核对；结果页证件标题自适应只用代码与模拟器检查，未用真证读卡验证。**
- 发布状态（2026-11-01，历史记录，已被 D48 取代）：当时仅改源码与调试包，未提升 versionName/versionCode，未重出站点/镜像站安装包，未推送公开仓库；当时线上是 D37 的 1.7.0 (15) / 1.8.0-preview1 (25) / 1.9.0-dev1 (27)。D48 已完成后续发布并重算清单哈希。
- 放弃：把两个示例都保留；用省略号截断官方全称；把 Notion 页面正文或图片打包进应用。
- 重新评估：真卡核对发现产品名或等级不符时，直接修正/删除对应数据行并补测试，不为单张卡写死；若短别名在真机大字体下仍显拥挤，再单独调整证件类型行布局。

#### D39 银行卡标题展示产品名与等级；debug 演示后迭代 preview/dev

- 背景：用户反馈“卡详情的标题没展示产品名以及等级”，附 621790 银行卡结果页截图；要求先出 debug 包做模拟器演示，再把当前改动迭代到 dev 与 preview，同步 GitHub 和网站，最后交接给另一个 AI。
- 决策：
  - `EmvReader` 的银行卡标题改为按可用数据拼接：有 BIN 时 `银行 · 产品名 · 卡等级`，无产品名时回退 `银行 · 卡种`，电子现金仍用 `银行 · 电子现金`；字段继续单列 `卡产品名` / `卡等级`。标题只改展示，不新增模型字段，旧历史仍可读。
  - 演示卡改为中行 400221（产品“长城跨境通（VISA）”、等级“金卡”），因为 621790 在离线产品表中只有 `借记IC联名卡`、第 4 列等级为空；不为截图编造等级。
  - 尝试过 `LineBreak.Heading` 控制换行，会把产品名拆断，已回退；最终用默认换行。
  - 用户要求只迭代 preview 与 dev，正式版保持 1.7.0 (15)。
- 验证：标题与字段改动后的三 flavor 单测通过（各 148 个测试、19 个类）；模拟器演示信用卡种/产品名/等级与标题换行。**未用真实银行卡验证；400221 是虚构演示数据。**
- 发布状态（2026-11-01，已完成）：preview 升至 `1.8.0-preview2 (26)`、dev 升至 `1.9.0-dev2 (28)`，正式版保持 `1.7.0 (15)`。三 flavor 最终单测各 148 个、19 个类、0 失败；preview2 APK 13,508,914 B / SHA-256 `4a77563ce428d5df2b31298653277499fe0d36271b1534497279d0b61583aa7f`，dev2 APK 13,508,922 B / SHA-256 `f41408442d4e71333c798718f8ca64cbdf36a0cbc3fda589806e0abc9c92486f`。公开仓库推送 `aa4ce4b`；GitHub Pages 官网与 Qoder 镜像站均已上线 preview2，三路清单与 APK 哈希经代理实网复核一致；镜像站旧 preview1 已移除。标题默认换行，被否决的 `LineBreak.Heading` 未进入最终包。
- 交接：本次增量入口为 `AI_HANDOFF.md`（含精确行号、数据缺口、截图哈希、preview2/dev2 发布记录与硬约束）；全量历史仍以本文件为准。
- 重新评估：真卡确认标题与卡面一致后再考虑晋升正式版；若 621790 需要显示等级，必须先补可靠数据行，不能按卡号猜。

#### D40 三版本自定义卡名称；结果页标题显示保存名

- 背景：用户要求“三版本都加入自定义卡名称，完成后同步发布，更新GitHub，网站，以及release和交接文档，同时dev版用我QQ的文件传输助手群发一份给我”；并通过选择项确认“结果页标题显示自定义名”。
- 决策：
  - 三个 flavor 共用 `app/src/main`，不写 flavor 分支；保存/重命名能力沿用 `SavedCardStore`，本次把 `savedName` 接到结果页标题。
  - 结果页主标题 = 自定义名（非空且不等于原标题时），副标题 = 原卡片标题；没有自定义名时回退原来的标题/副标题。证件与银行卡共用这套逻辑，证件仍用 `DocumentIdentityTitle` 排版。
  - 卡包页重命名当前卡时，`ReaderViewModel.renameSavedCard` 同步 `savedName`；删除当前卡时清空 `savedId` / `savedName`。保存对话框默认名仍为“卡片标题 · 卡号后 4 位”，名称 `trim()` 后最多 40 字符。
  - 演示数据 `report.demo = true` 不显示保存按钮、不落盘，避免演示卡污染卡包。
  - 不新增模型字段、不改报告 JSON、不改历史兼容；标题只影响展示。
- 验证：三 flavor 各 148 个 JVM 测试 / 19 个类 / 0 失败 / 0 错误；三 flavor 构建成功。模拟器用注入的合成卡包条目 `SalaryCard` 验证“主标题保存名 + 副标题原卡片名”的渲染，截图 `docs/handoff/2026-11-01-custom-name/01-custom-title-dev3.png`（112,317 B，SHA-256 `27c3ad33…`）。**模拟器无 NFC，截图不是真实读卡；演示卡不能保存，保存、重命名、重启持久化仍待真机验收。**
- 历史发布状态（2026-11-01，已被 D48 取代）：official `1.7.1 (16)`、preview `1.8.0-preview3 (27)`、dev `1.9.0-dev3 (29)`。公开仓库 `3ed7cc8`；官网/GitHub raw/镜像站三路清单字节一致（SHA-256 `8ea652…`）；GitHub Release `v1.7.1`（latest）与 `v1.8.0-preview3`（prerelease）已建。dev3 包未上站、未进清单、未建 Release；**QQ 文件传输助手未发送**（当前会话无可用工具），待发送文件 `dist/SuperReader-1.9.0-dev3.apk`。
- 放弃：把自定义名做成独立卡面或标签；在结果页另开编辑入口（沿用右上角保存/重命名）；为演示数据开放保存。
- 重新评估：真机确认保存/重命名/重启后名称仍在；若用户觉得默认名带后 4 位导致标题过长，再单独讨论默认名规则，不要为单张卡特判。

#### D41 地方交通卡单标支持（实验，仅代码与合成测试）

- 背景：用户要求适配岭南通、深圳通、天府通等单标卡，并参考此前对读卡识途（`com.domosekai.cardreader` 1.7.17）的逆向结果；用户确认“可以，开搞”。
- 证据：读卡识途的 DB 标志为 `isTU/isCU/isBJ/isSZT/isYCT/isSUZ/isTFT`；地方卡不走标准 AID，而是在探测阶段用私有 DF 名称 SELECT。已确认名称：岭南通 `5041592E41505059`（“PAY.APPY”，YCT1）、`5041592E5449434C`（“PAY.TICL”，YCT2）；深圳通 `5041592E535A54`（“PAY.SZT”）；天府通 `D156000015B9ABB9B2D3A6D3C3`；苏州通 `535A504B5F5A5959`（“SZPK_ZYY”）；北京一卡通 `91560000144D4F542E424D4143303031`（`91 56 00 00 14 "MOT.BMAC001"`，16 字节）。苏州通的 `SUXIN.DDF01` 应用还需要 `00 20 00 00 03 12 34 56` PIN VERIFY，**明确不探测**，避免错 PIN 累计次数锁卡。
- 决策：新增 `CardProtocol.LOCAL_TRANSIT`（统一协议，卡名由 `CardIdentity.title` 区分），`ApduChannel.selectDfName` 按读卡识途的方式构造 `00 A4 04 00 Lc + DF 名称`（不带 Le），只对 6C 追加 Le、对 61 循环 GET RESPONSE，不再像读卡识途的 `h()` 那样覆盖名称最后一个字节。`LocalTransitReader` 依次探测 YCT1 → YCT2 → PAY.SZT → 天府通 → SZPK_ZYY → 北京一卡通；命中后读 FCI、SFI 0x15 发卡信息（`00 B0 95 00 C0`）、`80 5C 00 02 04` 余额（岭南通在 YCT1 命中后切 YCT2）、SFI 0x18/0x1A 各最多 10 条记录；城市编码与 TU/CU 不通用，交易暂按 `db = null` 只显示卡内终端号，避免误配站点。`CardReader` 在 `experimental` 下、EMV 之前调用，已支持与交联/城市一卡通/澳门通应用合并为多通道。
- 边界：只发 SELECT/READ/余额查询，不发 PIN、写卡、圈存或密钥破解；无新增权限、联网或数据上传。未实现：数字人民币应用、八达通（FeliCa）与 ISO-DEP 同卡同次读取（当前一次贴卡仍只选一种传输）、苏州通 SUXIN 应用、地方卡专属交易布局与站点库。
- 验证：新增 `LocalTransitReaderTest` 3 个用例（岭南通完整读取、深圳通探测顺序与停止、禁止 PIN/写命令）；三 flavor 各 153 个 JVM 测试 / 20 个类 / 0 失败 / 0 错误。dev debug APK 已构建 `app/build/outputs/apk/dev/debug/app-dev-debug.apk`（13,782,190 B，SHA-256 `7867468fed81d098c5fca2bdcc387ff450a58f6f8287e42cf7cde2164b886318`，2026-11-02 01:50；包名 `com.superreader.app.dev`，1.9.0-dev3/29），DEX 中已确认包含 `PAY.APPY`、`MOT.BMAC001` 与“地方交通卡（实验）”文案。**五张地方卡均未真卡验收**，真实卡的 SELECT 响应、FCI、余额单位与交易布局都待用户用 dev 版贴卡确认。上述 dev3 APK 是 D41 当时的构建快照；随后 D42 将 dev 升到 dev4 并重建，当前指纹以第 0 节与 D42 为准。
- 放弃：为每张地方卡新增独立 `CardProtocol` 枚举；探测 SUXIN + 硬编码 PIN；把读卡识途的混淆解析代码直接搬入；在无真卡时宣称“已支持”。
- 重新评估：真卡若只能选中部分 DF，记录实际命中的 DF 名称与 SELECT 状态字；若余额单位不是分，先改 `LocalTransitReader` 的换算并按卡区分，不要全局改 `parseWalletBalance`；若交易布局与 TU/CU 相同再考虑接入站点库；FeliCa + ISO-DEP 双标卡需要另行设计一次贴卡内的传输切换。

#### D42 日本 IC 品牌区分、NETS FlashPay 与通用卡源数据（已实现；official/preview 已于 D48 发布）

- 背景：用户要求加入 ICOCA / PASMO 与 NETS FlashPay 支持，并按附图处理门禁、校园、会员卡：非加密卡只读 UID / NDEF 源数据；MIFARE Classic / DESFire 加密扇区没有密钥就不读，**不破解密钥**。
- 证据：FeliCa System Code `0003` 的 `008B` 属性块由 Suica / PASMO / ICOCA / PiTaPa / TOICA 共用；公开解析（FC2 交通系 IC 解析页、`sakapon/felicalib-remodeled` 的 `SuicaAttributesItem`）一致给出 `CardCode = attribute[8] >> 4`、`AreaCode = attribute[8] & 0x0F`、余额 `attribute[11..12]` 小端、交易通番 `attribute[14..15]`。卡种代号 `2` 为 Suica / PiTaPa / TOICA / PASMO 共用，`3` 为 ICOCA，`0` 为せたまる / IruCa；**没有任何公开字段能把 PASMO 与 Suica 单独区分**，只能显示为同一品牌组。NETS FlashPay 与 EZ-Link 同属 CEPAS，现有 `EZLinkReader` 已按 CAN 前缀 `111` 识别 NETS，但协议标签仍固定为 EZ-Link。通用门禁/校园/会员/NTAG 卡：UID 与 NDEF 可无密钥读取；MIFARE Classic/DESFire 的受保护扇区必须先认证，当前没有、也不会加入密钥破解。
- 决策（本次实现）：`SuicaReader` 按 `attribute[8]` 高半字节区分品牌，ICOCA 显示为 ICOCA 并使用独立 `CardProtocol.ICOCA`，代号 2 显示为 `Suica / PASMO` 且在说明中注明 PiTaPa / TOICA 共用、无法进一步区分；未知代号保留“日本交通 IC”。`EZLinkReader` 在 CAN 前缀 `111` 时使用独立 `CardProtocol.NETS_FLASHPAY`。新增通用源数据路径：读取并展示 UID、射频技术、NDEF 记录原文；MIFARE Classic 只在悠游卡识别时尝试公开默认 Key A，识别失败后不遍历扇区、不尝试其他密钥；来源卡片不写入历史。附图提到的加密卡只显示“受保护扇区未读取”，不显示猜测内容。
- 边界：只读；不写卡、不克隆、不模拟、不充值、不破解密钥、不上传卡数据；无新增权限与联网。NDEF 只读取 NDEF 消息本身，不解析门禁/校园业务含义；MIFARE Classic UID 不是加密数据但可能被读取器伪造，展示时注明“仅源数据”。所有识别仍未在真卡上验收。
- 实现（2026-11-02 完成）：
  - `model/CardModels.kt`：新增 `CardProtocol.ICOCA`、`CardProtocol.NETS_FLASHPAY`（均计入 `isTransit`）与 `CardCategory.SOURCE`；`SUICA` 显示名改为“Suica / PASMO”。
  - `protocol/SuicaReader.kt`：`brandFor(cardCode)` 按 `attribute[8] >> 4` 分流——`3` → ICOCA（独立协议、JR 西日本）、`2` → “Suica / PASMO”（说明 PiTaPa/TOICA 共用）、其他 → “日本交通 IC”；字段新增“卡种/地域字节”“卡种代号”“地域代号”，钱包与交易记录跟随品牌。
  - `protocol/EZLinkReader.kt`：先由 CAN 前缀 `100` / `111` 决定卡名、发卡方与协议（EZ-Link / NETS FlashPay），钱包、应用、原始文件与身份全部使用该协议；修复了先引用后声明导致的编译错误。
  - `protocol/SourceCardReader.kt`（新增）：`readNdef` 只读 NDEF 消息，单条 payload 最多保存 512 B 并标记截断；`buildIdentity` 输出 UID、射频技术、NDEF 条数与每条原文；`buildReport` 供 `ReaderViewModel.readSourceTag` 使用。卡片标题“门禁 / 校园 / 会员卡”，副标题“仅源数据 · 不读取受保护扇区”，分类 `SOURCE`，不解析门禁/校园业务含义。源数据卡协议列表为空，因此不会自动写入历史。
  - `protocol/CardReader.kt`：FeliCa（八达通与 Suica 都未识别）、MIFARE（悠游卡未识别）、ISO-DEP（证件/支付/交通均未识别）分别回退到 `applySourceIdentity`；`mergeIdentity` 在未知兜底前优先使用源数据身份；源数据卡跳过“制卡时间”。
  - `MainActivity.kt` / `ui/ReaderViewModel.kt`：Reader Mode 去掉 `SKIP_NDEF_CHECK`；`onTagDiscovered` 在 IsoDep/NfcF/MifareClassic 都不适用时调用 `readSourceTag(tag)`；源数据读取沿用读卡忙状态、证件待输入拦截与开发版桥接投递。
  - `ui/screens/ResultScreen.kt`：`SOURCE` 卡隐藏余额/交易/应用面板，协议区显示“仅源数据”；`AboutScreen.kt` 与 `InfoScreens.kt` 补充 ICOCA、NETS FlashPay、地方交通卡与“门禁/校园/会员卡（仅源数据）”说明，并明确加密扇区不读取。
  - 测试：新增 `SourceCardReaderTest` 4 个用例；`SuicaReaderTest` 增加 ICOCA 代号用例；`EZLinkReaderTest` 增加 NETS 前缀用例；`EasyCardReaderTest` 改为断言非悠游卡/认证失败时回退 `SOURCE` 且提示“未尝试其他密钥或破解”。
- 验证（2026-11-02 完成）：三 flavor 各 159 个 JVM 测试 / 21 个类 / 0 失败 / 0 错误；三 flavor `assemble*Debug` 成功。当时的本地未发布包：official 12,110,920 B / `869f2f69…`、preview4 13,525,302 B / `0f99e609…`（1.8.0-preview4/28）、dev4 13,525,306 B / `dee69047…`（1.9.0-dev4/30）。DEX 已确认含 `NETS FlashPay`、`Suica / PASMO`、`ICOCA`、`门禁 / 校园 / 会员卡`、`仅源数据`、`卡种代号`、`受保护扇区`。**未真卡验收**：ICOCA/PASMO 的真实卡种代号、NETS CAN 前缀、普通卡 UID/NDEF（尤其真实 NDEF 标签）都未在真机验证；模拟器无 NFC。**当时未同步发布**：site/downloads、qsite、releases.json、README/CHANGELOG、公开仓库与 GitHub Release 均未更新；preview4/dev4 未复制到 `dist/`，QQ 未发送。后续相关代码已随 D48 的 official 1.7.2/preview7 发布，dev4/dev7 与 lab 未上站。
- 放弃：把 PASMO 单独列为独立协议或标题（无公开字段）；为 NETS 新建一套 CEPAS 读取器；对 MIFARE Classic/DESFire 尝试字典、默认 Key 列表或遍历扇区；把 UID 之外的门禁/校园数据做业务解析；把源数据卡写入历史。
- 重新评估：若真卡的 `attribute[8]` 与公开资料不符，先记录原始属性块再改品牌映射，不要按卡名硬编码；若 NETS 真卡的 CAN 前缀不是 `111`，改为同时核对发卡方字段；若 NDEF 读取在真机上因系统 NDEF 检查失败而拿不到 `Ndef`，再评估是否改为带 `SKIP_NDEF_CHECK` 并通过 `Ndef.get` 之外的方式读取（需另测）；源数据卡的字段展示与隐私边界需用户真机确认。

#### D43 整合 Metrodroid / NFSee 的免密钥卡种（已实现；official/preview 已于 D48 发布）

- 背景：用户要求把 Metrodroid（`metrodroid/metrodroid`）与 NFSee（`nfcim/nfsee`）支持的卡种整合进本应用。上一轮 D41/D42 已完成地方交通卡、ICOCA/PASMO、NETS FlashPay 与源数据卡；本次只选两家开源读卡器中有公开协议依据、**无需密钥或 PIN** 的路径。
- 证据：NFSee 的中国卡路径包括北京一卡通根文件、深圳通、武汉通 `AP1.WHCTC`、苏州市民卡 `SUXIN.DDF01`、清华校园卡扩展、二代身份证 GUID/管理号与 DESFire GetVersion；Metrodroid 的 Calypso 读取选择 `1TIC.ICA` / `3MTR.ICA`，环境文件 SFI 7、ICC 文件 SFI 2、合约文件 SFI `0x1E`、日志 SFI 8，网络 ID 取环境文件 bit 13 起的 24 位；MIFARE Ultralight/NTAG 可用 GET_VERSION `60` 与 READ `30xx` 读取公开存储区。上述内容均按公开协议与文件结构重写，**未复制源码、未引入依赖**；两项目许可证不同，日后若搬运代码需单独核对许可证。
- 决策与实现：
  - `protocol/LocalTransitReader.kt`：新增武汉通 `AP1.WHCTC`、苏州市民卡 `SUXIN.DDF01`、北京一卡通根文件回退；苏州市民卡只读基础信息与余额、跳过交易，**从不发送 PIN VERIFY**；北京根文件回退加 `if (session.hasTransit) return false`，只在尚未识别出 TU/CU 应用时尝试，避免在已识别的交通应用内误读；深圳通卡号由整数解析（原先按字节）。
  - `protocol/LegacyCardReader.kt`（新增）：清华校园卡扩展（仅当 CityUnion AID 命中且读到 8–12 位数字学号时认定，避免普通城市卡误判）、二代身份证 GUID/管理号（`0036000008`、`00A40400026002`、`80B0000020`）、DESFire GetVersion（`9060000000` + 两次 `90AF000000`）。不读姓名、住址、照片，不选择 DESFire 应用、不认证、不尝试密钥。
  - `protocol/CalypsoReader.kt`（新增）：选择 `1TIC.ICA` / `3MTR.ICA`，读环境、ICC、合约与日志公开文件，按网络 ID 识别 Navigo、Tisséo、Pass Pass、Oura、Korrigo、Envibus、Gironde、Opus、Mobib、Pisa、Rav-Kav、Lisboa Viva、Venezia 与 Intercode 兜底；只保留原始记录，不按 EN1545 逐笔翻译，不尝试 Calypso 密钥。新增 `CardProtocol.CALYPSO`（计入交通卡）。
  - `protocol/MifareUltralightReader.kt`（新增）：GET_VERSION 识别 NTAG213/215/216 与 Ultralight EV1，只读前 16 字节公开存储区；不发 PWD_AUTH、不写、不遍历。
  - `MainActivity.kt`：IsoDep/NfcF/MifareClassic 之后增加 MifareUltralight 分发；Reader Mode 的 `FLAG_READER_NFC_V` 只在实验构建加入，NfcV 卡仍只走 UID/NDEF 源数据。`AboutScreen.kt` 补充 Calypso 与上述卡种说明。
- 安全边界：全部只读；不写卡、不克隆、不模拟、不充值、不破解密钥、不上传卡数据；无新增权限与联网。苏州市民卡路径的测试断言不出现 `0020`（PIN）、不出现 `00B2`（读记录）与任何写命令；MIFARE Classic 受保护扇区与 DESFire 应用数据继续明确不读；Calypso 只读公开文件。源数据卡（门禁/校园/会员/NTAG 未识别）仍不自动写入历史。
- 验证（2026-11-02 完成）：三 flavor 各 **172 个 JVM 测试 / 24 个类 / 0 失败 / 0 错误**；`assembleOfficialDebug` / `assemblePreviewDebug` / `assembleDevDebug` 成功，三份 APK 指纹见第 0 节。新增/修改测试：深圳通整数卡号与日期、武汉通私有 DF、苏州市民卡无 PIN 且跳过交易、北京根文件回退、清华校园卡、普通 CityUnion 不误判校园卡、二代身份证 GUID/管理号（直接与完整读卡两条路径）、DESFire GetVersion、Calypso Navigo 网络 ID/合同/日志与通用回退、Ultralight NTAG213 公开存储区与 NTAG215/EV1 版本解析。DEX 已确认包含 `AP1.WHCTC`、`SUXIN.DDF01`、`Navigo`、`NTAG213`、`MIFARE DESFire`、`Calypso` 与“居民身份证”文案。**未真卡验收**：武汉通、苏州市民卡、北京根文件、清华校园卡、二代身份证、全部 Calypso 城市卡、Ultralight/NTAG、DESFire 都只有合成数据或公开资料支撑；真机 NFC、真实卡与真实 NDEF 标签均待用户验收。**当时未发布**：site/downloads、qsite、releases.json、公开仓库与 GitHub Release 均未更新；preview4/dev4 仍是本地构建，QQ 未发送。后续相关代码已随 D48 的 official 1.7.2/preview7 发布。
- 放弃：引入 Metrodroid/NFSee 源码或依赖；Oyster、OV-chipkaart 等需要密钥的 Metrodroid 卡种；DESFire 应用数据与认证；MIFARE Classic 密钥字典/遍历；Calypso 每城市 EN1545 交易翻译；苏州市民卡 PIN 路径；把二代身份证读取范围扩展到姓名、住址或照片。
- 重新评估：真卡若在 Calypso 环境/ICC 上返回的长度或 SFI 与公开资料不同，先记录原始 FCI 与环境字节，再改偏移，不要按城市硬编码；若武汉通/苏州市民卡的真实 DF 名称被拒绝，记录 SELECT 状态字，不要尝试 PIN；若 Ultralight 真卡不支持 GET_VERSION，回退为只显示 UID/NDEF 源数据而不是猜测型号；清华校园卡与普通 CityUnion 的边界需用真实校园卡和普通城市卡分别确认。

#### D44 全球 DESFire / FeliCa / MIFARE Classic / Ultralight 识别（已实现；official/preview 已于 D48 发布）

- 背景：用户要求“不是只读边界，读的所有卡我都要支持，全球的”，并把 Metrodroid（`metrodroid/metrodroid`）与 NFSee（`nfcim/nfsee`）的卡种整合进本应用；在 AskUserQuestion 中选定**内置公开密钥库**与**先全量识别再补解析**，即先识别卡种并展示公开原始数据，余额/交易解析后续版本再补。密钥库只允许公开规范、公开示例或厂商出厂默认值，不包含 Metrodroid 用户自行导入的 `.farebotkeys`、社区泄漏或逆向密钥。
- 证据：Metrodroid 的 DESFire 交通卡通过公开应用 ID 识别（Opal `0x314553`、Clipper `0x9011F2`、ORCA `0x3010F2`、Myki 需 `0x11F2` + `0xF010F2`、HSL `0x1120EF`/`0x1420EF`、Waltti `0x10AB`、Tampere `0x121EF`、metroCARD `0xB006F2`、Hafilat `0x107F2`、Leap `0xAF1122`、Hop Fastpass `0xE010F2`、MagnaCarta `0xF080F3`、Intercard `0x5F8415`、TPF `0x43544B`、Nextfare `0x10000`、HOLO `0x6013F2`、Nortic `0x8057`、PRESTO `0x2000` + `0xFF30FF`、IstanbulKart `0x422201`、AT HOP `0x4055` + `0xFFFFFF`、Nol `0x4078` + `0xFFFFFF`）；FeliCa 通过 Request System Code 识别（八达通 `0x8008`、深圳通 `0x8005`、Suica/PASMO `0x0003`、Edy `0xFE00`、KMT `0x90B7`、MRTJ `0x9373`、FeliCa Lite `0x88B4`、NDEF `0x12FC`）；MIFARE Classic 通过扇区 0 块 1/2 的 Oyster 魔数（`964142434445464748494A4B4C4D0101` + 全 FF）、Nextfare 厂商标识 `16181A1B1C1D1E1F`（Go card / TAP / Go-To / 通用）识别；Ultralight 通过页面签名识别（HSL 页 4 首 4 位 1–2 且页 4 偏移 1 起 24 位为 `0x924621`、MRT 页 3 为 `0x204F2400`、OV-chipkaart、Pisa、Venezia、Troika、Ventra/Compass）。Calypso 目录补 TaM Montpellier 网络 ID `0x250064`。上述常量按公开源码与公开协议重写，未复制 Metrodroid/NFSee 源码，未引入依赖。
- 决策与实现：
  - `protocol/GlobalCardCatalog.kt`（新增）：集中保存 21 个 DESFire、8 个 FeliCa、5 个 Classic、8 个 Ultralight 条目；DESFire 条目支持 `required`（必须同时存在）、`anyOf`（命中任一即可）与 `probes`（枚举失败时按公开应用 ID 逐个 SelectApplication 探测）；`parseMad` 解析 MIFARE 应用目录；只保留识别与卡名元数据，不解析余额/交易。
  - `protocol/PublicKeyLibrary.kt`（新增）：仅 4 个公开/出厂默认 Key A（MAD `A0A1A2A3A4A5`、NDEF `D3F7D3F7D3F7`、`FFFFFFFFFFFF`、`000000000000`），每条带来源说明；不包含专有交通卡密钥。
  - `protocol/GlobalDesfireReader.kt`（新增）：`90 60` GetVersion（先 `91AF` 再两次 `90 AF`）、`90 6A` GetApplicationIDs、`90 5A` SelectApplication、`90 6F` GetFileIDs、`90 F5` GetFileSettings；接受 `9000`/`9100`；应用枚举失败时按公开应用 ID 探测；只读应用/文件列表，不认证、不读文件数据。
  - `protocol/GlobalFelicaReader.kt`（新增）：`0C` Request System Code 匹配系统码；对 Edy/KMT/MRTJ 等目录服务调用 Request Service + Read Without Encryption 读第 0 块；不认证、不写卡。
  - `protocol/GlobalClassicReader.kt`（新增）：先认证扇区 0，读块 0/1/2 并匹配目录；用扇区 0 成功的公开密钥优先尝试其余扇区；4K 卡按扇区 0–31 四块、32–39 十六块寻址；最多保存 150 块、最多 168 次认证尝试；不遍历密钥字典、不写卡。
  - `protocol/MifareUltralightReader.kt`：在原有 NTAG/Ultralight 公开存储区读取后调用 `matchUltralight`，命中则改为 `GLOBAL_TRANSIT` 交通身份并加“识别依据/解析状态”；未命中仍只显示源数据。
  - `protocol/FelicaFrames.kt` / `FelicaChannel.kt`：新增 Request System Code 帧与响应解析（长度、`0x0D`、IDm、2 字节系统码列表）。
  - `protocol/CardReader.kt`：FeliCa 在八达通/Suica 之后尝试 `GlobalFelicaReader`；MIFARE Classic 在悠游卡之后尝试 `GlobalClassicReader`；IsoDep 在证件/支付/交通识别失败后尝试 `GlobalDesfireReader`，再回退 `LegacyCardReader.readDesfire()`；都未命中才显示 UID/NDEF 源数据。
  - `model/CardModels.kt`：新增 `CardProtocol.GLOBAL_TRANSIT`（“全球交通卡”，计入交通卡）；枚举按名称持久化，新增值向后兼容。
  - `protocol/CalypsoReader.kt`：网络 ID `0x250064` → TaM Montpellier。
  - `ui/screens/InfoScreens.kt`：支持与隐私页新增 Calypso、全球 DESFire/FeliCa/MIFARE Classic/Ultralight、清华校园卡/二代身份证条目；写明“只识别、未解析余额与交易”“只尝试公开密钥，不暴力破解”“目录来自 Metrodroid 公开标识，未真卡验收”，并修正苏州通旧文案（可无 PIN 读取基础信息与余额，从不发送 PIN VERIFY）。
- 安全边界：全部只读；不写卡、不克隆、不模拟、不充值、不破解密钥、不上传卡数据；无新增权限与联网。DESFire 不发送 `90 AE` Authenticate、不发送 `90 BD` ReadData；FeliCa 不认证；Classic 仅 4 个公开/出厂默认 Key A，不发送写命令；Ultralight 不发送 PWD_AUTH、不写页。受保护数据只显示“未读取”，不猜测业务含义。
- 验证（2026-11-02 完成）：三 flavor 各 **199 个 JVM 测试 / 28 个类 / 0 失败 / 0 错误**；`assembleOfficialDebug` / `assemblePreviewDebug` / `assembleDevDebug` 成功，指纹见第 0 节。新增/修改测试：`GlobalCardCatalogTest`（DESFire required/anyOf、探测表、FeliCa、Oyster/TAP、HSL/MRT、MAD）、`GlobalDesfireReaderTest`（Opal 枚举成功、枚举失败探测、未知卡、无认证/文件读命令）、`GlobalFelicaReaderTest`（八达通系统码、Edy 三服务、未知码）、`GlobalClassicReaderTest`（Oyster 可读扇区、4K 高扇区块 128、未知卡、无公开密钥打开扇区 0）、`FelicaFramesTest`（Request System Code 帧）。DEX 已确认包含 Opal / Myki / AT HOP / PRESTO / Oyster / Go card / Transit Access Pass / HSL / Request System Code / Metrodroid 公开应用 ID / 公开密钥 / TaM · 蒙彼利埃。**未真卡验收**：所有全球卡种只有合成数据与公开常量支撑，真机 NFC、真实卡与真实 NDEF 标签均待用户验收。**当时未发布**：site/downloads、qsite、releases.json、公开仓库与 GitHub Release 均未更新；preview5/dev5 仍是本地构建（dev5 已复制到 `dist/`），QQ 未发送。后续相关代码已随 D48 的 official 1.7.2/preview7 发布。
- 放弃：破解或导入专有交通卡密钥（Oyster、OV-chipkaart 等）；暴力枚举密钥；DESFire 认证与文件数据读取；FeliCa 认证；用卡名硬编码代替公开标识；在本版本内解析余额与交易（按用户选择的“先识别后解析”分阶段）。
- 重新评估：真卡若返回的应用 ID/系统码/页面签名与公开常量不符，先记录原始响应再调整目录，不要按卡名猜测；若 DESFire GetApplicationIDs 在部分 EV1 上被拒绝，保留 SelectApplication 探测路径并记录状态字；若 MIFARE Classic 公开密钥被拒绝，只显示可读扇区或源数据，不扩充密钥字典；若 FeliCa 公开服务不可读，保留系统码识别与原始帧；余额/交易解析需逐卡种对照公开规范和真卡日志，不得用识别成功推断余额成功。

#### D45 福师大校园卡与 SAK 0x28 双接口 CPU 卡适配（已实现并真卡验证兼容区；official/preview 已于 D48 发布）

- 背景：用户贴福建师范大学校园卡后，应用只显示“门禁 / 校园 / 会员卡 · 仅源数据”。诊断文本 `SuperReader-诊断-20261102-112924.txt` 显示：应用 1.9.0-dev4 (30)，UID `<已脱敏 UID>`，ATQA `0400`，SAK `28`，reset info `209000000000000979ff4a1`，技术 `IsoDep / NfcA / NfcA / MifareClassic / NdefFormatable`；30 条指令中所有 SELECT 均 `6A82`/`6D00`，PSE `1PAY.SYS.DDF01` 的 FCI 存在但读记录 `6A83`，DESFire GetVersion `6D00`，因此 ISO-DEP 侧没有可访问的公开应用。
- 判断：SAK `0x28` 表示 ISO 14443-4（CPU 卡）与 MIFARE Classic 1K 兼容区同时存在，常见于复旦微 FM1208-10 等双接口 CPU 校园卡；CPU 侧通常是 FMCOS 树形文件系统，需要发卡方认证密钥。旧分发逻辑优先走 IsoDep，ISO-DEP 应用全部失败后直接回退源数据，从未尝试同一张卡的 MIFARE Classic 接口。
- 决策（本次实现）：在 ISO-DEP 所有已知应用（证件/支付/交通/全球 DESFire/旧版 DESFire）都未认领后，关闭 ISO-DEP 通道，改用 `MifareClassic.get(tag)` 重新连接同一张卡，读取 MIFARE 兼容区的公开扇区、厂商块与 MAD。即使没有任何公开密钥能打开扇区 0，也按 SAK/技术组合识别为“双接口 CPU 卡”，显示 `0 / N（受保护）`，而不是退回泛化的源数据。普通 MIFARE Classic 门禁/校园卡也接入同一读取器（`dualInterface=false`），但空白卡不会认领。
- 实现：
  - `protocol/CampusClassicReader.kt`（新增）：只遍历 `PublicKeyLibrary.MIFARE_CLASSIC` 的 4 个公开/出厂默认 Key A（MAD、NDEF、全 F、全 0）；先认证扇区 0，失败时不扫描其他扇区；读块 0（厂商块）、块 1/2（MAD），再用扇区 0 成功的密钥优先扫描其余扇区；支持 4K 卡扇区 32–39 的 16 块寻址；最多保存 96 块、最多 168 次认证尝试；不发送原始命令、不写卡、不尝试 PIN。
  - `protocol/CardReader.kt`：IsoDep 分支在 `GlobalDesfireReader` 与 `LegacyCardReader.readDesfire()` 都未命中时，先关闭通道再调用 `readMifareCompat(...)`，最后才回退源数据；MIFARE Classic 分支在悠游卡、全球 Classic 目录都未命中后调用 `CampusClassicReader`（非双接口模式）。
  - 身份：双接口卡标题“校园卡 · 双接口 CPU 卡”，副标题“MIFARE Classic 兼容区 · 只读公开扇区”；普通卡标题“校园卡 / 门禁卡”；分类均为 `SOURCE`，协议列表为空，避免把门禁卡误写成交通卡或自动写入历史。
  - 字段：UID、芯片、扇区数、卡类型、可读扇区（`X / Y（公开密钥）` 或 `0 / Y（受保护）`）、公开密钥、MAD、厂商块、发卡单位、读取范围、解析状态、读取限制。发卡单位固定为“未从公开数据确认；保存后可在卡包中重命名”，不从单张卡猜“福建师范大学”。
  - 告警：双接口卡明确写“已识别为双接口 CPU 卡；MIFARE 兼容区读取 X/Y 个扇区，CPU 应用与受保护扇区未读取，未破解、未写卡”；无公开密钥时写“扇区 0 未被公开密钥打开；已按芯片类型识别，未尝试专有密钥”。
  - `ui/screens/InfoScreens.kt`：支持清单新增“双接口 CPU 卡 / MIFARE 兼容区（实验）”；“门禁 / 校园 / 会员卡”条目的说明改为“只读 UID / NDEF / 公开扇区，不读取受保护扇区”，并补双接口原理与限制说明。
  - 测试：`CampusClassicReaderTest` 6 个用例——双接口卡公开扇区、无公开密钥仍识别、空白普通卡不认领、已个性化普通卡认领、只尝试内置公开密钥且不发原始命令、4K 高扇区从绝对块 128 开始。
- 验证（2026-11-02 完成）：三 flavor 各 **205 个 JVM 测试 / 29 个类 / 0 失败 / 0 错误**；`assembleOfficialDebug` / `assemblePreviewDebug` / `assembleDevDebug` 成功。当时的本地未发布包：official 12,112,314 B / `05539295…`（1.7.1/16）、preview6 13,837,164 B / `aa48ce5c…`（1.8.0-preview6/30）、dev6 13,837,156 B / `f0ecdba6…`（1.9.0-dev6/32）；dev6 已复制到 `dist/SuperReader-1.9.0-dev6.apk`。DEX 已确认含 `CampusClassicReader`、`校园卡 · 双接口 CPU 卡`、`双接口 CPU 卡`、`MIFARE 兼容区`。**兼容区已真卡验证**：2026-11-02 12:41 的 dev7 诊断（同一 UID `<已脱敏 UID>`）显示 `校园卡 · 双接口 CPU 卡`、`可读扇区 16 / 16（公开密钥）`、BCC `5D` 校验通过、GPB `69h`、MAD CRC 失败、48 个数据块全 0；13:08 的 lab 报告补充扇区 0–7 尾块为出厂传输配置。没有校园业务数据可解析，CPU 应用仍未读取；普通 MIFARE 校园卡仍无真卡样本。
- 放弃：内置 FMCOS/复旦微专有密钥或任何 PIN；对 CPU 应用发 VERIFY；暴力枚举密钥；写卡、克隆、模拟；根据一张卡自动写成“福建师范大学”；读取余额、消费与门禁权限。
- 重新评估（2026-11-02 实测后）：dev7 已重贴该卡并确认 MIFARE 兼容区可读但完全空白（16 / 16、48 块全 0、GPB `69h`、MAD CRC 失败），D45 原先“从兼容区寻找校园数据”的假设不成立；不要为提高可读扇区数或寻找学校标识而放宽密钥或写卡。保留双接口识别与空白兼容区展示即可；CPU 应用需要发卡方 AID/密钥，当前公开手段无法读取。若未来要支持具体学校业务，必须先获得发卡方公开文档或授权样本。

#### D46 按 AN10787 修正 MAD 解析、GPB 与厂商块校验（已实现并真卡验证；official/preview 已于 D48 发布，dev7 未发布）

- 背景：D45 的逆向报告发现，`GlobalCardCatalog.parseMad` 与校园卡测试夹具对不上 NXP AN10787，属于确定性缺陷；即使真卡能读出扇区 0，显示出的 MAD 版本、AID 与校验也可能错误。本次先修规范实现，再等 dev7 真卡诊断。
- 根因（旧实现）：
  - 把块 1 首字节 `block1[0]` 当作 MAD 版本；实际它是 CRC，版本在扇区 0 块 3 的 GPB（第 9 字节）。
  - AID 从 `block1[1]` 开始读；实际块 1 = CRC（字节 0）+ Info（字节 1）+ 扇区 1–7 的 7 个 AID（字节 2–15），块 2 = 扇区 8–15 的 8 个 AID。
  - 把块 1/2 拼成 31 字节后按 15 个连续 AID 解析，跨过了 Info 与块边界。
  - AID 按大端读取；AN10787 规定块内低字节在前，数值 = `low | (high << 8)`。
  - 没有 CRC 校验、没有 GPB、没有 0x0000–0x0005 管理码处理。
  - `CampusClassicReaderTest` 的厂商块 BCC 写成 `0x42`（UID `<已脱敏 UID>` 正确异或为 `0x5D`），且 MAD 夹具 `01 00 01 00…` 是规范之外的构造；旧测试断言 `v1 · 0001`，等于把 bug 当成期望。
- 规范依据（AN10787 Rev. 7.5）：
  - 块 1 首字节 CRC；Info 低 4 位（MAD1）/低 6 位（MAD2）为卡发行方扇区指针，0 表示未指定。
  - GPB：bit7 DA（MAD 可用）、bit6 MA（多应用）、bit1–0 ADV（01=MAD1，10=MAD2）；`0x69` 为非个性化码。
  - CRC-8/MIFARE-MAD：多项式 `x^8+x^4+x^3+x^2+1`（0x1D），初值 0xC7，高位在前；AN10787 写的“预置 0xE3”是位反转后的等价初值。目录校验值 `"123456789"` = `0x99`；AN10787 Table 11 样本（`block1=89 01 01 08…`、`block2=03 10…`）的 CRC = `0x89`。
  - 管理码：`0x0000` 空闲、`0x0001` 缺陷扇区、`0x0002` 保留、`0x0003` 附加目录、`0x0004` 持卡人信息、`0x0005` 超出容量；`0xFFFF` 视为未使用。
  - 厂商块：UID0–3、BCC=UID0^UID1^UID2^UID3、SAK、ATQA（低字节在前）、8 字节厂商数据。
- 实现：
  - `GlobalCardCatalog.kt`：新增 `MadEntry`/`MadInfo`（`crc`、`computedCrc`、`crcValid`、`infoByte`、`publisherSector`、`entries`、`gpb`、`version`、`madAvailable`、`multiApplication`、`nonPersonalized`）、`crc8Mad()`、`parseMad(block1, block2, gpb = null)`、`gpbLabel()`、`parseManufacturerBlock()`、`sakLabel()`；`version` 改为可空，GPB 缺失或 DA=0 时为 `null`。
  - `MifareClassicTransport.kt`：`MifareBlockTransport` 增加可空 `sak` / `atqa` 默认值；Android 实现从 `NfcA.get(tag)` 读取，失败返回 null。
  - `CampusClassicReader.kt`：扇区 0 认证成功后读取块 0/1/2/3；块 3 只取第 9 字节 GPB，**不保存、不显示 Key A/Key B/访问位原文**；新增 BCC（通过/失败应为）、SAK（含 0x28 双接口解释）、ATQA、GPB、MAD 摘要、厂商数据字段；MAD 摘要包含版本、CRC、发行方扇区与带特殊码标签的 AID 列表。新增告警：BCC 失败、厂商块 SAK/ATQA 与 NFC 层不一致、块 3 不可读、GPB 0x69、CRC 失败、MAD2 标记与 1K 容量矛盾、DA=0 但块 1/2 含有效 MAD。
  - `GlobalClassicReader.kt`：同样读取块 3 GPB、厂商块 BCC/SAK/ATQA 与新版 MAD 摘要；不保存块 3 原文；只在 GPB 明确启用 MAD 时对 CRC 失败告警。
  - 安全边界不变：只尝试 `PublicKeyLibrary.MIFARE_CLASSIC` 的 4 个公开/出厂默认 Key A；不破解、不写卡、不克隆、不模拟、不发 PIN VERIFY。
- 验证（2026-11-02 完成）：三 flavor 各 **216 个 JVM 测试 / 29 个类 / 0 失败 / 0 错误**。新增/改写的规范向量测试覆盖：CRC 目录校验值 0x99、AN10787 样本 CRC 0x89、AID 小端与 7+8 布局、特殊管理码、CRC 失败、GPB 缺失、GPB 0x69、厂商块 BCC/SAK/ATQA、BCC 失败、MAD2-on-1K、块 3 不可读。`assembleDevDebug` 成功；dev7 APK `dist/SuperReader-1.9.0-dev7.apk`，13,607,222 B，SHA-256 `84a06336bf36104f4f1aaa19e8b005732ad629d6ae6bb878334834cadd6e7c21`（1.9.0-dev7/33，与 `app/build/outputs/apk/dev/debug/app-dev-debug.apk` 同一文件）。DEX 已确认含 `MAD CRC`、`发行方扇区`、`BCC 校验失败`。official 1.7.2/17 与 preview 1.8.0-preview7/31 已按同一源码同步重建（尺寸/哈希见第 0 节），三个 flavor 的 DEX 均含上述字符串；D45 记录的 official 1.7.1/16 与 preview 1.8.0-preview6/30 不含 D46 修复。
- 真卡结果（2026-11-02）：福师大卡（UID `<已脱敏 UID>`）接受公开 Key A，扇区 0 块 3 可读；BCC `5D` 校验通过；SAK `28h`、ATQA `0004h`；GPB `69h`（MAD1 / DA=0 / 非个性化）；块 1/2 全 0，MAD CRC 失败且没有 AID。D46 的 BCC/SAK/ATQA/GPB/CRC 展示路径已在真卡上跑通，但读到的只是空白兼容区。仍不读取 CPU 应用、余额、消费、门禁权限；MAD2 只检测不读取（1K 卡没有 0x10 扇区）。
- 放弃：旧的“CRC 当版本 + 大端 AID + 跨块 15 项”解析；为此保留兼容层；读取或展示扇区尾块密钥区；为让测试通过而修改期望；暴力破解或猜专有密钥。
- 重新评估（真卡判定树；2026-11-02 已在福师大卡上执行完毕，结果：`16 / 16` 可读、BCC `5D` 通过、SAK `28h`、ATQA `0004h`、GPB `69h`、MAD CRC 失败且无有效 AID；不要重复贴同一张卡追求不同结果）：
  1. 用 dev7 贴福师大卡并导出诊断，先看 `可读扇区`。若 `0 / 16（受保护）`，说明公开 Key A 未打开扇区 0，D46 的 MAD/BCC/GPB 不会出现；这是符合边界的结果，不要据此改密钥库。
  2. 若扇区 0 可读：核对 `BCC` 是否为 `5D（校验通过）`；失败说明厂商块可能被改写或不是标准 MIFARE 格式。
  3. 看 `SAK` 是否 `28h`、`ATQA` 是否 `0004h`；若与 NFC 层不一致，记录诊断文本。
  4. 看 `GPB`：`C1h` = MAD1/可用/多应用；`69h` = 非个性化；`82h` = MAD2（1K 卡会触发矛盾告警）；块 3 不可读则显示“未读取（扇区 0 块 3 不可读）”。
  5. 看 `MAD`：CRC 通过后，AID 列表才可当真；若 CRC 失败，只当原始线索。若出现 S1=0801 等注册 AID，也只能说明目录登记，不等于余额/门禁可读。
  6. 若块 0/1/2 可读但块 3 不可读，MAD 版本未知但 AID/CRC 仍会显示；不要为了拿 GPB 去尝试读其他扇区尾块。
  7. 任何时候都不要把“MAD/GPB 正确”写成“校园业务已解析”或“已支持福师大”；CPU 侧仍需发卡方密钥。

#### D47 独立实验室版：越界探测与一次性写入恢复测试（已实现并真机验证，未发布）

- 背景：用户明确授权“越界也无所谓，这个单独出 debug 版本和包名，快捷读出所有你需要的信息和写入测试什么的都行”，范围仅限用户自己的卡与独立调试包。正式版、预览版、开发版继续只读；实验室版不进官网、镜像、更新清单、GitHub 仓库或 Release，也不通过 QQ 分发（本机没有 QQ 交付工具）。
- 隔离方式：
  - `app/build.gradle` 新增 `lab` flavor：`applicationId "com.superreader.app.lab"`、`versionCode 2`、`versionName "0.1.0-lab2"`、应用名“卡阅实验室”、`PREVIEW=true`、`DEV=true`、`LAB=true`、`EXPERIMENTAL=true`、`UPDATE_CHANNEL="none"`；`lab.assets` 复用实验资源。lab1 是首次真卡探测包，lab2 只增加导出与版本号进位。
  - `BuildConfig.LAB` 是唯一开关：首页实验室入口、贴卡路由、写测试开关与 `writeBlock` 调用都先检查它。official/preview/dev 的 `LAB=false`，实验室类虽然随主源码编译进 DEX，但所有入口在运行时被拦截，行为仍为只读。若长期保留实验室版，应把实验室类移到独立 source set，避免发布包携带不可达代码（当前未做，属于已知取舍）。
  - 设置页在实验室版隐藏“检查更新”和“手机读卡桥接”；`openBridge/startBridge` 也拒绝执行。实验室版虽继承 `INTERNET` 声明，但实际不发起网络请求。
- 探测实现：
  - `protocol/LabProbe.kt`（新增）：基础分区记录 UID、技术列表、NfcA ATQA/SAK；ISO-DEP 分区记录历史字节/ATS、hi-layer、扩展 APDU 支持；按 `LabAidCatalog.ISO_AIDS`（37 个公开/规范 AID）逐个 SELECT，并探测 MF/EF 文件 ID、GET DATA `9F7E/9F4F/004F`、SFI 1–30 的 READ BINARY、SFI 1–8 的记录 1–4；20 秒预算，遇到 `61xx` 先 GET RESPONSE，逐条记录状态字与成功数据。
  - `internal class LabMifareProbe`：每个扇区依次尝试 `PublicKeyLibrary.MIFARE_CLASSIC` 的 4 个公开/出厂默认密钥（先 Key A 再 Key B），读所有可读块并保存**包括尾块原文**，支持 4K 卡扇区 32–39 的绝对块 128+ 寻址；统计可读块/受保护块/认证尝试。
  - 写入恢复测试（默认关闭，必须手动打开并二次确认）：候选块必须同时满足 `扇区 ≥ 1`、非尾块、16 字节全 `0x00`、且打开扇区的密钥为 `FFFFFFFFFFFF` 或 `000000000000`；流程为备份原块 → 写入标记 `4C41422D54455354A55A010203040506` → 读回校验 → 恢复备份 → 再读回校验。恢复失败会给出醒目告警并保留失败信息；不会选择尾块、非零块、受保护块或 CPU 应用。
  - `MifareClassicTransport.kt`：接口新增 `writeBlock` 默认抛 `UnsupportedOperationException`，Android 实现校验 16 字节后调用 `MifareClassic.writeBlock`；只有实验室写入测试会调用它。
  - `ui/screens/LabScreen.kt`（新增）：固定警告“仅用于你自己的卡”、写测试开关 + `AlertDialog` 确认、“贴卡即开始”、分区报告、告警、复制报告到剪贴板、**导出完整 TXT**、清空。导出使用 SAF `ActivityResultContracts.CreateDocument("text/plain")`，由系统文件选择器决定保存位置，`ContentResolver.openOutputStream` 以 UTF-8 直接写入 `LabReport.toText()`，默认文件名 `卡阅实验室-yyyyMMdd-HHmmss.txt`；不需要存储权限、不联网，成功/失败用 Toast 提示。导出绕开剪贴板长度限制，是 lab1 报告被截断后的修复。`ui/screens/HomeScreen.kt` 在 `BuildConfig.LAB` 时显示“实验室深度探测”入口；`MainActivity` 在实验室页优先把 Tag 交给 `runLabProbe`，不进入普通只读流程。
- 安全与隐私：
  - 尾块原文可能包含 Key A（通常读回全零）、访问位与 Key B；报告可能含密钥材料，只在本机显示、复制或导出到用户选定的文件，禁止公开分享。实验室版不自动上传、不写历史、不写入卡包；导出目标完全由用户在系统文件选择器中选择。
  - 写入测试只针对出厂默认密钥打开的空白块，不做密钥破解、不发 PIN VERIFY、不写 CPU 应用、不写尾块；先备份再写，恢复失败会明确报告。它不是通用写卡器。若写入过程中应用崩溃或断电，候选块可能保留测试标记；报告已记录原始数据，可按原始数据人工恢复，遇到此情况不要重复写入。
  - 实验室版与正式/预览/开发包名、数据目录与版本号均独立；四者同为 debug 签名，但因包名不同可同时安装，历史/卡包不共享。
- 验证（2026-11-02 完成）：`compileLabDebugKotlin` 与 `assembleLabDebug` 成功；official/preview/dev/lab 各 **222 个 JVM 测试 / 30 个类 / 0 失败 / 0 错误**。新增 `LabProbeTest` 6 个用例：AID 目录唯一/大写/十六进制且包含 PSE/PBOC/eMRTD、报告文本包含分区与告警、全量 dump 含尾块、写入测试通过并恢复、关闭时不写、MAD 密钥打开的扇区跳过写入、受保护扇区不出现成功写入。lab1 APK `dist/SuperReader-0.1.0-lab1.apk`，13,933,902 B，SHA-256 `b2469a90da2b2405c5294d8c15a34c3af04a714e1183bce67ab8b37bc5c3e946`；**lab2 导出包** `dist/SuperReader-0.1.0-lab2.apk`，13,639,990 B，SHA-256 `8a70a31423e2dcecc7c51f5e955e177dbbdfee8b2ef58481c69bef3cd68c74cc`。aapt 确认 lab2 为 `com.superreader.app.lab`、versionCode 2、`0.1.0-lab2`、应用名“卡阅实验室”、minSdk 26/targetSdk 35；DEX 已确认含 `写入恢复测试`、`实验室深度探测`、`MIFARE 尾块`、`CreateDocument`、`卡阅实验室-`、`报告已导出`、`无法打开导出界面`、`长报告请点右上角`。lab2 的 official/preview/dev/lab Kotlin 编译均通过，lab 单测 222 / 30 类 / 0 失败 / 0 错误；导出已在真机文件选择器完成保存（13:31 报告含固定尾行），详见下方 13:31 记录。
- 真卡实测（2026-11-02 13:08，`卡阅-lab-卡1.txt`；UID 与 12:41 的 dev7 福师大诊断一致）：
  - 卡片：UID `<已脱敏 UID>`，技术 `IsoDep / NfcA / NfcA / MifareClassic / NdefFormatable`，ATQA `0004h`，SAK `28h`；MIFARE 概要为 1K / 16 扇区。与 D45/D46 分析的福师大双接口卡是**同一张卡**，不是另一张空白测试卡。
  - ISO-DEP：连接成功；历史字节 `20 90 00 00 00 00 00 97 9F F4 A1`，无 hi-layer，支持扩展 APDU。37 个公开 AID 中只有 PSE `1PAY.SYS.DDF01` 返回 `9000`（FCI `6F15 840E 315041592E5359532E4444463031 A503 880101`）；PPSE 与其余支付/交通 AID 全部 `6A82`。SELECT MF `3F00` 返回 `9000`，其余 12 个文件 ID 全部 `6A82`；GET DATA 全部 `6A86`；SFI 1–30 与记录 1–4 没有可读文件。
  - MIFARE：报告可见扇区 0–7 全部由出厂 Key A `FFFFFFFFFFFF` 打开；块 0 = `<已脱敏厂商块>`（BCC `5D` 与 UID 异或校验一致，SAK `28`，ATQA `0004`）；其余数据块全 0；尾块均为 `00 00 00 00 00 00 FF 07 80 69 FF FF FF FF FF FF`，GPB 为 `69h`（非个性化）。
  - 与 12:41 dev7 诊断合并：dev7 已读 **16 / 16 扇区、48 个数据块全部为 0**；PSE 读记录 `00 B2 01 0C 00` 返回 `6A83`（目录为空）；GPB `69h`；MAD CRC 失败（块 1/2 全 0，没有有效 AID）。因此可以确认：**这张福师大卡的 MIFARE 兼容区是出厂空白，没有隐藏的校园业务数据；CPU 侧也只暴露一个空 PSE，所有公开 AID 均不可访问。** 这不能证明整张卡没有数据——CPU 应用可能存在，但当前没有公开的 AID、目录或密钥可读。
  - 报告完整性（13:08 的 lab1 报告）：文本在“扇区 7”的尾块说明后结束，缺少扇区 8–15、`读取统计`、`写入测试` 与固定尾行“说明：本报告来自卡阅实验室版……”（`提醒` 段仅在存在告警时生成，不能单独作为完整性依据）。`LabProbe` 只有在全部探测结束后才一次性生成报告并固定追加统计、写入测试与尾行，所以这份文件是**复制或保存时被截断**，不是探测中途停止。扇区 8–15 的数据块已由 dev7 报告覆盖（全 0），但这张 lab 报告没有给出它们的尾块原文；写入测试是否开启、是否执行、恢复是否成功，均不能从这份文本确认。13:31 的完整导出已补齐这些内容，见下条。
  - 导出修复：lab1 只能把报告复制到剪贴板，长报告会被部分应用截断；lab2 增加右上角“导出”，贴卡完成后由 App 通过系统文件选择器直接写 UTF-8 TXT，文件末尾固定尾行可用于判断完整性。导出不经过剪贴板、不自动上传；lab2 的导出已在 13:31 完整跑通。
- 真卡实测（2026-11-02 13:31，`卡阅实验室-20261102-133134.txt`，lab2 SAF 导出）：
  - 完整性：文件以固定尾行“说明：本报告来自卡阅实验室版……”结束，包含扇区 0–15、`读取统计` 与 `写入测试`；文件名与 lab2 默认命名一致，说明 SAF 导出路径可用，剪贴板截断问题已绕过。
  - 读取：`可读扇区 16 / 16`、`可读块 64`；全部由出厂 Key A `FFFFFFFFFFFF` 打开。块 0 仍为 `<已脱敏厂商块>`（BCC `5D`、SAK `28`、ATQA `0004`）；所有数据块全 0；16 个尾块均为 `00 00 00 00 00 00 FF 07 80 69 FF FF FF FF FF FF`，GPB `69h`。
  - ISO-DEP：PSE 仍返回 `9000`（FCI `6F15 840E 315041592E5359532E4444463031 A503 880101`），PPSE 与其余公开 AID、文件 ID 全部非 `9000`；GET DATA 全部 `6A86`；SFI 与记录没有可读文件。与 13:08 一致，CPU 侧仍是空 PSE。
  - 写入测试：测试块为扇区 1 · 块 4，是首个满足“扇区 ≥1、非尾块、全 0、出厂默认密钥”条件的块；原始数据全 0；写入标记 `4C 41 42 2D 54 45 53 54 A5 5A 01 02 03 04 05 06`（`LAB-TEST` + `A5 5A 01..06`，与 `LabProbe.MARKER_HEX` 一致）；写入校验通过；恢复原始数据通过，读回全 0；结果“通过：写入可读、已恢复”。这是首次真卡写入-恢复验证，卡已恢复原状。
  - 结论：lab2 的探测、导出与一次性写入恢复路径均已在真机跑通；写入测试只证明该空白兼容区的数据块可由出厂 Key A 写入并恢复，不证明可写 CPU 应用、尾块或受保护扇区，也不改变正式/预览/开发的只读边界。
- 未验证：CPU 应用内容、余额、交易与门禁权限仍未读取，且按目前公开手段不可达；写入测试的失败/恢复失败分支尚未实际触发（本次一次通过）；普通 MIFARE 校园卡仍无真卡样本；剪贴板复制长报告仍会被截断，应使用导出。福师大卡的 MIFARE 兼容区读取、BCC/SAK/ATQA、GPB 与 MAD 失败结果已由真卡验证，但**不能写成“已支持福师大校园业务”**。
- 探测局限：`LabIsoProbe` 目前在所有 AID 尝试完后先 `SELECT MF 3F00`，再统一扫 SFI/记录；对“只有 PSE 可选中、目录只在 PSE 上下文内可见”的卡，可能漏读 PSE 目录。此次福师大卡已由 dev7 在 PSE 选择后立即读 `00 B2 01 0C 00` 得到 `6A83`，所以“目录为空”的结论成立；其他卡若需要，应在成功选中 AID 后立即按 FCI 的 SFI 读记录。
- 使用步骤（交给用户）：
  1. 安装 `dist/SuperReader-0.1.0-lab2.apk`；它与正式/预览/开发版可共存。
  2. 打开首页“实验室深度探测”；第一次先保持写入测试关闭，贴卡读取。报告完成后点右上角“导出”，在系统文件选择器里选定位置保存完整 TXT；长报告不要再用剪贴板复制。
  3. 确认报告中的可读扇区、尾块与候选空白块后，再决定是否打开写入测试；打开时需在对话框中确认。
  4. 贴卡后等待报告完成；写入测试会显示备份、写入、校验、恢复、再校验的结果。
  5. 报告含尾块原文，不要发到公开群组或仓库；需要他人分析时先删掉尾块行。
  6. 导出的 TXT 末尾必须出现“说明：本报告来自卡阅实验室版……”。缺少这一行说明保存被截断，应重新导出；报告缺少 `写入测试` 段也不能判断写入是否执行。
- 放弃：任意块写入、专有密钥破解、CPU/FMCOS 应用读写、尾块写入、批量写卡、克隆/模拟、发布实验室版、让实验室功能进入正式/预览/开发包。
- 重新评估：若找不到符合候选条件的块，不要放宽条件硬写；若写入失败或恢复失败，先停止并保留报告，不要拔卡前重复尝试；若用户希望长期保留实验室版，优先把实验室源码迁到独立 source set，并从发布 flavor 的 DEX 中移除；若真卡报告显示 Key B 等敏感材料，后续报告输出应考虑默认遮罩；报告缺尾行时按截断处理，不要据此判断探测失败或写入成功；这张福师大卡的 MIFARE 兼容区已确认为出厂空白，不要再用换密钥、换扇区的方式重复尝试同一区域；若用户要继续，只能依赖发卡方公开资料或授权，不应放宽只读边界。

#### D48 1.7.2 / 1.8.0-preview7 发布（已完成）

- 发布范围：official 1.7.2 (17) 与 preview7 (31)。dev7 (33) 与 lab2 (2) 保持本地，不写入清单、不建 Release、不公开分发；公开仓库与站点不含实验室/解密能力。
- 站点：`site/data/releases.json` 与 `dist/qsite/data/releases.json` 字节一致，SHA-256 `67c188d42742bf2158553d2d0002a44be27e89d5d9b341b97b253966d7f7d940`；`site/downloads/` 现有 14 个 APK（新增 1.7.2 与 1.8.0-preview7，旧包保留）；`check-site.mjs` 与 `check-qsite.mjs` 通过，镜像总量 24.4 MiB。
- 镜像站：Qoder Sites 使用 actionId `16a8ab5c-78d2-464f-b489-828e5751c7bf` 重新 prepare/publish，`published: true`，域名 `https://superreader-update-ch09cuq83vg.qoder.website/`；线上清单经 WebFetch 复核为 1.7.2 / preview7。旧 actionId `f57759d3-1ce2-4e52-9c0f-9b4b9cfeaf32` 已被取代。
- 公开仓库：`ZSOF-Rui/SuperReader` 新提交 `e005814`，父提交 `3ed7cc8`，只含站点/文档/安装包，不含核心源码。本次本机代理 `127.0.0.1:7890` TLS 握手失败，改用 GitHub Git Data API（`api.github.com` 经 DoH 解析 + `--resolve`）创建 blobs/tree/commit 并快进 `refs/heads/main`；没有 force push。
- Release：`v1.7.2`（latest，release id 431116791，APK 11,970,209 B + `SHA256SUMS`）与 `v1.8.0-preview7`（prerelease，release id 431116813，APK 13,639,990 B + `SHA256SUMS`）；两个 tag 都指向 `e005814`。旧 `v1.7.1` 与 `v1.8.0-preview3` 保留。
- CI 与复核：GitHub Actions 的 Site check 与 Deploy site to GitHub Pages 均针对 `e005814` 运行成功；`raw.githubusercontent.com` 取回的清单与本地字节一致，下载的两个 APK SHA-256 分别为 `3a4fda82…c14d` 与 `28ccd164…707c`，与清单一致。本机直连 Cloudflare 自定义域名被重置，因此未直接抓取官网页面；Pages 工作流自身的 `check-site.mjs` 已校验部署产物。
- 未改变：六张实验卡、ICOCA/PASMO、NETS FlashPay、全球卡种目录、地方交通卡与两项实验证件仍未真卡逐张验收；本次没有新增解密或写卡能力，也没有把未验证卡种写成“已支持”。

#### D49 四版本层级晋升、启动自动检查更新与实验室增强（2026-11-03，本地完成，未外发）

- 版本与晋升：official 1.8.0 (18) 承接原预览版能力（`PREVIEW=true`：四套配色、回乡证/台胞证实验证件、全量产品名、全球公开 BIN 与实验 assets）；preview 1.9.0-preview1 (32) 承接原开发版能力（`DEV=true`：手机读卡桥接与开发设置项），仍不含 LAB；dev 1.9.0-dev8 (34) 继续内部验证；lab 0.1.0-lab3 (9003) 加强探测。四个 flavor 均保持 `EXPERIMENTAL=true`，`EDITION` 分别保持 `stable` / `preview` / `dev` / `lab`，包名不变。lab 使用高位 versionCode 9003，避免预览通道的 32 被启动检查误判为实验室更新。
- 启动更新：`ReaderViewModel.checkStartupUpdate()` 在启动 900 ms 后异步并发查询官网、GitHub 与镜像站三路清单；只有发现更高 `versionCode` 且该版本未提示过时才弹窗。`SettingsStore.promptedUpdateCode()` 记录已提示版本，同一版本只提示一次；弹窗只提供“打开下载 / 稍后”，不自动下载、不静默安装、不上传卡片数据。设置里的手动检查保留。`UpdateChecker.expectedPackage()` 对 dev/lab 返回 `null`，official/preview 仍校验包名，防止跨包误报。
- 实验室增强：MIFARE Classic 转储增加值块结构校验与尾块访问位解码（C1/C2/C3，校验失败按原始字节保留）；新增 Ultralight/NTAG 的 GET_VERSION、完整页面转储、UID/锁定位/OTP/能力容器标注与 NDEF CC 识别；新增 FeliCa IDm、系统码列表、厂商码与公开服务码（八达通、日本 IC、Edy、KMT、MRTJ）0–3 块读取；报告头加入 `appVersion`、`device`、`elapsedMs`。仍然不发送 PWD_AUTH、不写卡、不克隆、不模拟；写入测试仍仅限本人卡、显式开关、扇区 ≥1、非尾块、全零且由公开/出厂默认密钥打开的块，执行一次性写入-校验-恢复。
- 构建与测试：四 flavor debug 构建成功（release 仍无签名，未分发）；四 flavor 单测各 225 项、0 失败、0 错误，包含新增的值块/访问位解码和报告元数据测试；`check-site.mjs` 与 `check-qsite.mjs` 通过。镜像仅保留最新两个 APK，总量 26.1 MiB；旧 1.7.2 与 preview7 仍在 `dist/` 与 `site/downloads/`，未覆盖。
- 构建指纹：official 13,656,354 B / `219326bd95ad12fc2b3b98c1c6fa3f6b7be987f4a304b58375024d76cd4d4218`；preview 13,656,374 B / `2c1f8d63db6bf1fd6e07ac8776b866515c3aa0c2493edb90f44a77969ddb3aff`；dev 13,656,378 B / `9af32a6ea27b47c391e00796ee098718aa331295b718429b4f3aaea8c8e88723`；lab 13,656,378 B / `6ce30606a42e94620f5adbcf27e9fa31e7ade963d1ac356df565ecd6cac998f1`。四个 APK 均为 debug/测试签名。
- 站点与清单：`stable` 1.8.0 (18) 与 `preview` 1.9.0-preview1 (32) 已写入 `site/data/releases.json`，同步到 `dist/qsite/data/releases.json`；描述与隐私文案改为“启动后与手动检查更新”，不再写“只在手动检查时联网”。**本次未推送 GitHub、未发布官网/qsite、未创建 Release**，等待用户明确指示。
- C→D skill 迁移：7 个目录 junction 已指向 `<LOCAL_TOOLCHAINS>\toolchains`（`.codex`、`.codearts`、`.codeartsdoer`、`.agents`、`.dsh` 与两个 `.codebase-cli` 版本）；`<USER_HOME>\.qoder` 原本已指向 D，未触碰；迁移备份已清理。清单见 `SKILLS-AGENTS-HANDOFF.md`。
- 未改变：所有新增/既有卡种仍未真卡逐张验收；实验室报告含尾块原始字节与可能可见的 Key B，仍然只在本书机保存、不自动上传；公开仓库继续不含实验室/解密能力。

#### D50 本机导入密钥、实验室交通卡深读与线路/站点解析修复（2026-11-05，本地完成，未外发）

- 版本：preview 1.9.0-preview2 (35)、dev 1.9.0-dev9 (37)、lab 0.1.0-lab4 (9004)；official 仍 1.8.0 (18)，本次未升版本、未出新包（线路/站点修复在共享源码里，随下一次正式版晋升一起出包）。`site/data/releases.json`、`dist/qsite/data/releases.json`、`site/downloads/` 与 `dist/qsite/downloads/` 全部未改，仍是 D49 的 1.8.0 (18) / 1.9.0-preview1 (32)，因此 `UpdateCheckerTest` 的清单断言无需改动，线上用户也不会被引导到未发布的包。
- 导入密钥（#152）：新增 `CardKeyStore.kt`（`filesDir/card_keys.json`，最多 32 把，只接受 12 位十六进制的 6 字节密钥，支持空格/冒号/短横线/等号分隔与 `标签: 密钥` 形式，重复值丢弃）；`PublicKeyLibrary.forCard(extra)` 把导入密钥接在 4 把公开密钥之后并按十六进制去重，读取顺序与识别结果不受影响；`GlobalClassicReader` / `CampusClassicReader` / `CardReader` / `LabProbe` 都接收 `extraKeys`。设置页新增“MIFARE 密钥库”面板（`SettingsScreen.kt`，仅 `BuildConfig.DEV` 可见）：从文件导入（`OpenDocument("*/*")`）、粘贴、逐条删除、清空确认；界面用 `maskKey` 只显示前 4 位与后 2 位，实验室报告对导入密钥只写“本机导入，值不导出”，`buildDiagnosticText` 的入参根本没有密钥，所以诊断导出也不含密钥。普通 flavor 仍受 `MAX_AUTH_ATTEMPTS = 168` 自限，实验室另加 25 秒 MIFARE 预算（`LabProbe.kt:810`）。
- 实验室交通卡深读（#153）：`LabProbe.transitLines()`（`LabProbe.kt:339`）在 20 秒预算内读取 FCI 标签、`9F4D`/`DF4D` 日志入口、`GET DATA 9F4D/DF4F/9F4F/DF4F`、`READ BINARY 0x15/0x17`（含 6..8 字节管理城市码）、`80 5C 00 02 04` 余额、`GET DATA 9F79`、以及 0x18/0x1A/0x1E 与日志记录的逐字段解码；SFI 1–30 逐文件枚举记录。用户 2026-11-05 的黄山卡导出证实旧包只探到 SFI 1–8 的 EMV 模板，而该卡 EC 侧的日志入口在 FCI 里是纯 PBOC SFI `0x0B`/`0x0C`（10 条），`城市一卡通公共应用 A00000000386980701` 返回 `6A82`——新路径正好覆盖这些旧包没碰过的文件。
- 线路与站点（#154）：`TUnionReader.kt:49` 从 0x17 的 6..8 字节取管理城市并作为 `cardCityCode`（`:71`、`:75`、`:108`），使 32 字节的 1E 记录不再因缺城市而查不到表（`TransitParsing.kt:159`）；记录自带城市需先在 `cities_tu.csv` 命中才采信。`TransitDatabase.kt:61-72` 允许 TU↔CU 跨标准取同一城市的表，`:108` `candidateForms` 同时尝试十六进制、十进制与补零形式（卡里写 `0012`、表里存 `0018` 这类差异现在能对上）。0x18 消费记录本身没有线路字段，无线路时显示终端号；线路名查不到时 `TransitParsing.kt:176-203` 显示卡内编码“线路/站点码 00xx”（不冒充线路名），合并进 18 记录时也保留该编码（`:246`）。`DolLogs.kt:254-265` 让电子现金日志按 `9F4E`/`9F1C` + 卡城市解析站点，`:308-319` 的 `readableText`/`isPlainText` 修掉一个真实缺陷：BCD 终端号此前会被当成 GBK“文本”显示成乱码。城市无站点表时给出点名城市代码与 `stationCityCount()` 的提醒。
- 数据覆盖事实（2026-11-05 用本地 `tripreader-data-master/` 逐行核对，注意它在仓库根、被 `.gitignore` 排除，不在 `.tmp/`）：上游公开数据共 50 个站点文件、4,178 条站点行，按 `City,Code,Type,Line,Station` 组织（4 位=线路，6/8/12 位=车站，同一城市可能同时有 `metro-tu.csv` 与 `metro-1e-tu.csv` 两套编码，如绍兴 `00890001`=姑娘桥 与 `413101907785`=越州大道）。逐条比对结果：4,178 条全部已合并进 `transit_map.csv`（26,473 行，命中率 100%），也就是说我们的表不比读卡识途少，读卡识途的 APK 里也没有任何私有站点库（`unzip -l` 只有 `NotoColorEmojiCompat.ttf` 与 `baseline.prof`）。上游只覆盖约 49 个城市+文件组合，其中地铁 38 个文件、公交仅上海/大连/太原 3 个；合并后 `transit_map.csv` 里带站点行的城市为 34 个 TU（33 个有地铁，太原只有公交）与 5 个 CU，卡种目录 339 城。黄山 `3710` 与卡内 `9F11` 前缀的 `3937` 都没有表。上游自己的 `Beijing/README.md` 写明“北京一卡通（非交联卡）暂无法识别轨道站点和公交线路”，App 文案也有 “This app does not have access to official database. The result is likely to be inaccurate.” 与“苏州…不支持站点名与公交线路显示”。所以未显示站名的残余原因是城市表覆盖，而不是解码能力；公交内部线路号（如太原 `0012`→13 路）无法从编码本身推出，只能靠城市表。
- 进出站显示机制：1E 记录的 `data[0]` 类型字节 0x01/0x03=进站、0x02/0x04=出站，进/出各写一条记录、各带自己的站码，因此“显示进出站点”=两条记录各自查表（我们已是两条行，并把 0x18 消费记录合并到出站行）；读卡识途用 `tran_line_station_left`/`tran_line_station` 两个文本位在同一行放线路与站点，另有 `menu_station_zh`“Stations in Chinese”开关与“Station A is incorrect. It should be B.”纠错提交入口来维护城市表。
- 测试：四 flavor 单测各 242 项、0 失败、0 错误。本轮新增/改写 `CardKeyStoreTest`（6 项：格式、标签、去重、`forCard` 顺序与来源说明）、`LabProbeTest.keepsImportedKeyValuesOutOfTheReport`（导入密钥值不进报告、且靠导入密钥打开的扇区不会被选作写入测试）、`TransitParsingTest` 2 项（无匹配站点时显示卡内编码、合并后保留）、`DolLogsTest` 2 项（日志站点解析、无可读文本时终端字段为空）。
- 模拟器验收（preview2，720×1280 AVD）：设置页“MIFARE 密钥库”面板渲染正常（截图 `.tmp/keys.png`）；粘贴非法 13 位文本→“未识别到 12 位十六进制密钥”；粘贴 `A1B2C3D4E5F6`→“已导入 1 把密钥，仅保存在本机”，列表行显示“导入密钥 / A1B2 ···· F6 / 删除”，清空确认文案“将删除本机导入的 1 把密钥，读卡时只剩内置公开密钥。”→“已清空本机密钥”。验收后已关闭模拟器。
- 构建指纹：preview2 13,984,054 B / `972a8c3170df920f716a72dafd7662824ead76226c935777daccfcdc8309f0d8`；dev9 13,984,020 B / `81969e1f4977f7eb73037a1e70e0d339ea9ad8cf5923a2ec4ccb83d81103ae65`；lab4 13,984,040 B / `97c206793a73cba1518fca178ebd6436ecc76968a16e6fb0a4463e31fbe8477a`。三包 DEX 已确认含 `本机导入`、`值不导出`、`密钥库`、`线路` 字符串；official 1.8.0 的 debug DEX 因未做 minify 仍带这些字符串，但 `BuildConfig.DEV=false` 使入口与读卡路径都不可达。
- 未做：未推送 GitHub、未发布官网/qsite、未建 Release、未发 QQ；`dist/` 只新增三个 APK，未覆盖任何已发布 APK。真机待验收：用 lab4 重贴黄山卡确认 0x15/0x17/0x18/0x1A/0x1E 与 `0x0B`/`0x0C` 日志能读出、总耗时受预算约束；用 preview2 导入一张真实校园/门禁卡的密钥后复核扇区读取与“值不导出”。

#### D51 站点表城市名串城修正（2026-11-05，本地完成，未外发）

- 触发：用户看 `transit_map.csv` 发现 `TU,3910` 的福州地铁 2 号线站点（苏洋、金屿、福州大学、董屿·福建师大…）城市列写成“抚州”。
- 根因：上游 `tripreader-data` 的站点 CSV 只有英文/拼音城市名与城市代码，合并时按拼音名回填中文城市，而交通联合目录里有两对同音城市——`3050 Jiangsu Suzhou 苏州` 与 `3740 Anhui Suzhou 宿州`、`3910 Fujian Fuzhou 福州` 与 `4370 Jiangxi Fuzhou 抚州`，同名匹配取错，导致 `TU,3910` 的 23 行写成抚州、`TU,3050` 的 175 行写成宿州（那 175 行的站点是木渎、金枫路、东方之门、时代广场，确为苏州 1/2 号线）。城市代码本身没错，`resolveStation` 按代码查表仍能命中，所以线路与站名一直是正确的，只有结果页副标题的城市名串城（`TransitParsing.kt` 取 `station?.city` 优先于卡内城市）。
- 修正：按 `cities_tu.csv` 的城市代码逐行改写 `city` 列，`TU,3910` 23 行→福州、`TU,3050` 175 行→苏州；改后全表再无任何“宿州/抚州”站点行（两城实际都没有轨道站点表）。字节数不变（同长度中文），CSV 仍是 UTF-8 无 BOM + CRLF。
- 全表复核：用脚本比对 `transit_map.csv` 每一行 `(standard, cityCode)` 与 `cities_tu.csv` / `cities_cu.csv` 的中文城市名，修正后 **0 处不一致**；CU 侧本来就无串城。同时发现一个**未修的疑点**：天津站点表 176 行按 `TU,1121` 建（上游 `Tianjin/metro-tu.csv` 的 City 就是 1121），而我们的城市目录里天津是 `1100`、`1121` 不在目录内。若真卡 1E/0x17 给出的是 `1100`，天津站点会查不到表；这需要一张天津卡实测才能定，暂不改数据（改键会让上游原始编码失去对应）。
- 守卫测试：新增 `app/src/test/java/com/superreader/app/data/TransitMapDataTest.kt` 3 项——`everyStationRowCityMatchesTheCityCode`（全表城市名必须等于城市目录）、`keepsHomophonicCitiesApart`（3910 全为福州且含“福州大学”、3050 全为苏州且含“木渎”）、`resolvesTheHomophonicCitiesThroughTheCatalog`（四城代码↔中文名对照）。四 flavor 单测各 **245 项、0 失败、0 错误**。
- 版本与包：preview 1.9.0-preview3 (36)、dev 1.9.0-dev10 (38)、lab 0.1.0-lab5 (9005)，official 仍 1.8.0 (18) 未动。`dist/` 新增三个 APK，未覆盖任何已发布包，站点、`site/data/releases.json`、`dist/qsite/` 与公开仓库均未改。指纹：preview3 13,689,142 B / `61935b53b91415e6a97bf53f67b3bbc7a8651004fa4dbc87c15a9934376b4b49`；dev10 13,689,146 B / `ba3cfddd2231a50bf8f998b08f79dad32925098923b92909e60ecedb2de1a012`；lab5 13,689,142 B / `b9be72411a144d3bf5d197817abe78aca92fe266098d90b524e6378d72d41537`。三包均 `apksigner verify` 通过（Android Debug 证书、v2 方案，与上一版同一签名，可直接覆盖安装）；`aapt2 dump badging` 确认 preview3 为 `com.superreader.app.preview / 36 / 1.9.0-preview3`；从 APK 内解出的 `assets/data/transit_map.csv` 已确认含 `TU,3910,福州,地铁,0235,2号线,福州大学` 与 `TU,3050,苏州,地铁,00010040,1号线,木渎`。注：新三包比上一版小约 288 KB，逐条目比对压缩后大小只差 12 字节，差的是 zip 对齐填充（上一版 dex 按页对齐），不是内容缺失。
- 已发布包的残留影响：线上 1.8.0 (18) 与 1.8.0-preview7 的站点表仍带这两处错城市名，随下一次正式版晋升一起修好；用户如果只看正式版，福州/苏州卡片的城市名会继续显示成抚州/宿州。
- 未做：未推送 GitHub、未发布官网/qsite、未建 Release、未发 QQ；串城后的城市名显示效果未真机复核（需要一张福州或苏州的交联卡）。

#### D52 跨城乘车解析修正与分城市取位规则（2026-11-05，本地完成，未外发）

- 触发：用户用 lab5 重贴黄山卡，导出 `<LOCAL_IMPORT_DIR>\卡阅实验室-20261105-174550.txt`，并给出读卡识途同一趟车的截图——读卡识途显示“黄山市 / 公交”，卡阅却把 2025-08-04 16:45 那趟 2.0 元公交显示成“地铁 · 16号线 · 北京”，消费行与进站行都错（“你这个错的离谱啊”）。
- 根因一（城市取错）：`TUnionReader.kt` 与 `LabProbe.kt` 都按“时间戳之后两字节”读 1E 记录的使用城市，实测该卡记录尾部是 `…20250804164546 0000 1239 3710 FFFFFFFF 000000000000`，使用城市 `3710`（黄山）在**第 36 字节**，偏移 32 处读到的是 `0000`；于是退回 0x17 管理信息里的发卡城市 `1000`（北京），拿北京的表去查黄山公交的记录。新增 `TransitParsing.journeyUsageCity()`：按字节对齐扫记录尾部，取第一个在 `cities_tu.csv` 命中的 4 位代码，`1239` 不在目录内所以不会被误认；查不到才回退终端号前 4 位与发卡城市，且**乘车城市优先于发卡城市**。
- 根因二（假阳性来源）：`TransitDatabase.resolveStation()` 允许候选串**包含**表内编码，而补城市码后又生出了 `cityKey + raw`。北京的线路级编码 `1000` 既是城市码又是 16 号线，任何以 `1000` 开头的候选（本次是 `1000` + 终端号 `413180089363`）都会被说成“北京地铁 16 号线”。现在只允许**整条编码相等**；`candidateForms()` 保留原样（前 4/6/8 位及其十进制/补零形式），所以北京 6 位、上海/合肥 8 位、杭州 12 位（靠 `cityKey + raw`）仍按真实卡片字段命中，已用测试固化。
- 根因三（文案串味与重复行）：0x18 消费记录此前把配对旅程记录的 `subtitle` 首段当交通类型，会把“线路/站点码 00xx”显示成标题；站点名为空时标题变成空串。现在改用 `journeyKind()`（从配对记录的 `mode` 映射地铁/公交/轮渡/出租），无线路名时按“公共交通”兜底且城市未知就不猜城市；`pairsWithJourney()` 要求同一天且时间差 ≤240 秒才算同一趟车，`journeysByTerminal` 排除进站记录（对应另一台闸机）；`mergeJourneysAndFares()` 对 0x06 单条乘车记录也参与合并，公交一趟只显示一行。0x06 不再因查到地铁行而被判成进站（进站不参与配对，会多出一条重复行）。
- 真卡逐条核对（同一份 dump 里全部非空记录，用一个临时测试把解析结果按界面字段导出到 `.tmp/audit-display-20261105.txt` 后删除该测试）：合并后共 **3 行**（修复前是 4 行且城市/线路全错）——
  `2025-08-04 16:45:46 cents=200 mode=BUS title=公交 乘车 sub=线路/站点码 0015 · 黄山 · 乘车 city=黄山 terminal=413180089363 balance=500`、
  `2025-07-29 07:39:42 … 黄山 terminal=413101925078 balance=700`、
  `2025-01-19 22:19:49 cents=900 mode=TOP_UP title=充值 sub=北京 · 电子钱包充值 city=北京`。
  与读卡识途的“黄山市 / 公交”一致；黄山 `3710` 在上游没有任何站点表（50 个上游文件、4,178 行里 0 行），因此线路名给不出，只能显示卡内编码。`LabProbe` 的旅程记录“后半”行改为打印第 36 字节的`城市=`并附`尾段=`（偏移 32 起的全部尾部），便于下次换卡核对偏移；两处“没有可读的 SFI 文件/记录”文案补上“（当前所选应用下）”，因为扫描跑在 MF/3F00 上下文里，而交通应用内的 15/17/18/1E 在下一节深读里确实读到了。
- 分城市取位规则（#157）：上游各城市 README 的“识别方式”里有 4 个城市不是“整串/前缀”取法，此前查不到站名。新增 `app/src/main/assets/data/transit_code_rules.csv`（`cityCode,source,start1,end1,start2,end2`，位数按十六进制字符、从 1 开始）：福州 `3910` 与贵阳 `7010` = 编码字段 3-4 位 + 7-8 位，青岛 `4520` 与西安 `7910` = 终端号 9-12 位。`TransitDatabase` 只在**该城市自己声明了规则**时才放开两位编码（深圳 CU 表的 1/2 位运营商码仍被拒，因为上游没写取位方式），规则候选同样只允许整串相等；`resolveStation()` 新增 `codeField` / `terminal` 两个入参，1E 与 18 路径分别传入。仍**未实现**的规则：苏州/沈阳公交“5-8 位 10 进制”、洛阳公交“前 2 位 16 进制或 6-8 位 10 进制”、深圳“18 文件，终端号”（上游未给位序）——这三类在上游都没有对应的站点数据文件，加了只会增加误认，等真卡再定。
- 测试：四 flavor 单测各 **259 项、0 失败、0 错误**（D51 时 245 项）。新增 `TransitRealRecordTest`（7 项，直接加载 `app/src/main/assets` 里的真实表）：跨城记录取黄山而非发卡城市北京、同趟多条记录城市一致、消费记录继承乘车城市与公交类型、公交一趟只有一条、充值仍按发卡城市、别的城市的终端号在北京查不出线路、北京/上海/杭州仍能解析线路与站点；新增 `TransitCodeRulesTest`（7 项）：福州“苏洋/2 号线”、站点未知时仅给线路、贵阳“窦官”、青岛终端 9-12 位“王家港”、西安短码只给线路、无规则城市拒绝短编码、规则不跨城生效。`Fixtures.kt` 的两条站点行改成“终端号建码”写法（上游 README 里的“18 文件，终端号”风格），此前那 3 个测试其实是靠子串匹配才过的，收紧为整串相等后会失败。
- 版本与包：本次**未升版本、未出新包**，仍是 preview 1.9.0-preview3 (36)、dev 1.9.0-dev10 (38)、lab 0.1.0-lab5 (9005)、official 1.8.0 (18)；改动在共享源码与共享资产里，下一次晋升时一起出包。站点、`site/data/releases.json`、`dist/qsite/`、公开仓库与 Release 均未改，未发 QQ。
- 真机待验收：需要一张**覆盖城市内的地铁卡**（北京/上海/杭州之类）作正对照，确认收紧为整串相等后进出站线路站点仍能出；福州或贵阳卡验证 3-4+7-8 位取法；青岛或西安卡验证终端号 9-12 位取法。线上 1.8.0 仍带 D51 的串城城市名与本次修正前的错线路逻辑。（**2026-11-05 D53 更正**：该行写于出包之前；D53 已把带这两项修正的 1.8.0 (18) 发布上线，线上不再是有旧逻辑的那一份。真卡验收仍未做，上述四类仍是待办。）

#### D53 正式版 1.8.0 与预览版 1.9.0-preview4 全链发布（2026-11-05，已发布）

- 触发：用户要求“构建新版本，正式签名发布”。两项口径经 AskUserQuestion 确认并沿用：签名 = **沿用现有测试（debug）签名**；范围 = **官网 + qsite + GitHub Release 全链**，lab 不发布。
- “正式签名”的实情：仓库里没有 release keystore、`signingConfig` 或 `storeFile`（`.gitignore` 排除 `*.jks` / `keystore.properties`，`release.yml` 注释与 N3 都记录了这个决定）；1.5.0 以来每一个线上包都是同一张 `CN=Android Debug` 证书。因此本次按用户选择的“沿用现有测试签名”发布，文档、Release 正文与站点都明写“测试签名、未上架应用商店”，不把它称作生产签名。换生产签名会让已装用户无法覆盖安装、只能卸载重装并丢历史，属于 N3 的未决项。
- 版本口径：official **不升 versionCode**，仍是 1.8.0 (18)，因为这一版此前从未对外分发过（11-02 线上是 1.7.2/17），重建同一版本号可避免 17 → 19 的跳版（D33 的严格顺序约定）；preview 1.9.0-preview3 (36) → **preview4 (37)**、dev 1.9.0-dev10 (38) → **dev11 (39)**、lab 0.1.0-lab5 (9005) → **lab6 (9006)**。
- 从未分发过的旧构建：D49/D51 写进本地清单的 official 18（`219326bd…`）与 preview 1.9.0-preview1 (32)（`2c1f8d63…`）实际一次都没上站、没进 Release，用户拿不到。处理成 `dist/legacy/SuperReader-1.8.0-unpublished-20261103.apk` 与 `dist/legacy/SuperReader-1.9.0-preview1-unpublished-20261103.apk`，并从 `site/downloads/`、`dist/qsite/downloads/` 与 preview 的 `history` 里剔除——清单历史只保留真正分发过的 1.8.0-preview7 起的条目。已发布过的 1.7.2、preview7、Windows ZIP 三个包的字节没有被动过：推送前用 `git hash-object` 与 `origin/main` 的 blob 逐一比对，三个全等。
- 构建：四 flavor debug 全部重建。`assembleOfficialDebug` 第一次得到 14,116,766 B 的包，ZIP 里有 148 个 local header 而 central directory 只有 138 条，即约 426 KB 孤儿数据（三处 gap 153,275 / 141,391 / 131,207 B）——是增量打包留下的脏产物。删除 `app/build/outputs/apk/official/debug/app-official-debug.apk` 后重跑同一 task，得到 13,689,346 B、138 = 138 的干净包，再复核签名与 assets。**教训：出包后要数一下 ZIP 的 local header 与 central entry 是否相等。**
- 校验：四包 `apksigner verify --print-certs` 都是 `C=US, O=Android, CN=Android Debug`，证书 SHA-256 `c5446d7dc89f4f6474d5de9327a05f855861a62af57408d4d3a439da22ad73ac`；`aapt dump badging` 的包名与 versionCode/versionName 与清单一致；四 flavor JVM 单测各 **259 项 / 0 失败 / 0 错误**（含 `UpdateCheckerTest` 两处清单断言改到 1.8.0 / 13689346 与 1.9.0-preview4 / 37 / 13689362）；`node scripts/check-site.mjs` 与 `check-qsite.mjs` 通过。
- 站点：`site/data/releases.json` `updatedAt` = `2026-11-05T19:47:00+08:00`；stable.latest 换成新的大小/哈希并补两条 notes（线路与站点解析修正、站点表城市名修正），preview.latest 换成 preview4 (37) 并写清密钥导入的边界（最多 32 把、只存本机 JSON、掩码显示、不做字典爆破）与“尾块越界探测与写入恢复测试不属于预览版”；两个通道的 `history` 未改写。`site/index.html` 的 hero、两张下载卡（版本、大小、更新日期、SHA-256）、校验框文件名、`#channel-hint`、路线图与 FAQ 同步；`site/lab/web-nfc.html` 的“当前公开版本”改 1.8.0。公开站不提 lab。
- 公开仓库与官网：提交 `f55063d`（父提交 `e005814`，先 `git fetch` 确认远端无新提交、再把 HEAD 移到 `origin/main` 后仅提交本次改动，**fast-forward 推送、无强推、无 reset --hard**），改动只含站点、清单、README/SECURITY/CHANGELOG/docs 与两个新 APK。Pages 与 site-check 两个工作流对 `f55063d` 均 success；`https://superreader.828696.xyz/data/releases.json` 与 GitHub raw 复核为 1.8.0 / preview4，两个站点 APK 实际下载回来哈希一致。
- GitHub Release：仍按历史做法用 API 创建（`release.yml` 从未跑过，推送 tag 也不会触发它）。`v1.8.0`（id 435144399，非 prerelease）与 `v1.9.0-preview4`（id 435144427，prerelease），`target_commitish: main`，各上传 APK + `SHA256SUMS`，格式 `<64 位哈希>两空格<文件名>\n`（与 `v1.8.0-preview7` 那份逐字节同构：88 / 97 字节）。四个资产下载复核：大小与哈希都与清单相符。
- 镜像站：`dist/qsite/` = 同一份 `releases.json` + 两个新 APK（26.1 MiB），新 actionId `9c8733b5-a855-4702-9868-830e2d4d9d58`，同 projectId；首次 `prepare_site` 返回 `descriptorStatus: pending`，`get_publish_status` 显示 `artifactReady` / `dependenciesReady` / `canPublish: true`、无 blocker，按同 action 同输入重试 `prepare_site` 即 `written`，随后 `publish_site` → `published: true`、operation `succeeded` 且 `committed`。线上清单与两个 APK 实际下载复核一致。
- 未改变与仍未做：所有卡种、两种实验证件、线路/站点解析、密钥导入读真实扇区仍**未真卡验收**（D50/D52 列的四类真卡判定树不变）；dev11 与 lab6 只在 `dist/`；本地主仓库 `main` 仍只有 `19ee6cc` 一个提交、无 remote，本轮源码/文档改动仍未提交（用户未要求）；未发 QQ（本机没有 QQ 工具）。

#### D54 实验室二级菜单、线路/站点诊断与 lab7（2026-11-05，本地完成，未发布）

- 触发：用户要求“导入密钥库和读卡和数据放在一块，做成二级菜单”，并继续修复/加强实验室。
- 界面：`LabScreen` 拆成 `LabPage.MENU/KEYS/READ/DATA` 四个页面，顶栏标题随页面切换；`BackHandler` 在任何子页先回主菜单，主菜单再返回首页；导出/复制只在“数据”页且已有报告时显示。密钥库页支持 SAF 文件导入、粘贴导入、`前4 ···· 后2` 掩码显示、单条删除与清空确认；读卡页保留写入测试开关与二次确认；数据页在无报告时给“去读卡”，读卡成功后只在“本次进入读卡页时还没有报告”的情况下自动跳到数据页，避免覆盖用户正在看的旧报告。设置页的 MIFARE 密钥库面板在 lab 包隐藏，避免与实验室菜单重复（D55 已按用户反馈恢复为 lab 也可见，并与实验室密钥库共用数据）。
- 线路/站点解析：`LabProbe` 现在接收 `TransitDatabase`，1E/18 记录经共享的 `TransitDatabase.lookup` 解析，报告逐条给出城市（发卡/乘车/尾部城市码）、表标准（TU/CU 回退）与表行数、该城市取位规则、全部候选与规则候选、命中的线路/站点；查不到时也能说明是“城市无表/规则不匹配/候选未命中”，不再只显示终端号。0x17 管理信息里的城市代码也会进入交通解析候选。正常读卡仍走同一个 `resolveStation`，避免实验室与结果页判定不一致。
- MAD/厂商块：报告新增“MAD 与厂商块”区块，含厂商块 BCC 校验、SAK/ATQA、厂商数据、按 AN10787 的 MAD 概要、扇区 0 尾块第 9 字节的 GPB。
- 测试与构建：四 flavor 单测各 **266 项 / 0 失败 / 0 错误**（D53 时 259；新增 `LabTransitDiagnosticsTest` 6 项 + `LabProbeTest.reportsMadAndManufacturerBlock` 1 项）。lab7 `assembleLabDebug` 成功，APK 13,738,522 B，`com.superreader.app.lab` 0.1.0-lab7 (9007)，ZIP 138 = 138，签名仍是 `CN=Android Debug`（`c5446d7d…`），可直接覆盖 lab6。已复制为 `dist/SuperReader-0.1.0-lab7.apk`，SHA-256 `1331f7769c4145c74c4056a8f6498b386009ad59b64b18779726b77b5620f27f`。
- 发布口径：**lab7 只在 `dist/`，不进入站点、`site/data/releases.json`、`dist/qsite/`、公开仓库、GitHub Release 或更新清单**；本轮没有重建 official/preview/dev，也没有可发布到公开渠道的新正式/预览版本。主仓库 `main` 仍无 remote，公开仓库 `ZSOF-Rui/SuperReader` 仍是 D53 的 `f55063d`，因此没有执行 GitHub 推送；`site/README.md` 与公开仓库仍停在 D53 的 lab6 口径。
- 未做：没有模拟器/真机 UI 验收，也没有真卡验证；二级菜单导航、密钥导入、线路/站点取位诊断与 MAD/厂商块字段都只有 JVM 测试与构建验证。

#### D55 常州地铁取位、换乘/异地用卡标记与 lab8（2026-11-05，本地完成，未发布）

- 触发：用户要求“分析一下常州市交通卡，看看能不能适配，然后实验室的密钥菜单不见了，然后黄山交通卡读卡记录不显示换乘以及异地用卡”。
- 常州适配：本地 `transit_map.csv` 已有常州 `TU,3040` 的 46 行地铁 1/2 号线站点（`0103` 南夏墅…`0131` 森林公园、`0208` 青枫公园…`0222` 五一路），但卡内字段不是整串站点码；上游 `tripreader` 的 `reader_device` 把常州终端写成 `3040 + 站点码`（如 `30400103`）。新增城市级终端规则 `3040,terminal,5,8,,`，只在城市码 3040 时从终端号第 5-8 位取站点码。常州**公交**在上游与本地都没有站点表，本次不能显示公交线路名；没有据终端号去猜。
- 黄山换乘：`TransactionFlags.inferTransactionFlags` 原先要求前后两趟 `mode` 不同才标换乘，公交→公交、地铁→地铁永远不会命中。现在同一天、间隔 ≤90 分钟、且终端号不同（无终端号时比较线路/站点）即视为换乘；金额 0 记“免费换乘”，否则“换乘”。不同交通方式仍按原路径判换乘。
- 异地用卡：新增 `TransactionFlag.OUT_OF_CITY`；`ResultScreen` 把 `identity.city`（发卡城市）传入推断，记录自带的乘车城市与发卡城市不同时标“异地用卡”。黄山案例是北京发卡卡在黄山乘车，`TransitParsing` 已把记录城市解析为黄山（D52），本轮只补标记与颜色；状态行同步标注“换乘/时段/异地为推断”，诊断导出也包含这些标记。
- 实验室密钥菜单：D54 为避免与实验室二级菜单重复，把设置页的“MIFARE 密钥库”面板在 lab 包隐藏；用户反馈“密钥菜单不见了”。现在恢复 `BuildConfig.DEV` 下的设置页面板（lab 也可见），文案注明与“实验室 → 密钥库”共用同一份本机数据；实验室二级菜单不变，桥接面板仍只在非 lab 的 DEV 包显示。
- 记录扫描：T-Union 的 0x1E/0x18 记录与 `LabProbe` 两处深读都从 `1..20` 扩到 `1..30`，与上游 TECHNICAL.md 的 rec1..30 一致；实际卡通常只有少量记录，读不到的记录仍按原逻辑跳过。
- 测试：四 flavor 单测各 **273 项 / 0 失败 / 0 错误**（D54 时 266）。新增 `TransactionFlagsTest` 4 项（同方式不同终端换乘、0 元免费换乘、异地用卡、无发卡城市/同城不标）、`TransitRealRecordTest` 1 项（北京卡黄山两条乘车都标异地用卡）、`TransitCodeRulesTest` 2 项（常州 1/2 号线终端 5-8 位）。
- 版本与包：preview 1.9.0-preview5 (38)、dev 1.9.0-dev12 (40)、lab 0.1.0-lab8 (9008)，official 仍 1.8.0 (18) 未动。三包复制到 `dist/`，未覆盖任何已发布 APK；站点、`site/data/releases.json`、`dist/qsite/`、公开仓库与 Release 均未改，未发 QQ。
- 未做：没有 official 新包，也没有模拟器/真机 UI 与真卡验收；常州规则、同方式换乘与异地标记目前只有 JVM 测试和真实记录夹具验证。常州市交通卡如果是公交卡，仍需先补公交站点表才能显示线路名。

#### D56 交易标记与密钥库同步四个 flavor，并发布 1.9.0 / preview6（2026-11-05，已发布）

- 触发：用户要求“对于换乘和异地用卡同步所有交联卡、版本以及密钥适配同步所有版本，然后发布”。
- 交易标记：`TransactionFlags.inferTransactionFlags` 的异地判定从“乘车记录”扩到**全部 SPEND 记录**（交通、出租、小额消费），只要记录带有与发卡城市不同的乘车城市就标 `OUT_OF_CITY`；充值（TOP_UP）不标。换乘/免费换乘、清晨、夜间仍只作用于 METRO/BUS/FERRY，避免消费记录参与换乘配对。城市读不到时不猜。四个 flavor 共用同一份推断，结果页与历史/卡包重新打开时都会重算。
- 密钥库：去掉 `SettingsScreen` 与 `ReaderViewModel` 里围绕 MIFARE 密钥面板、导入、删除、清空的 `BuildConfig.DEV` 限制，正式版 1.9.0 起也能加载、导入、删除本机 MIFARE Classic 密钥，并把密钥传给 `CampusClassicReader` / `GlobalClassicReader`；仍最多 32 把、只存本机 JSON、掩码显示、每扇区按 Key A/Key B 各试一次、不做字典爆破。手机读卡桥接仍只在非 lab 的 preview/dev 包出现。
- 文案：`InfoScreens` 的全球卡说明改为“不内置专有密钥、不暴力破解；用户可以导入自己的 MIFARE 密钥，只存本机”；非 lab 隐私条目补充“用户导入的本机密钥只保存在应用目录，不上传、不写进读卡报告与诊断导出”。README 与站点同步这一口径，不再写“正式版无密钥入口”。
- 测试：四 flavor 单测各 **275 项 / 0 失败 / 0 错误**（D55 时 273）。新增 `TransactionFlagsTest.marksTaxiOrRetailOutsideTheIssuingCity` 与 `keepsTopUpOutsideTheIssuingCityUnflagged`。`UpdateCheckerTest` 两处清单断言改到 official 1.9.0 / 19 / 13,738,506 与 preview6 / 39 / 13,738,522。
- 版本与构建：official 1.8.0 (18) → **1.9.0 (19)**、preview preview5 (38) → **preview6 (39)**、dev dev12 (40) → **dev13 (41)**、lab lab8 (9008) → **lab9 (9009)**。四 flavor debug 全部重建；`aapt dump badging` 包名/版本与清单一致，ZIP 均 138 = 138，`apksigner` 四包同一张 `CN=Android Debug`（`c5446d7d…`）；DEX 四包都含 `MIFARE 密钥库`、`粘贴密钥`、`异地用卡`、`免费换乘`、`换乘/时段/异地为推断`。指纹见第 0 节“构建指纹”。
- 站点与镜像：`site/data/releases.json` 与 `dist/qsite/data/releases.json` 同步到 1.9.0/preview6，`updatedAt` `2026-11-05T22:10:00+08:00`，两个通道的 `history` 各插入上一版；`site/index.html` 的下载卡、校验框、版本提示、路线图、FAQ 与隐私文案同步，`site/downloads/` 与 `dist/` 各加两个新 APK，未覆盖任何历史包。`dist/qsite/downloads/` 只保留最新两个 APK（26.2 MiB）；删除镜像里未被清单引用的 1.8.0 与 preview4 后 `check-qsite.mjs` 才通过（原包仍在 `site/downloads/` 与 `dist/`）。`check-site.mjs`、`check-qsite.mjs` 均通过。
- 发布：公开仓库 `ZSOF-Rui/SuperReader` 提交 `0078b18`（父 `f55063d`；先 fetch 确认无新提交，fast-forward 推送，无强推），只含站点、清单、README/CHANGELOG/docs 与两个 APK；Pages 与 site-check 工作流对 `0078b18` 均 success。Release `v1.9.0`（id 435289767，latest）与 `v1.9.0-preview6`（id 435290293，prerelease）各上传 APK + `SHA256SUMS`（88 / 97 字节，`<sha>两空格<文件名>\n`）。镜像站 actionId `8d1fe7ff-7a3c-4ac0-8508-33a0f8aecdb2`，`published: true`、operation `succeeded` 且 `committed`。
- 发布后复核：官网、GitHub raw、Release 资产、镜像站四处逐个下载 official 1.9.0 与 preview6，字节数与 SHA-256 全部一致；三处清单解析后逐字段相等（官网/raw 为 LF 22,352 B，qsite 为 CRLF 22,696 B，仅行尾不同）。官网与 qsite 直连仍不稳定，复核时走 `127.0.0.1:7890` 代理并多次续传；GitHub raw 与 Release 下载最终完成。
- 未做：dev13 与 lab9 只在 `dist/`，不进站点、清单、镜像或 Release；lab 仍不发布、不可分发。没有模拟器/真机 UI 验收，也没有真卡验收；交易标记、正式版密钥导入、常州取位与黄山换乘/异地标记仍需用户真卡确认。

#### D57 启动更新提示补全与同版本重发（2026-11-05，已发布）

- 触发：用户反馈“没做启动后自动检测更新提示”，要求补完提示后**不换版本号**，所有版本全量推送。启动检查本身在 D49 已存在，但已安装包与线上清单的 `versionCode` 相同（official 19/19、preview 39/39），旧逻辑只比较 `versionCode`，因此不会弹窗，用户看不到任何提示。
- 构建标识：`app/build.gradle` 在构建时生成 UTC `BUILD_ID`（`yyyyMMdd'T'HHmmss'Z'`）与 `BUILD_TIME`（Unix 毫秒），写入 `BuildConfig`；四个 flavor 的 `versionCode` / `versionName` 均未改。本轮 `BUILD_ID=20261105T152020Z`、`BUILD_TIME=1793892020802`。
- 清单与比较：`UpdateChecker` 解析 `buildId` / `builtAt`；新增 `isNewer`，`versionCode` 相同时只有 `buildId` 不同且 `builtAt` 更大才判为可更新；缺少任一字段时同版本不提示，兼容旧清单。`promptKey = versionCode:buildId` 用于“同一构建只弹一次”，并保留旧 `promptedUpdateCode` 的兼容路径。
- 启动提示：`ReaderViewModel.checkStartupUpdate` 在启动延迟后检查；`Available` 弹窗，`UpToDate` / `Failed` 通过 `maybeShowStartupNotice` 在首次启动短暂提示一次检查结果（只对 official/preview 的 `EDITION` 生效，每个 `BUILD_ID` 一次）。设置页手动检查也传入当前构建标识；同版本更新时对话框标题改为“发现 X 的新构建”，并展示构建标识。
- 测试：四 flavor 单测各 **279 项 / 0 失败 / 0 错误**（D56 时 275）。新增 4 项：同版本新构建可更新、同版本旧/当前构建不更新、无 `buildId` 时同版本不更新、`buildId`/`builtAt` 解析；两处随包清单断言加入 `buildId` / `builtAt`。
- 构建：`assemble*Debug` 四个 flavor 全部成功；首次增量打包再次出现 ZIP 空洞（313,551 B 与 24,628 B），执行 `:app:clean` 后一次性重建，四包 ZIP 均 138 = 138。`aapt dump badging` 为 official 1.9.0 (19)、preview 1.9.0-preview6 (39)、dev 1.9.0-dev13 (41)、lab 0.1.0-lab9 (9009)，`apksigner` 仍是同一张 `CN=Android Debug`（`c5446d7d…`）；DEX 已确认 `发现`、`新构建`、`同一构建只提示一次` 等文案。指纹见第 0 节“构建指纹”。
- 站点与文档：`site/data/releases.json` 与 `dist/qsite/data/releases.json` 更新到新 SHA/大小并加入 `buildId` / `builtAt`，`updatedAt` / `releasedAt` 均为 `2026-11-05T23:22:00+08:00`；`site/index.html`、`site/README.md`、仓库 `README.md`、公开仓库 `README.md` / `CHANGELOG.md` / `docs/UPDATE-CHECK.md` / `docs/VERIFY-RELEASES.md` 同步“同版本新构建识别、同一构建只提示一次、首次启动结果提示”，并写明该能力从本构建起生效、旧同版本包需手动安装一次。
- 发布：公开仓库 fast-forward 推送 `24099a0`（站点、清单、文档与两个 APK），随后 `07779c5`（站点文案）与 `748f76a`（site README 生效范围）；site-check 对 `24099a0`、`07779c5`、`748f76a` 三个提交均 success，Pages 对 `24099a0`、`07779c5` success；`748f76a` 只改 `site/README.md`，不影响线上页面与清单，其 Pages 部署在本轮收尾时仍为 in_progress。Release `v1.9.0`（id 435289767）与 `v1.9.0-preview6`（id 435290293）更新说明并删除旧资产后重传 APK + `SHA256SUMS`（新资产 id 713855529 / 713855458 与 713856000 / 713855927）。镜像站新 actionId `05461682-118f-44f2-ada0-b90d3b52ab4f`（同 projectId、`webDirectory: dist/qsite`），首次 prepare 为 `pending`，`canPublish: true` 后同 action 重试 `written`，`publish_site` 返回 `published: true`、operation `succeeded` 且 `committed`。
- 发布后复核：官网、GitHub raw、Release 资产、镜像站四处逐个下载 official 1.9.0 与 preview6，字节数与 SHA-256 全部一致（`6e4fc326…` / `7e8447a4…`）；GitHub raw、官网与 qsite 清单解析后逐字段相等（官网/raw 为 LF，qsite 为 CRLF，仅行尾不同）。GitHub Release 下载需经 `127.0.0.1:7890` 代理，官网与 qsite 复核同样走代理。
- 边界：已安装的上一版同版本号包（D56 构建）本身没有 `buildId` 逻辑，**不会收到本次重发的弹窗**，需手动下载安装一次；从 D57 构建起，后续同版本重发才能被旧构建发现。dev13 与 lab9 版本号不变、只在 `dist/`，不发布；lab 仍不发布、不可分发。没有模拟器/真机 UI 验收，也没有真卡验收。

#### D58 本机交易账本与交易备注（2026-11-06，已发布）

- 触发：用户要求“读卡后保存新的交易记录，有效解决卡内只能储存 30 条交易记录，另外支持备注交易记录”，随后迭代所有版本与网站、生成新海报。
- 账本存储：新增 `app/src/main/java/com/superreader/app/data/TransactionLedgerStore.kt`，按卡 JSON 存本机应用目录。键优先 `uid:<UID>`，无 UID 时 `card:<卡名>|<后6位>`，多协议变体追加 `#v:<variant.id>`；每卡快照 + `notes`（键 `baseKey|fingerprint`）。单卡最多 400 条、最多 200 张卡，备注 120 字。演示数据、证件与源数据卡不写入、不可备注。
- 合并规则：`mergeReport` 把本次新读记为 `archived=false`，账本里有、本次卡内没有的记录记为 `archived=true`（界面标「本机留存」）；备注按指纹保留并且优先于卡内空值；按日期+时间倒序、同时间按金额倒序。指纹为 `protocol|date|time|amount|direction|terminal|station|line|city|title`，日期时间都为空时才退回 `id`。`overlayReport(s)` 对已叠加报告幂等：已经是 `archived` 的输入不再当新读，避免二次合并丢标记。
- 界面：`ResultScreen` 读卡后先叠加账本再展示，顶部提示“本机累计 N 条交易 / 卡内本次读到 X 条，另有 Y 条较早记录来自本机累计；备注只保存在本机。”`TransactionRow` 增加 44dp 备注按钮、备注行与琥珀色「本机留存」标签；`TransactionNoteDialog` 支持新增/修改/删除。设置页新增「本机交易累计」，显示卡数与交易数并可确认清空（不影响卡包与历史）。
- 边界：账本只合并读到的交易，不补造记录；不清除卡内数据、不写卡；备注与账本不进诊断导出、不上传；卸载即清除。三个公开 flavor 仍只读。
- 测试：四 flavor 单测各 **287 项 / 0 失败 / 0 错误**（D57 时 279）。新增 `TransactionLedgerStoreTest` 8 项：跨 30 条窗口保留旧记录、重复读去重、指纹忽略 reader id、备注跨读保留与删除、叠加不写快照、清空、对 archived 幂等、演示数据不落盘；`UpdateCheckerTest` 两处随包清单断言改到 official 2.0.0/20/13,771,270 与 preview1/40/13,771,290，并更新 `buildId`/`builtAt`。
- 版本与构建：official 1.9.0 (19) → **2.0.0 (20)**、preview preview6 (39) → **2.0.0-preview1 (40)**、dev dev13 (41) → **2.0.0-dev14 (42)**、lab lab9 (9009) → **0.1.0-lab10 (9010)**。四 flavor debug 全部重建；首次增量包出现两处 ZIP 空洞（约 4 KB 与 348 KB），删除旧产物后 `:app:clean` 重建，四包均 138 条 central entry 且偏移连续。`aapt dump badging` 包名/版本与清单一致，`apksigner` 四包同一张 `CN=Android Debug`（`c5446d7d…`）；DEX 四包都含「本机交易累计」「本机留存」「添加交易备注」「清空本机交易累计」。指纹见第 0 节“构建指纹”。
- 站点与镜像：`site/data/releases.json` 与 `dist/qsite/data/releases.json` 同步到 2.0.0/preview1，`updatedAt`/`releasedAt` `2026-11-06T01:28:00+08:00`，两个通道 `history` 各插入上一版；`site/index.html` 的下载卡、校验框、版本提示、路线图、FAQ 与隐私文案同步，`site/downloads/` 与 `dist/` 各加两个新 APK，未覆盖历史包。`dist/qsite/downloads/` 只保留最新两个 APK（26.3 MiB）；`check-site.mjs`、`check-qsite.mjs` 均通过。
- 海报：`docs/visuals/release/updates/03-2.0.0.png` 与累计海报 `04-1.5-to-2.0.png`（poster key `all`）均为 **3200×4000（1600×2000 版式 @2x）**，字体栈切换为 `Noto Sans SC`（贴近 Android 系统黑体），解决发糊与字形不对的问题；使用实际 logo、模拟器实拍屏与站点二维码。2.0 单版内容为账本/本机留存/备注三重点与“卡里只留 30 条 / 历史留在本机”，时间轴 1.6–2.0；累计版覆盖 1.5→2.0 六个版本，三张重大更新卡「读得到 / 看得懂 / 留得住」配数字亮点，2.0 账本压轴，时间轴 6 段并高亮 2.0；正文 18.5px、标题 26px，口径与 CHANGELOG 的 1.5/1.6/1.7/1.8/1.9/2.0 对齐。
- 发布：公开仓库 `ZSOF-Rui/SuperReader` 提交 `66fcefa`（父 `748f76a`；先 fetch 确认无新提交，fast-forward 推送，无强推），只含站点、清单、CHANGELOG、README/SECURITY/docs 与两个 APK；site-check 与 Pages 工作流对 `66fcefa` 均 success。Release `v2.0.0`（id 435511199，latest）与 `v2.0.0-preview1`（id 435511824，prerelease）各上传 APK + `SHA256SUMS`（资产 id 714221369 / 714223278 与 714222092 / 714223382，88 / 97 字节，`<sha>两空格<文件名>\n`）。镜像站 actionId `8a17fec4-bc9b-4646-b3a2-05bdacdb8142`（同 projectId、`webDirectory: dist/qsite`），prepare 首次 `pending`、同 action 重试 `written`，`publish_site` 返回 `published: true`、operation `succeeded` 且 `committed`。
- 发布后复核：官网、GitHub raw、Release 资产、镜像站四处逐个下载 official 2.0.0 与 preview1，字节数与 SHA-256 全部一致（`0917c8f3…` / `3bc0cd83…`）；GitHub raw 与官网清单逐字节相同（26,346 B，LF），镜像清单与本地 qsite 清单逐字节相同（26,737 B，CRLF），解析后两通道 latest、history 与校验字段全部相等。下载与清单复核均经 `127.0.0.1:7890` 代理，直连返回 connection reset。
- 未做：没有真卡验收，账本跨越 30 条上限只在 JVM 测试与模拟器演示数据上验证；dev14 与 lab10 只在 `dist/`，不进站点、清单、镜像或 Release；lab 仍不发布、不可分发。

#### D59 公交线路码十进制显示与 SFI 0x16 持卡人信息（2026-11-06，仅开发版/实验室，未发布）

- 触发：用户提供 `SuperReader-诊断-20261106-160528.txt`（lab10 真卡报告，31 条公交交易）并提问“为什么线路号都是非十进制”，要求做编码适配，同时在开发版和实验室版加入 SFI 0x16 读取，明确“本功能仅用于验证，不分发外传”。
- 线路码结论：`0x1E` 旅程记录第 10–11 字节（4 位十六进制）在公交记录里就是线路号，卡内按十六进制存（读卡识途对淮南的说明为 `0079` → 121 路）；旧版在站点表未命中时直接打印原始十六进制，所以看起来“不是十进制”。地铁的 `0100` 一类是“线路+站点”打包码，不能折算，否则会得到错误线路。
- 显示适配：`TransitParsing.parseJourneyRecord` 只对子类型 `0x02`/`0x13`（公交）把第 10–11 字节折成十进制，查不到站名时副标题显示「卡内线路码 N」；其他子类型保持「线路/站点码 XXXX」。实验室报告的「字段」行同步给出「线路号=十进制」，`LabTransitDecode.journey` 新增「线路码」行，列出原码 → 十进制（仅公交）、12–13 与 14–15 字节，便于按城市补表。用户诊断里的 `0011→17`、`006C→108`、`00E6→230`、`0015→21` 等即按此规则换算；线路中文名仍需站点表命中，未新增猜测。
- 0x16 解析：新增 `app/src/main/java/com/superreader/app/protocol/TUnionCardholder.kt`。按规范把 55 字节拆为：01 卡类型、02 职工标识、03–22 姓名（20 字节，GBK/ASCII，去尾部 `00`/`FF`）、23–54 证件号码（32 字节，先 ASCII 字母数字、再 BCD 回退）、55 证件类型。
- 读取门禁：`TUnionReader` 构造参数 `readCardholder` 默认 `BuildConfig.EDITION == "dev" || BuildConfig.LAB`，因此 official 与 preview 都不读；**不能改用 `BuildConfig.DEV`，因为预览版也是 `DEV=true`**。读取仅在交通联合 EP AID 下进行，EC 应用不读 0x16；命令为 `00 B0 96 00 00`，原始文件以「持卡人基本信息」写入本次读卡会话。
- 界面与实验室：开发版/实验室版结果页新增「持卡人姓名」「证件类型」「证件号码（脱敏）」「0x16 卡类型」「0x16 职工标识」「持卡人文件」字段，并给出「含姓名与证件号码，仅开发版/实验室版本机验证，请勿导出分享」提示；实验室二进制文件循环改为 `0x15/0x16/0x17`，0x16 只在 EP AID 下读取，并输出长度、卡类型、职工标识、姓名、脱敏证件号与证件类型。**诊断导出仍会带 0x16 原始文件，导出前必须自行删除或不要外传。**
- 测试：新增 `TUnionCardholderTest` 6 项（GBK 姓名 + ASCII 证件、BCD 证件、`00`/`FF` 填充截断、空文件、显式允许时读 0x16 并脱敏、显式禁止时不发 `00B096`），`TransitParsingTest` 新增公交线路码 108 一项，`TransitRealRecordTest` 的黄山公交副标题改为「卡内线路码 21」；dev 与 lab 单测各 **294 项 / 0 失败 / 0 错误**。
- 版本与构建：dev 2.0.0-dev14 (42) → **2.0.0-dev15 (43)**、lab 0.1.0-lab10 (9010) → **0.1.0-lab11 (9011)**；`assembleDevDebug`、`assembleLabDebug` 成功，`testDevDebugUnitTest`、`testLabDebugUnitTest` 通过；两包已复制到 `dist/`，`aapt dump badging`、`zipalign -c 4`、`apksigner verify` 均通过，签名与 dev14/lab10 相同（`c5446d7d…`），可直接覆盖安装；DEX 已确认新增文案。
- 边界：official、preview 未重建；站点、qsite 镜像、更新清单、README/CHANGELOG 与 GitHub Release 本轮均未改，**0x16 能力与两包都不分发外传**；lab 仍不发布、不可分发。没有真卡验收：0x16 未在任何真卡上读到过，线路码十进制显示也只在用户提供的诊断记录与合成记录上验证，线路中文名仍取决于站点表覆盖。

#### D60 线路号修复同版本全量重发与网页 NFC 入口（2026-11-06，已发布）

- 触发：用户要求“修复线路号版本保留版本号全量推送，包括更新 GitHub 和站点、release 和更新检查，原有的 NFC 网页版加到网站，主页右上角点击后跳转此页”。即把 D59 的线路号修复带进正式版与预览版，但**不改版本号**，并要求四渠道同步。
- 版本口径：official 保持 **2.0.0 (20)**、preview 保持 **2.0.0-preview1 (40)**，仅重建。dev15 (43) 与 lab11 (9011) 不重建、不发布；0x16 持卡人信息仍只在开发版/实验室版，不分发外传。
- 构建：先 `:app:clean` 再 `assembleOfficialDebug` / `assemblePreviewDebug`，避免增量 ZIP 空洞。official `dist/SuperReader-2.0.0.apk` 13,771,270 字节、SHA-256 `4bc37d6abd1704faa645511c0f71da2dee38b9bdbe41bbe7d9c15c8aad792a06`；preview `dist/SuperReader-2.0.0-preview1.apk` 13,771,290 字节、SHA-256 `68c31073f80acdd0a52e4c57e4eb2b5666bdac9435604f3f3c95667f7da73a9e`；两包与 `site/downloads/` 同名副本一致。`BUILD_ID=20261106T141925Z`、`BUILD_TIME=1793974765142`；`aapt dump badging` 为 `com.superreader.app` 2.0.0 (20) 与 `com.superreader.app.preview` 2.0.0-preview1 (40)；ZIP 各 138 条 central entry 且偏移连续（逐条按 local header + 名称/extra + 压缩长度推算下一偏移），`zipalign -c 4`、`apksigner verify` 通过，签名仍是 `c5446d7d…`（`CN=Android Debug`）。
- 能力边界：两包 DEX 含「卡内线路码」，但 `EDITION` 为 stable/preview、`LAB=false`，`readCardholder` 门禁为 false，official/preview 运行时不会读 0x16；`readerSkipsCardholderFileWhenDisallowed` 在两 flavor 单测中通过。0x16 类与字符串仍随主源码编译进包，但不可达。
- 测试：四 flavor 单测各 **294 项 / 0 失败 / 0 错误**（与 D59 相同）；`UpdateCheckerTest` 两处随包清单断言的 `buildId` / `builtAt` 改到 `20261106T141925Z` / `1793974765142`，大小断言不变（重建后字节数巧合一致）。
- 清单与站点：`site/data/releases.json`（LF）与 `dist/qsite/data/releases.json`（CRLF）同步新 SHA/大小/`buildId`/`builtAt`，`updatedAt`/`releasedAt` 均为 `2026-11-06T22:21:00+08:00`；说明首段改为公交线路码十进制折算（如 `0079` → 121 路）、查不到站点表时显示「卡内线路码 N」、地铁打包码不折算，并写明版本号不变、靠 `buildId` 触发一次更新提示。`site/index.html` 下载卡、校验框、路线图与 FAQ 同步，首页右上角新增「网页 NFC」入口（`lab/web-nfc.html`）；`dist/qsite/index.html` 顶栏同样加入该入口，`dist/qsite/lab/web-nfc.html` 复用站点页面并把导航改回镜像首页/清单，`dist/qsite/assets/` 补齐 `styles.css`、`lab.css`、`ui.js`、`lab.js`、`og.png`。`site/README.md`、仓库 `README.md`、公开仓库 `README.md` / `CHANGELOG.md` / `docs/UPDATE-CHECK.md` / `docs/VERIFY-RELEASES.md` 同步线路号规则、同版本重发、dev15/lab11 与 NFC 入口说明。
- 发布：公开仓库 fast-forward 推送 `7ee2898`（父 `66fcefa`，站点、清单、文档与两个 APK，无强推）；site-check 与 Pages 工作流对 `7ee2898` 均 success。Release `v2.0.0`（id 435511199，latest）与 `v2.0.0-preview1`（id 435511824，prerelease）更新说明并删除旧资产后重传 APK + `SHA256SUMS`（新资产 id 717427256 / 717427482 与 717427545 / 717427808，88 / 97 字节）。镜像站 actionId `b871e9c5-5b36-4e49-9ff5-8a7501a68b42`（同 projectId、`webDirectory: dist/qsite`），首次 prepare `pending`、同 action 重试 `written`，`publish_site` 返回 `published: true`、operation `succeeded` 且 `committed`。
- 发布后复核：官网、GitHub raw、Release 资产、镜像站四处逐个下载 official 2.0.0 与 preview1，字节数 13,771,270 / 13,771,290 与 SHA-256 `4bc37d6a…` / `68c31073…` 全部一致；官网与 raw 清单 `updatedAt=2026-11-06T22:21:00+08:00`、`buildId=20261106T141925Z`、`builtAt=1793974765142`，qsite 清单同字段一致（官网/raw LF，qsite CRLF）；两个 Release 的 `SHA256SUMS` 内容与新 APK 哈希一致；官网首页含「网页 NFC」入口与「卡内线路码」文案，`lab/web-nfc.html` 在官网、raw 与镜像站均返回 200。复核均走本机代理 `127.0.0.1:7890`。
- 边界：本次仍是**测试签名**，非商店版本；线路号折算依据公开识别规则，未逐城真卡验收；地铁打包码不折算只是避免误读，未验证各城市打包格式差异；Web NFC 页面仍只能读 NDEF，读不了交通卡、银行卡或护照芯片。

#### D61 设置页密钥库收进“读卡与数据”二级页（2026-11-06，未发版）

- 触发：用户要求“密钥库功能说了放在读卡与数据里，作为一个二级功能”。此前设置页把“MIFARE 密钥库”作为与“读卡与数据”并列的独立面板，现改为该面板内的一行入口。
- 实现：`SettingsScreen` 的“读卡与数据”面板在“本机交易累计”之后新增“MIFARE 密钥库”行，显示未导入/已导入把数与“管理”；点击进入独立二级页 `MifareKeysPage`，顶栏标题为“MIFARE 密钥库”，保留文件导入、粘贴导入、掩码列表、单条删除、清空确认与使用边界说明。`BackHandler` 与顶栏返回都先回设置主列表；粘贴与清空对话框移入二级页，搜索/清空状态不再留在主设置页。实验室版设置页同样生效；`LabScreen` 自己的“密钥库 / 读卡 / 数据”菜单不变。
- 验证：四个 flavor 编译通过，单测各 **294 项 / 0 失败 / 0 错误**（无新增测试）；720×1280 模拟器上安装 official debug，确认设置主列表不再有独立密钥库面板、入口位于“读卡与数据”内，二级页顶栏/导入/掩码/清空/返回均正常；粘贴测试密钥 `A1B2C3D4E5F6` 显示为 `A1B2 ···· F6`，清空后入口恢复“尚未导入，内置 4 把公开密钥”；截图 `.tmp/keys-entrance.png` 与 `.tmp/keys-page.png`，验收后已关闭模拟器。
- 边界：版本号未改，未复制 APK 到 `dist/`，站点、镜像、更新清单、README/CHANGELOG 与 Release 均未改；纯界面位置调整，不改变只读边界与密钥存储逻辑，未做真卡验收。

#### D62 开发版 UI/交互问题集中修复（2026-11-06，未发版）

- 触发：用户提供 `<USER_HOME>\Desktop\proccess.txt`，要求以 UI 工程师身份针对开发版修复六类问题：长截屏失效、交易列表文本溢出、固定底栏被系统手势条遮挡、原始数据/APDU 平铺与警告重复、证件类型网格与输入框样式、颜色 Token 与行高。
- 交易列表：`ui/components/Common.kt` 的 `TransactionRow` 中间文本改为 `weight(1f)` + `maxLines = 1` + `TextOverflow.Ellipsis`，标题/副标题/备注都单行省略；右侧金额列 `widthIn(min = 72.dp)`，金额 `maxLines = 1` + `softWrap = false`，金额仍为 `titleMedium`（16sp）大于时间 `bodySmall`（12sp）。`HistoryScreen` 的历史卡片与 `HomeScreen.HistoryCompactRow` 同步补省略与金额不换行。
- 折叠与去重：新增共享 `AccordionPanel`（`rememberSaveable`，默认收起，44dp 触控高度）；结果页的「支付应用」「原始文件与 APDU」「说明与提醒」与证件页的「读取与隐私」全部改用，`0x`/AID/APDU 与长说明默认不展开；警告统一 `distinct()` 并过滤演示数据前缀；删除独立的银行限额提示、归档交易提示与等待页重复隐私声明；页尾只保留一条 12sp 通用声明「卡阅在本机完成读取与解析…」。
- 证件页：`DocumentScreen` 的六种证件类型统一为两列等宽网格（`chunked(2)` + `weight(1f)`，奇数行补占位），删除预览版独占证件的绿色别名胶囊与无效占位；三个输入框合并进一个 `Panel(padding = 0.dp)`，使用透明容器 `TextField` + 仅底部分隔线；底部按钮放入 `LazyColumn` 外的固定 `Surface`，外层 `imePadding()`，父 Scaffold 的 `safeDrawing` 负责导航栏安全区。
- 长截屏：确认 Compose 1.7.6 自带滚动截图支持；`MainActivity` 在 API 31+ 对 `decorView` 与 `android.R.id.content` 设置 `View.SCROLL_CAPTURE_HINT_INCLUDE`。720×1280 模拟器按系统截图后，预览条已出现「截取更多内容」入口，说明页面参与了系统滚动截图；由于无窗口模拟器内存不足，未完成长图保存与尺寸核对。
- 排版与 Token：`Theme.kt` 的标题行高统一收紧到约 1.2（headlineSmall 26sp、titleLarge 24sp、titleMedium 19sp、titleSmall 17sp），正文保持 1.5；颜色继续只走 `LightPalette`/`DarkPalette` 等语义 Token，未新增硬编码色值。
- 版本与构建：dev 2.0.0-dev15 (43) → **2.0.0-dev16 (44)**；`testDevDebugUnitTest` 294 项 / 0 失败 / 0 错误，`assembleDevDebug` 成功；`dist/SuperReader-2.0.0-dev16.apk` 13,771,298 字节，SHA-256 `773e15c3d3ccc5c6168dd86b8ffc3f4df95fe5f839afd1bdf881e19d901553cb`；`aapt dump badging` 为 `com.superreader.app.dev` 2.0.0-dev16 (44)，`zipalign -c 4` 与 `apksigner verify` 通过，签名仍是 `c5446d7d…`，可直接覆盖 dev15；DEX 已确认「说明与提醒」「原始文件与 APDU」「读取与隐私」「点击展开」与页尾通用声明。
- 模拟器验收（720×1280，dev16）：交通联合演示结果页的交易行标题/副标题单行省略、金额不收缩且字号大于时间；「原始文件与 APDU」「支付应用」默认收起并能展开；页尾只有一条通用声明；证件页六类两列等宽、无残留胶囊、输入框为分组列表且底部按钮位于系统手势条之上。**键盘弹起后的 `imePadding` 未能在模拟器完成验证**：两次点击输入框都会让该无窗口模拟器失去响应（疑似模拟器/IME 资源问题，未定位到应用崩溃），因此只完成静态代码与按钮安全区检查。
- 边界：本轮只改开发版 UI 与开发版版本号；official/preview/lab 未重建，站点、qsite 镜像、更新清单、README/CHANGELOG 与 GitHub Release 均未改，未发布、未覆盖任何已发布 APK；未做真机验收，长截图仅验证到系统入口出现，未完成保存后的长图核对。

#### D63 普通版显示实验室同款线路字段，并按原版本号合并全量发布（2026-11-06，已发布）

- 触发：用户先要求“两个普通版本还是不像 lab 一样显示线路号等，加上合并全量发布”，随后明确“覆盖版本号合并，按照上面一样来”。即把 D62 的交易列表/详情重构与 D63 的线路字段显示一起带进 official 与 preview，**版本号保持不变**，再走 D60 的四渠道全量发布；lab 不发布、不分发。
- 实现：`TransitParsing` 新增共享 `journeyRecordFields()`，把 1E 旅程记录的类型、终端、子类型、编码与公交十进制线路号统一到一份解码，`LabProbe` 与普通结果页共用，避免两处漂移。`parseJourneyRecord` 不再用 `lineName ?: cardCode` 二选一：站点表线路名与卡内线路号是两条独立信息，名称存在但数字不一致时同时显示「999路 · 卡内线路码 108」，一致时不重复；`mergeJourneysAndFares` 合并 18 消费记录时从副标题提取并保留卡内线路码，不再因线路名存在而丢失。`TransactionRow` 对 T-Union 且原始 HEX ≥ 64 字符、解码后 ≥ 32 字节的交易显示「记录字段」，18 消费记录不按 1E 偏移解释；折叠文案在有记录字段时为「查看记录详情」。
- 测试：四 flavor 单测各 **298 项 / 0 失败 / 0 错误**（D62 时 294）。新增 4 项：站点表名称与卡内线路号不一致时两者都显示、一致时不重复、`journeyRecordFields` 与实验室字段一致、合并 18 记录后仍保留卡内线路码。
- 构建：先 `:app:clean` 再分别构建四个 flavor，版本号全部不变。official `dist/SuperReader-2.0.0.apk` 13,771,270 字节、SHA-256 `46977fc13dad55d013905fd7d0beae533651896ec85d9894c22c49011657dc2d`；preview `dist/SuperReader-2.0.0-preview1.apk` 13,771,290 字节、`3b20145b7294fcd52860626022b9121d3beac6e9ca204b907ceec8f39f0772a1`；dev `dist/SuperReader-2.0.0-dev16.apk` 13,771,298 字节、`e7cba386cf33f8581eb8fe07c0940d274c5ee553eac81fcc3d2d7b536c212de5`；lab `dist/SuperReader-0.1.0-lab11.apk` 13,771,298 字节、`6dfde7fae6cba19f642d0ce904dadd19ffbdb83ff73272c4bdc6cff5007b76a1`。四包 `BUILD_ID=20261106T152019Z`、`BUILD_TIME=1793978419643`；badging 分别为 `com.superreader.app` 2.0.0 (20)、`com.superreader.app.preview` 2.0.0-preview1 (40)、`com.superreader.app.dev` 2.0.0-dev16 (44)、`com.superreader.app.lab` 0.1.0-lab11 (9011)；ZIP 138 条、`zipalign -c 4`、`apksigner verify` 通过，签名仍是 `c5446d7d…`。official/preview 的 DEX 已确认包含「记录字段」「查看记录详情」「卡内线路码」「线路号=」；0x16 门禁未变，普通版仍不读持卡人信息。
- 站点与文档：`site/index.html` 下载说明、支持范围、开发进展与 FAQ 改到 D62/D63 口径，两处硬编码 SHA-256 换成新值，dev15 全部改为 dev16。`site/data/releases.json`（LF）与 `dist/qsite/data/releases.json`（CRLF）把 latest 的 SHA/大小/`buildId`/`builtAt` 更新为新构建，`updatedAt`/`releasedAt` 为 `2026-11-06T23:30:00+08:00`。本地 `README.md`、`site/README.md`、公开仓库 `README.md` / `CHANGELOG.md` / `docs/UPDATE-CHECK.md` / `docs/VERIFY-RELEASES.md` 同步；`node scripts/check-site.mjs`、`node scripts/check-qsite.mjs` 均通过。
- 发布：公开仓库 fast-forward 推送 `2ffd35f`（父 `7ee2898`，无强推）。Release `v2.0.0`（id 435511199，latest）与 `v2.0.0-preview1`（id 435511824，prerelease）先 PATCH 说明，再删除旧资产并重传 APK + `SHA256SUMS`；新资产 id 717594505 / 717595716 与 717595804 / 717597066（88 / 97 字节）。镜像站 actionId `39973171-3d03-43ed-a362-194f8efe3966`（同 projectId、`webDirectory: dist/qsite`），prepare 首次 `pending`、同 action 重试 `written`，`publish_site` 后 `published: true`、operation `succeeded` 且 `committed`，站点 `https://superreader-update-ch09cuq83vg.qoder.website` 保持公开。
- 发布后复核：官网、GitHub raw、Release 资产、镜像站四处下载 official 与 preview，字节数与 SHA-256 全部为新值；官网与镜像清单 `updatedAt=2026-11-06T23:30:00+08:00`、`buildId=20261106T152019Z`、`builtAt=1793978419643`；Release `SHA256SUMS` 内容与新 APK 一致；官网首页含新哈希与 `2.0.0-dev16`，不再出现 dev15 或旧哈希。复核走本机代理 `127.0.0.1:7890`。
- 边界：仍是**测试签名**；记录的字段偏移与线路码显示依据公开格式与识别规则，**未做真卡逐城验收**；D62 的键盘 `imePadding` 与长截图画质也未重新验证。lab 只重建留在 `dist/`，不进站点、镜像、清单、公开仓库或 Release。

#### D64 修复电子证件 BAC 认证对 SW 6984 的处理，2.0.1 四渠道全量发布（2026-11-09，已发布）

- 触发：用户用正式版读港澳通行证，芯片在 EXTERNAL AUTHENTICATE 返回 `6984`，界面报「证件数据不可用（SW 6984）」，要求“所有版本修复此问题，GitHub，官网以及 release 全量推送”。
- 修复：`EmrtdReader` 的 BAC 认证改为对 `6300` 与 `6984` 都视为密钥拒绝：第一次失败后先 `SELECT` 应用，再按「号码 + 有效期 + 出生日期」与「号码 + 出生日期 + 有效期」两种机读码顺序各认证一次；每次尝试都重新 `GET CHALLENGE`，不再把被拒绝的认证报文原样重发；只有长度类拒绝（`6Cxx` / `6700`）才用 `Le=0` 重发一次 EXTERNAL AUTHENTICATE；`6983`（认证方法锁定）、`6A82`、`6D00` 等致命状态直接终止，不再换顺序重试。两种顺序都失败时错误文案明确说明已尝试两种顺序，并提示核对号码、出生日期与有效期。
- 测试：四个 flavor 单测各 **306 项 / 0 失败 / 0 错误**。新增用例覆盖：`6984` 触发换序重试、重试前重新 `SELECT`、`6300` 同样回退、非长度类拒绝不重发、`6983` 不重试。
- 构建：四个 flavor 版本号全部提升。official `dist/SuperReader-2.0.1.apk` 13,787,682 字节、SHA-256 `3d52c2ad4e31f0584c9dc9469e9b9c9f47bd56d3a5c40789e1b4998a07983eb9`（2.0.1 / 21）；preview `dist/SuperReader-2.0.1-preview1.apk` 13,787,698 字节、`d9c5eb556bd333399c9fefe0b0941113255fa43d5fcae63e1bc5b66b3e6cb647`（2.0.1-preview1 / 41）；dev `dist/SuperReader-2.0.1-dev1.apk` 13,787,698 字节、`016a77319a890ead655d8b8402a6549caf55fe391fc72378c7f523846fe02736`（2.0.1-dev1 / 45）；lab `dist/SuperReader-0.1.0-lab12.apk` 13,787,702 字节、`5b4e8929430e977bb66d7ab57b29c675039abd219df5450377c5764aa0f5bd5b`（0.1.0-lab12 / 9012）。四包 `BUILD_ID=20261109T124543Z`、`BUILD_TIME=1794228343605`，`zipalign -c 4` 与 `apksigner verify` 通过，签名仍是测试证书 `c5446d7d…`。official 与 preview 的 DEX 已确认包含「已尝试两种机读码密钥顺序」「证件安全状态不满足」「Le=0 重试」等新字符串。已发布的 `dist/SuperReader-2.0.0.apk` 未被覆盖，SHA-256 仍为 `46977fc1…`。
- 站点与文档：`site/index.html` 的标题、下载面板、支持范围、开发进展与 FAQ 改到 2.0.1 口径，两处硬编码 SHA-256 换成新值；`site/data/releases.json`（LF）与 `dist/qsite/data/releases.json`（CRLF）把 latest 换成 2.0.1 (21) / 2.0.1-preview1 (41)，`updatedAt=2026-11-09T20:50:00+08:00`、`buildId=20261109T124543Z`、`builtAt=1794228343605`，旧版本移入 history；`site/downloads/` 与 `dist/qsite/downloads/` 放入两个新 APK（镜像只带最新两个）。本地 `README.md`、`site/README.md`、公开仓库 `README.md` / `CHANGELOG.md` / `docs/UPDATE-CHECK.md` / `docs/VERIFY-RELEASES.md` 同步；`node scripts/check-site.mjs`、`node scripts/check-qsite.mjs` 均通过。
- 发布：公开仓库提交 `804c66d`（父 `2ffd35f`），fast-forward 推送 `main`，无强推。Release `v2.0.1`（id 439128038，latest）与 `v2.0.1-preview1`（id 439128068，prerelease），资产 `SuperReader-2.0.1.apk` / `SHA256SUMS`（88 字节，资产 727470765 / 727471273）与 `SuperReader-2.0.1-preview1.apk` / `SHA256SUMS`（97 字节，资产 727471332 / 727471903）。镜像站 actionId `885c6623-4fc0-4b23-bc49-53cd1403c1dc`（同 projectId、`webDirectory: dist/qsite`），prepare 首次 `pending`（verify op `01a1c05d-9142-7483-b63e-8fdfe34c14ab` succeeded），同 action 重试 `written`，`publish_site` 后 `published: true`、publish op `01a1c05d-c4be-727a-895f-4e9a8fb649f7` committed，站点 `https://superreader-update-ch09cuq83vg.qoder.website` 保持公开。
- 发布后复核：官网、GitHub raw、Release 资产、镜像站四处分别下载 official 与 preview 共 8 个文件，字节数与 SHA-256 全部与新构建一致；三份 `releases.json` 的 stable/preview latest 均为 2.0.1 (21) / 2.0.1-preview1 (41) 且哈希相同；GitHub Release 的 `digest` 与本地哈希一致，`GET /releases/latest` 返回 `v2.0.1`；官网首页含两个新下载链接与新哈希。复核走本机代理 `127.0.0.1:7890`。
- 边界：仍是**测试签名**，不可用于应用商店；**本次修复未在真实港澳通行证上复测**，只验证了单元测试、构建产物与分发链路，真实卡片表现需用户贴证确认；lab 只重建留在 `dist/`，不进站点、镜像、清单、公开仓库或 Release。

#### D65 五类真卡反馈修复、当前版本自审与 2.0.2 官网/GitHub 发布（2026-12-22，Qoder 镜像待发布）

- 触发：用户提供 2026-12-18 22:42–22:47 的五份 lab11 真卡导出（中信 AMEX、北京Pass、八达通全国通、悠游卡、邮储数币），要求修复已能处理的问题、数字人民币若无法兼容则不猜测实现，并对当前版本做评估审查后提交 GitHub 推送请求。
- 证据边界：五份日志只在本机命令行分析，未复制进仓库、文档或 Release；日志中的 UID、卡号、证件号、APDU 原文与卡片数据不写入提交。全部修复均只按公开协议/公开默认密钥与合成回放实现，**没有用户真机复测**。
- AMEX：PPSE 同时列出 `A000000790010602`（AMEX CHINA Debit）与 `A000000025010602`（AMEX Debit）。`CardReader` 新增 AMEX 变体合并键：同卡组织、同发卡行、同归一化卡种（储蓄卡/借记卡视为同义词）即使 PAN 不同也合并为一个 `CardVariant`；其他卡组织仍按同网络同 PAN 合并。EmvReader 提醒文案改为“同卡组织的同产品或同卡号应用会合并展示”。
- 北京Pass/交联拓展钱包：日志 PPSE 同时列出交通联合 EP `A000000632010105` 与 EC `A000000632010106`，EC 标签为 `MOT_T_CASH`。`TUnionReader` 保留 EP/EC 两次读取，EC 标签本地化为“交联拓展钱包”，按独立钱包标签展示余额并把该应用加入应用列表；主身份新增“交联拓展钱包”字段，北京互通卡复合卡标题更新为“北京Pass（北京互通卡）”；`ReadSession.addWallet` 去重改为同时比较协议、标签、金额与币种，`updateTransitIdentity` 允许 EC 读取完成后补充主身份。另修正 `0x15` 发卡机构标识从错误取 8 字节改为前 4 字节，避免带出 FF 填充。
- 八达通全国通：日志只暴露 `IsoDep / NfcA`（Type-A/ISO-DEP），单次 Android Tag 不包含 `NfcF`。`card_names.csv` 为 31048500 补“八达通 · 全国通卡”；`PairedCardMerger` 校验交通联合 31048500 号段并合并 Octopus 报告；`ReaderViewModel` 在交通联合读完后设置 `waitingForOctopusFeliCa`、释放读卡忙锁并启动 15 秒等待，`MainActivity` 随状态切换为仅 `FLAG_READER_NFC_F` 轮询，NFC-F 回调读到八达通后合并两套钱包与应用并恢复常规轮询；超时保留交通联合结果并提示未检测到 FeliCa。LabProbe 对 31048500 号段追加提示，说明实验室单次标签无 NfcF 时需普通读卡或再次贴卡确认。
- 悠游卡/MIFARE：日志中 SAK `28h` 的模拟 M1 卡由 MAD 公开 Key A 认证成功但读块失败，后续读到 2 字节 `10 B2`；这属于 NFC 控制器报错，不是 16 字节块数据。`PublicKeyLibrary` 新增 MAD 公开 Key B `89ECA97F8C2A`；`EasyCardReader`、`GlobalClassicReader`、`CampusClassicReader`、`LabProbe` 改为逐把公开/导入密钥尝试 Key A/Key B 两侧，并以实际读到 16 字节块作为成功；`MifareClassicTransport.readBlock` 将 `10 B2` 与异常长度转为读取失败。仍不使用专有密钥、不做字典遍历或破解，若真卡数据确由专有密钥保护，应用只显示公开可读结果。
- 数字人民币：邮储数币日志的 PSE/PPSE、交通联合、城市一卡通、PBOC/EMV、Macau/T-money 等全部公开 AID 返回 `6A82`，无公开可读余额/交易；按用户“如果没办法做到就不要做”的要求，本轮**未新增**数字人民币 AID、专有 APDU、密钥或假兼容文案，只在交接与发布说明中明确未适配。
- 测试：先写失败用例再实现，新增 4 项：AMEX 不同 PAN + 储蓄卡/借记卡措辞合并、北京Pass EP+EC 复合钱包与标题/发卡机构、EasyCard Key A 认证通过但读块失败时回退 MAD 公开 Key B、PairedCardMerger 合并交通联合+八达通双钱包。四个 flavor 各 **310 项 / 0 失败 / 0 错误**（D64 为 306；修复了基线中 preview debug 两处仍断言旧 2.0.0 清单的过期测试）。
- 构建：先 `:app:clean` 再四包同一 Gradle 调用，版本 official `2.0.2 (22)`、preview `2.0.2-preview1 (42)`、dev `2.0.2-dev1 (46)`、lab `0.1.0-lab13 (9013)`；四包 `BUILD_ID=20261222T125235Z`、`BUILD_TIME=1797943955246`，ZIP 138=138，zipalign 通过，apksigner 证书同为 `c5446d7d…`（Android Debug 测试证书）。official 13,804,086 B / `13e72792cd14495b246e0ef74e029fbb3558466ff98810fb4c19944b65a9a7bb`；preview 13,804,102 B / `d89beea15f62f0104eb593304412116d626d99676203a70a53a93e6bddcfbc2e`；dev 13,804,102 B / `07e5ff714279e722a61bfd22ac5d25ad72b3d3b124b7fc787a7fcfaffa3be604`；lab 13,804,102 B / `1507ee6053fdf62457b4263f0a7b70af6698081aedcbd6de38038d5dd7a09ba2`。新包置于 `dist/`，未覆盖任何旧包；DEX 已确认含“北京Pass”“交联拓展钱包”“MOT_T_CASH”“MAD 公开密钥 B”等本轮字符串。
- 自审结论：当前评估基线为 2.0.1 (21)；发现 preview debug 两项 `UpdateCheckerTest` 仍断言 2.0.0 列表（基线红灯），已在 2.0.2 清单更新后同步断言为 2.0.2；另发现 `TUnionReader` 发卡机构取 8 字节会带出 FF 填充并修正；自审仍确认数字人民币硬钱包与专有密钥保护的 MIFARE 业务数据不具备公开可读路径，不为追求“覆盖”而伪造支持。四包均未做真机/真卡复测，站点与镜像检查通过，Qoder 镜像发布仍由 Qoder 端执行。
- 分发与 GitHub：`site/downloads/` 与 `dist/qsite/downloads/` 放入 2.0.2/2.0.2-preview1 新包；`site/data/releases.json`（LF）与 `dist/qsite/data/releases.json`（CRLF）更新 latest 为 2.0.2 (22) / 2.0.2-preview1 (42)，旧 latest 移入 history；`node scripts/check-site.mjs` 与 `node scripts/check-qsite.mjs` 通过。公开仓库 `ZSOF-Rui/SuperReader` 提交 `5b0f6d6`（父 `804c66d`）并补充状态说明 `2c33af5`，fetch/rebase 后 fast-forward 推送 `main`，无强推。GitHub Release `v2.0.2`（id `492848486`，latest）与 `v2.0.2-preview1`（id `492848760`，prerelease）资产分别为 `SuperReader-2.0.2.apk`（id `921647065`）+ `SHA256SUMS.stable`（id `921647446`）与 `SuperReader-2.0.2-preview1.apk`（id `921648067`）+ `SHA256SUMS.preview`（id `921648445`）。复核 GitHub raw 清单及两个 Release 资产，大小与 SHA-256 均匹配；官网 `data/releases.json` 与两个 APK 已实际下载，哈希与清单一致。Qoder 镜像站仍停在 2.0.1（线上复核 2026-12-22），本机 `dist/qsite` 已准备但 DSH 无 Qoder Sites MCP，需 Qoder Desktop 用新 actionId 发布后四路复核。本地主仓库代码提交 `4b4a09f`，发布状态文档随后的提交补齐。
- 边界：仍是测试签名，不可上架商店；lab 只留本机 `dist/`，不发布、不分发；以上真卡反馈修复等待用户使用 2.0.2 新包逐张复测后再确认效果。

#### D69 IIN/县级发卡地、天府通/岭南通本地钱包、CityUnion 流水与行程城市（2026-12-23）

- 触发：用户反馈六类问题并指定 TrafArch（MPL-2.0 逻辑参考）及读卡识途/已拆解软件为参考，特别要求 TU+CU 双表卡同时显示 CityUnion 余额与消费记录。
- 实现：`TransitDatabase` TU 同城别名（1121/3018/0755/7835/3000/5180/9101/9102）与县级发卡地（长岭/镇赉/通榆/扶余）；`LocalTransitReader` 增加天府通 0x18/0x10/0x09 主钱包流水、DF1002 次卡流水（`TransactionInfo.countDelta` 持久化到三处存储）与岭南通 PAY.APPY 优先 Case4 选择、PAY.TICL 流水；`CityUnionReader` 兼容余额 P2=02/01、跳过状态首字节、读取 SFI 0x18/0x10/0x1A/0x06/0x19；`TransitParsing` 对 CU 类型分类并移除乘车城市发卡地兜底；`mergeTrips` 按协议隔离并放宽地铁进出站配对。
- 验证与发布：本地四 flavor 全量单测通过（新增测试覆盖天津别名/县级发卡地、本地钱包余额首字节、CU 0x1A 消费、TU/CU 同行程隔离、地铁跨线进出站、天府通双标本地钱包+次卡、岭南通双标本地钱包）；`d39870e` 触发 Actions run `51259435611` 四 job 全部 success；自动提交 `be76330`，Release `v2.0.6`（id `494080839`，latest，APK 13,820,218 B，SHA-256 `ab17d608b3f34d0915d19824008273c0e21d5fc9e476fb3b7a60985bc0208a8a`）与 `v2.0.6-preview1`（id `494080893`，prerelease，13,820,234 B，SHA-256 `880dfb48d39452b729df7270a569ddc8a2d8e7717f1741ac7530a85e32c84f42`）；官网/raw/APK 下载哈希与 versionName/versionCode、zipalign、签名 `c5446d7d…` 实网复核通过。
- 边界：本轮的协议解析基于 TrafArch/CJ-T 331/TripReader 公开资料与合成夹具，尚未由用户在真实天府通三钱包卡、岭南通双标卡、CityUnion 双表卡上逐张验证；县市级 IIN 表只纳入已核对条目，未编造未知归属；杭州等城市细则与本地应用全量适配仍需继续补充。

#### D68 GitHub Actions 自动测试、自动发布、站点回写与 Pages 部署（2026-12-23）

- 触发：用户要求验证后续版本只需提交源码即可由 GitHub Actions/Workflow 自动发布、更新官网及 GitHub Release，并用 Actions 承担测试环境以减少本地成本。
- 工作流：公开仓库 `.github/workflows/ci.yml` 改为 `CI and Auto Release`，包含 `android`（四 flavor 单测、official/preview/dev Debug 构建、权限/HTTPS 端点校验、main 推送稳定签名校验）、`site`（app.js 语法、release-tools 自测、check-site）、`release`（版本检测、下载 Actions APK、生成站点/清单/下载/README/CHANGELOG、自动创建/更新 Release 并提交）、`deploy-pages`（复核并部署 Pages）。`workflow_dispatch` 支持 `dry_run` 只测试构建；没有版本递增的 main 推送只测试、不重复发布。
- 脚本：新增 `scripts/release-tools.mjs` 与 `scripts/release-tools.test.mjs`。`detect` 比较 `app/build.gradle` 与 `site/data/releases.json`，校验 versionCode/versionName 递增；`prepare` 计算 APK 大小/SHA-256、更新 manifest latest/history、回写首页动态占位（版本、code、文件名、SHA、日期、大小、摘要与校验命令）、README 下载表（含 `site/downloads/` 链接）与 CHANGELOG；发布说明优先取 CHANGELOG 版本小节，否则取上个 tag 以来的提交主题。
- 稳定签名：配置仓库加密 Secret `ANDROID_DEBUG_KEYSTORE_BASE64`（来自本地 `~/.android/debug.keystore`，证书 `c5446d7d…`，不入库）；首次 CI 失败因未显式设置 `ANDROID_USER_HOME` 导致 Gradle 未使用恢复的 keystore，修复后在 main 推送用 apksigner 校验 official/preview 证书成功。`app/build.gradle` 支持 `BUILD_ID`/`BUILD_TIME` 环境变量固定构建标识，Android job 输出给 release job 写入 manifest。
- 站点改造：`site/index.html` 的版本特定说明改为通用文案或 `js-stable-*`/`js-preview-*`/`js-release-summary` 动态占位；`site/assets/app.js` 从 `releases.json` 水合全局版本、文件名、摘要与回退；`UpdateCheckerTest` 不再写死 2.0.4 常量且公开 CI 无 `dist/qsite` 时回退站内清单；`.release/` 加入 `.gitignore`。
- 验证：首次流水线提交 `726e75e`（run `51103018457`）发现签名校验失败并修复为 `f889b0e`；run `51103798803`（无版本变更）Android/Site/Release 成功、Deploy Pages 跳过。仅提交源码版本递增与更新说明 `de7fca7` 后，run `51104550710` 四个 job 全部 success；自动提交 `4f831ac`（github-actions[bot]）。Release `v2.0.5` id `493138394`（latest，APK `SuperReader-2.0.5.apk` id `922568398`，13,820,218 B，SHA-256 `d1142c36e18bdb5df39f4f7c5b51548c715088f846c377d72d73a36204e74357`；`SHA256SUMS.stable` id `922568396`）与 `v2.0.5-preview1` id `493138509`（prerelease，APK `SuperReader-2.0.5-preview1.apk` id `922568779`，13,820,234 B，SHA-256 `169ee05e514ca9a3dc5194ee9afb3528e3a82a8d7e2dd63d84df066b0478ab73`；`SHA256SUMS.preview` id `922568782`）。官网、GitHub raw、Release 资产与自动构建 APK 已实网下载核对大小/SHA-256、versionName/versionCode、zipalign 与签名证书 `c5446d7d…`；manifest buildId `gha-51104550710-1`、builtAt `1797955582275`。
- 修复：自动生成的 README 下载表最初写成 `downloads/...`（相对仓库根缺 `site/` 前缀），已修脚本为 `site/downloads/...` 并修正 README；补充发布说明与动态文案。后续版本只需修改源码/版本号推送 main；Qoder 镜像站仍需 Qoder Desktop 发布，真实 NFC 与真机验证仍需本地设备。

#### D67 首页应用卡号、八达通真实卡号口径、首连与启动加载重构、Actions 与全源码开源（2026-12-22 深夜）

- 触发：用户指出双标卡副应用号码没有在结果页首页显示；八达通卡面 8/9 位卡号与 FeliCa IDm 不是同一号码；上一轮“正在连接卡片”等待只略短；启动时一次加载全部数据表可能拖慢启动；GitHub Actions/Workflow 报错；并要求在现有 SDK/ADB 模拟器运行自审、多次脱敏审核后将整个项目源码提交到 GitHub。
- 八达通号码结论：公开免密 FeliCa 余额服务 `0x0117` 块 0 只提供余额等字段，不包含卡面 8/9 位卡号；Metrodroid 同样将 `serialNumber` 留空，TransitICReader 通过 OCAP 在线查询获取卡号并按 IDm 保存。项目保持离线只读、不上传卡片数据，因此不发送 IDm 到 OCAP。新增 `OctopusCardNumber` 与 `OctopusNumberStore`：界面把 `FeliCa IDm` 标注为芯片识别码；用户可在结果页补录实体卡面或八达通 App 的 8/9 位卡号，仅保存在本机 SharedPreferences 并按 IDm 关联；独立八达通结果以此作为主号码，双标卡合并结果同时显示 IDm 与“八达通卡号”。
- 首页显示：`ResultScreen` 在身份卡下方新增 `TransitAppNumbersPanel`“应用卡号”，显示主应用号码与 `TransitChannelFields` 输出的副应用号码（如澳门通卡号、八达通 IDm）；主号码仍遵循脱敏/显示完整卡号开关。
- 首连与启动：`ReaderViewModel.init` 不再预热大型 `BankBins`，只预热站点表；`CardReader`/`EmvReader` 通过 `bankBinsProvider` 延迟到真正读到支付应用与 PAN 后才加载 BIN 表，避免启动 CPU/内存峰值并减少交通卡首连前的阻塞；`MacauPassReader` 在已命中交通应用后跳过 `AMTJAVACARD` 回退探测；保留命中后跳过私有 DF/Calypso/海外 AID、连续两条空白记录停止、ISO-DEP 1.5 秒超时、站点表预热与 600ms 回调冷却。未声称固定毫秒提升，真实速度仍待真机测量。
- 测试脱敏：五份用户日志提取的真实 UID、交通联合完整卡号与厂商块未进入公开测试夹具。原有测试中的真实 UID 统一换成合成 `A1B2C3D4`（BCC `04`），北京Pass/八达通全国通测试序列号与 EC FCI 换成合成 `3105170099999999999` / 合成最小 FCI；新增 `OctopusCardNumberTest` 覆盖格式归一化、独立卡/双标卡区分 IDm 与卡面卡号。`CardReaderTest` 覆盖 BIN provider 对交通卡不加载、真实支付应用才加载。
- 验证：四 flavor 各 **324 项单测 / 0 失败 / 0 错误**（新增 4 项）。`app/build.gradle` 升为 official 2.0.4 (24)、preview 2.0.4-preview1 (44)、dev 2.0.4-dev1 (48)、lab 0.1.0-lab15 (9015)；四包 clean 构建，`BUILD_ID=20261222T152707Z`、`BUILD_TIME=1797953227924`，均沿用 Android Debug 测试证书 `c5446d7dc89f4f6474d5de9327a05f855861a62af57408d4d3a439da22ad73ac`；ZIP 138=138、`zipalign -c 4` 与 `apksigner verify` 全部通过。正式包 `dist/SuperReader-2.0.4.apk` 13,820,470 字节 SHA-256 `a7b15208...f52dc`，预览包 13,820,486 字节 SHA-256 `db22270f...c5cd5`，开发包 SHA-256 `40cdd41f...1186a`，实验室包 SHA-256 `22e4d6b5...e350`。
- 模拟器：使用项目已有 AVD `superreader`、SDK 35 模拟器。新版 Emulator 需要将 `USERPROFILE`/`LOCALAPPDATA`/`ANDROID_EMULATOR_HOME` 与 TEMP 重定向到项目 `.tmp/emuhome`，否则会因写主机目录 Access Denied 退出。启动后 `adb install -r` 成功，`am start` 后 `topResumedActivity` 为 `com.superreader.app/.MainActivity`，`dumpsys package` 显示 versionName=2.0.4/versionCode=24；采集首页二进制截图与 uiautomator XML，确认首页“卡阅/把卡片贴在手机背面/交通卡/银行卡/读取电子证件”等节点正常，应用进程存活，AndroidRuntime FATAL 日志为空。模拟器无 NFC，未验证真卡读取、八达通补录交互或速度。
- Actions：`.github/workflows/pages.yml` 增加 `actions: write` 权限与部署前清理同一 run 中旧 `github-pages` artifact 的步骤，解决 rerun 重复 artifact 失败；`ci.yml` 增加 `:app:testLabDebugUnitTest`。公开仓库移除重复的 site-check 工作流，只保留 `ci.yml` 与 `pages.yml`，避免引入依赖私有签名 secret 的 tag 发布工作流；首次 CI 因 `android-actions/setup-android@v3` 调用已被上游删除的 `sdkmanager tools` 失败，已移除该 action，改用 runner 自带 SDK 的 sdkmanager 安装 platform 35/build-tools 35。第二次 CI 暴露 UpdateChecker 清单断言仍写死 2.0.3 且依赖未提交的 dist/qsite；现已更新为 2.0.4 常量并在镜像清单不存在时回退到同源站内清单，四个 flavor 重跑各 324 项全绿。
- 开源审查：公开仓库合并 300 个受版本控制文件（app 145、windows 11、ios 16、gradle 2、promo 31、scripts 3、docs 49 等）；三轮检查覆盖五份日志提取标识、真实 UID/卡号/完整卡号、密钥模式（GitHub token、私钥、AWS key）、本机路径与第三方素材。公开仓库不含 dist、构建产物、.tools、.gradle-home、tripreader-data-master、日志、local.properties、keystore、真实卡/证件数据、第三方 APK/PDF 与 `04-deepseek` 第三方角色素材；公开仓库的 README/CONTRIBUTING/APP-LICENSE/LICENSE/CHANGELOG 已改为完整 MIT 开源口径。真实用户 UID/卡号仅存在于本项目外的用户日志，未提交。
- 站点：`site/data/releases.json` latest stable 2.0.4 (24) / preview 2.0.4-preview1 (44)，history 保留 2.0.3；`site/downloads/` 新增正式与预览 APK；`site/index.html` 更新版本、哈希与说明；`node scripts/check-site.mjs`、`node scripts/check-qsite.mjs` 通过。`dist/qsite` 已准备 2.0.4 双通道与静态资源（26.4 MiB），Qoder Desktop 发布仍待用户侧执行。
- 发布复核：公开仓库源码提交 `2a736f1`（Pages run `51097188541` success）、CI 修复 `6e3725d`、清单断言修复 `f469449`（CI run `51099132735` 的 Android tests and debug APKs 与 Site manifest and local assets 均 success，四 flavor 各 324 项，debug APK 三个 flavor 打包、权限/HTTPS 端点校验与产物上传成功）；GitHub Release `v2.0.4` id `493083849`（latest，资产 `SuperReader-2.0.4.apk` id `922401312`、`SHA256SUMS.stable` id `922402452`），`v2.0.4-preview1` id `493083916`（prerelease，资产 `SuperReader-2.0.4-preview1.apk` id `922402598`、`SHA256SUMS.preview` id `922403103`）。官网、GitHub raw、Release 资产已实网下载核对大小与 SHA-256 一致；公开源码 raw 可访问。Qoder 镜像站仍待 Qoder 端发布。
- 待办：用户用 2.0.4 真机复测首连耗时、八达通卡号补录、多标卡首页显示与 D66/D65 历史问题；Qoder 镜像站发布；生产签名、iOS 编译与 Windows 真卡验收未做。

#### D66 多标卡应用号码、首次贴卡性能、重复回调、商户与线路码显示（2026-12-22 晚）

- 触发：用户继续反馈 2.0.2 的五类体验问题：多标卡只显示主应用（交通联合）卡号，八达通/澳门通应用号码缺失；首次贴卡连接等待偏长；中途移卡/读完不移卡时双标卡重复触发甚至循环；非交联卡消费的商户/终端信息不显示；地铁进出站与公交线路码在交易行摘要里丢失，并询问交通联合城市数据是否已导入。
- 多标卡应用号码：新增 `TransitChannelFields`，为每个副交通应用输出应用名、类型及带标签的号码字段，如“八达通 · FeliCa IDm”“澳门通 · 卡号”（敏感号码仍脱敏）；`CardReader.combineTransitChannels` 与 `PairedCardMerger` 共用该字段生成器，主身份仍是主应用卡号，副应用号码在卡片信息中逐项可见。
- 首次贴卡性能：`ReaderViewModel` 在 init 中后台预热 `TransitDatabase` 与 `BankBins`，避免首次贴卡时同步解析大表；`TUnionReader` 的 1E/0x18 与 `CityUnionReader` 交易扫描连续两条全零记录即停止；`CardReader` 重排探测顺序，纯银行卡在 EMV 命中后跳过私有 DF、Calypso 与海外交通 AID 探测，交通卡命中后跳过无关私有探测；`IsoDepTransport` 单次超时由 3 秒改为 1.5 秒。没有改动原有只读边界。
- 防重复回调/循环：新增 `TagDiscoveryGate`（按 UID/IDm + techList 生成签名，读取完成后同一签名 600ms 冷却），`MainActivity` 在读卡占用期间忽略重复标签、在八达通双标卡 `waitingForOctopusFeliCa` 二次轮询时放行 NFC-F；`ReaderViewModel.backHome`/`backFromResult` 清理八达通等待任务，避免返回后遗留二次轮询状态。该逻辑覆盖读完不移卡的重复 ReaderMode 回调，也允许移卡后重新贴卡。
- 非交联消费显示：`transactionRoute` 不再在 city 非空时吞掉副标题：支持“卡内线路码 N”“线路/站点码”，无线路时保留“商户终端/物贩终端/公交终端/商户位置码/机器”等摘要。`MacauPassReader` 交易记录按公交/零售区分，零售模式标为 RETAIL 并显示商户终端；`TMoneyReader` 显示“商户/终端”；`SuicaReader` 物贩显示“商户/物贩终端”；`EasyCardReader` 零售显示商户位置码与机器；`DolLogs` 无站名消费优先显示 9F4E 商户名。八达通交易仍受加密服务限制，无商户记录可读；其他卡的商户若芯片只存终端号，只显示终端号而不编造店名。
- 地铁出入站/公交与数据核对：`mergeTrips.combineTrips` 在进站与出站/消费记录合并时保留方向；即使站点表未命中，标题仍显示“进站 → 出站”，站点命中时显示“进站站 → 出站站”。交易行摘要修复卡内线路码与商户文本。核对随包 `transit_map.csv` 为 26,473 行，覆盖上游 tripreader-data 的 34 个交通联合城市与 5 个城市一卡通城市文件，含北京/上海地铁与上海/大连/太原公交表（如上海 1151 → 国际旅游度假区1、大连 29010000 → 开发区公交），`TransitMapDataTest` 新增代表行断言。上游没有站点表的城市（如黄山）仍显示卡内编码与终端号，不猜测线路名。
- 测试：新增/更新 10 项用例：`PairedCardMergerTest` 校验八达通 FeliCa IDm 字段；`CardReaderTest` 校验澳门通卡号字段与交通/纯银行卡跳过无关探测；`TransactionTripsTest` 校验未解析站点时保留进出站方向；`TransactionRouteTest` 校验公交线路码、澳门通商户终端与 Suica 物贩终端；`TUnionReadEfficiencyTest` 校验空白记录最多各读两条；`TagDiscoveryGateTest` 校验冷却/二次轮询/复贴；`MacauPassReaderTest` 校验公交与零售终端；`TransitMapDataTest` 校验代表线路/公交站行。四个 flavor 各 **320 项 / 0 失败 / 0 错误**。
- 构建：四个版本号升到 official `2.0.3 (23)`、preview `2.0.3-preview1 (43)`、dev `2.0.3-dev1 (47)`、lab `0.1.0-lab14 (9014)`；`BUILD_ID=20261222T133235Z`、`BUILD_TIME=1797946355544`，均使用 Android Debug 测试证书 `c5446d7d…`，ZIP 138=138、zipalign 与 apksigner 通过。official 13,804,086 B / `ad62ed014111d0a1b5ffebbdcc78d21fdcae5913158485b03abbef6dd04c0da7`；preview 13,804,102 B / `8f7dce582d34ca10570f595c5f9b8477963d379fe9046030f42cf3f0a4abe1af`；dev 13,804,102 B / `2f5e270e935cf3ec5e1c8e326b22450e492c0479f18efd2778189dfa165ebd61`；lab 13,804,102 B / `b9894ba2fbbb2ad2676eb725cb2d84c27d5820b2052d5e291cfac29a51d07c76`。新包置入 `dist/`，未覆盖旧包。
- 边界：本轮改动尚未真机/真卡复测；速度改善为减少 APDU 探测与预热，不等同于所有机型均达到固定毫秒数；非交联卡只有芯片保存了商户/终端字节时才显示对应文本，不凭编号查造商户名；站点表覆盖受上游公开数据限制。Qoder 镜像站仍待 Qoder Desktop 发布。
- 发布与复核：公开仓库提交 `f3ff17b`（父 `2c33af5`）已 fast-forward 推送，状态说明补充提交 `8e59a4c`；GitHub Release `v2.0.3`（id `492903306`，latest）与 `v2.0.3-preview1`（id `492904078`，prerelease）资产为 `SuperReader-2.0.3.apk`（id `921826481`）+ `SHA256SUMS.stable`（id `921827171`）与 `SuperReader-2.0.3-preview1.apk`（id `921827748`）+ `SHA256SUMS.preview`（id `921828429`）。首次 push 的 Pages 部署因重复 artifact 失败，改用 `workflow_dispatch` 新运行 `51072023748` 后成功；实际下载官网清单与两个 APK、GitHub raw 清单与两个 Release 资产，大小/SHA-256 全部与构建一致。Qoder 镜像站仍停在 2.0.1，准备好 `dist/qsite` 待 Qoder Desktop 发布。

### 2.2 做出后又反转的决策

#### R1 证件性别：从“未注明”改为“机读区无此字段”

- 原决策：所有非 M/F 的性别值统一显示“未注明”。
- 反转原因：2014/2015 版中国通行证机读码根本没有性别字段，把它显示成“未注明”会让用户以为芯片给了空值。用户明确质问“为什么性别显示未注明”。
- 当前做法：`MrzFormat.CN_CARD` 返回“机读区无此字段 · 以证面为准”；ICAO MRZ 中的 `<` 才显示“未注明”。代码：`EmrtdMrz.kt:32-40`。
- 再评估：出现新的证件机读码格式时，先确认字段是否存在，再决定文案；不要按“空值=未注明”一刀切。

#### R2 PBOC 交易日志：从“只查 GET DATA + EMV SFI 位移”改为“FCI 优先 + 纯 SFI + 45 字节回退”

- 原决策：按 EMV 习惯，从 SELECT AID 的 FCI 之外用 GET DATA 取 `9F4D` 日志入口，且把 SFI 当作 `SFI<<3` 处理。
- 反转原因：用户真实银行卡的日志入口在 SELECT AID 的 FCI（`BF0C`）里；该卡是 PBOC 纯 SFI `0x0B`，按 EMV 位移会读成错误记录；卡内没有 `9F4F`，必须按 JR/T 0025.13 的 45 字节默认格式解析。
- 当前做法：先读 FCI 中的 `9F4D`/`9F4F`，再回退 GET DATA；纯 SFI 先按原值尝试；无格式时用 45 字节默认格式；现金日志用 SFI `0x0C`。代码：`DolLogs.kt:16-20`、`108-144`。
- 再评估：只有拿到真实卡片日志或规范新版本时才改；不要因为“看起来重复”删掉回退分支。

#### R3 首页卡种轮播：从“保留”改为“用户要求取消”

- 原决策：首页用 `HorizontalPager` 自动轮播“支持的卡片”，理由是卡组织会增长、列表不宜无限拉长；这是 1.1.0 时期的布局决策。
- 反转原因：用户在最新需求中明确要求“首页轮播展示卡类型取消”。
- 当前状态：**已在 1.4.0 执行**。首页“支持的卡片”区块、`SUPPORTED_GROUPS`/`SupportedCardsCarousel`/`SupportedGroupCard` 与自动滚动协程均已删除，卡种说明移到设置里的“支持的卡片与限制”。
- 再评估：用户再次要求展示卡种时，优先放到“关于/支持范围”页，不要恢复首页自动轮播。代码：`HomeScreen.kt`。

#### R4 通行证 BAC：从“只按护照顺序”改为“通行证顺序优先，再回退护照顺序”

- 原决策：BAC 三元组按 ICAO 护照的“证件号 + 出生日期 + 有效期”生成。
- 反转原因：中国通行证的芯片在部分实现中要求“证件号 + 有效期 + 出生日期”；用户真机通行证曾出现 BAC 失败/读不出。
- 当前做法：先试通行证顺序，失败再试护照顺序；成功后给出提示。`EXTERNAL AUTHENTICATE` 先按 `Le=0x28`，芯片拒绝时用 `Le=0` 重试。代码：`EmrtdReader.kt:62-95`、`353-376`。
- 再评估：新增证件类型时不要猜顺序；用 ICAO 9303 工作示例和真实证件同时验证。改动 MAC/加密流程必须补测试向量。

### 2.3 考虑过但没做，或仍未决

#### N1 检查更新：三路清单已落地（原“纯离线提示”已结束）

- 考虑过：加 `INTERNET` 请求版本接口；引入应用内下载；用浏览器打开发布页。
- 当前状态：D33 实现官网 + GitHub 双路，D34 增加 Qoder 镜像站第三路；D49 加入启动 900 ms 后自动检查与按版本去重的弹窗，并保留设置内手动复查。三路 HTTPS 并发，只读取清单；不自动下载或安装，也没有后台周期检查。
- 仍可选：点击“下载”跳浏览器（当前行为）、应用内下载安装；后者需要单独确认权限与安全边界。
- 触发：用户明确要求应用内下载或后台周期更新时。

#### N2 夜间模式：已完成 token 化

- 考虑过：把 `Theme.kt` 的 `lightColorScheme` 直接换成 `darkColorScheme`，快速交差。
- 未采用的原因：界面有 60 余处硬编码颜色和大量固定语义色；只换 colorScheme 会出现浅色卡片、白底文字、状态栏图标不可读。
- 当前做法：见 D12。浅色/深色/跟随系统均已接入；系统栏随明暗重设；`values-night` 兜底冷启动窗口。
- 再评估：新增页面/控件必须使用 palette token；不要在 Compose 外读 token getter。模拟器验证只能证明 UI，不证明真机所有厂商系统栏行为。

#### N3 release 签名：暂未做

- 考虑过：生成 release keystore、配置 `signingConfig`、开启 minify。
- 未做的原因：当前只侧载；keystore 一旦丢失就无法覆盖更新；用户没有要求上架。
- 当前建议：继续用 debug 交付可以，但文档和回复中不要称其为“正式版/可上架版本”。要做 release 时先备份 keystore 和口令，并告知用户换签名会丢本地数据。
- 触发：公开发布、应用商店、长期分发。

#### N4 交联交易标记：已做“推断版”，精确规则仍未实现

- 考虑过：直接从现有 0x18/0x1E 记录里按金额/时间猜“换乘优惠、换乘免费、清晨用卡”。
- 当前状态：1.4.0 已实现 D13 的推断标记（换乘、免费、免费换乘、清晨、夜间），全部标“推断”；没有实现各城市换乘优惠金额、免费换乘政策、月度累计优惠。
- 未完成的原因：没有 TripReader 的推断算法，也没有用户真实换乘记录做对照；城市规则差异大，猜时间窗和折扣会误导用户。
- 触发/下一步：采集真实记录与 TripReader 同卡截图（附录 A.2/A.5），再做城市策略表、单元测试和真机复验。

#### N5 直接复制 TripReader 代码：明确放弃

- 考虑过：把反编译出的混淆代码或 Room 数据库直接接入。
- 未做的原因：版权、可维护性、混淆代码不可读；且会把第三方实现细节带进只读应用。
- 当前建议：只参考公开数据与外部行为，自己按规范和真实记录实现；保留“关于”中的 CC BY 4.0 署名。

## 3. 失败路径与坑

### P1 真机通行证性别显示“未注明”

- 症状：中国通行证结果页性别固定显示“未注明”，用户质疑字段是否存在。
- 根因：`parseCnCard` 把性别设为空字符串；展示层把所有非 M/F 值统一映射为“未注明”，把“机读区没有该字段”和“字段为未注明”混为一谈。
- 修复：`EmrtdMrz.kt:32-40` 增加 `MrzFormat.CN_CARD` 分支；测试覆盖 CN_CARD 与 ICAO `<` 两种情况。
- 验证：单元测试通过；模拟器注入更新后的已保存报告后，字段文案显示为“机读区无此字段 · 以证面为准”。
- 副作用：旧卡包 JSON 里保存的是旧字段文本，不会自动改写；看到旧文案时先确认是不是历史/已保存条目，不要误判为代码回归。

### P2 银行卡有余额但没有交易记录

- 症状：PBOC 借记卡能显示 PAN/有效期/电子现金，但“交易记录”为空；第三方“票卡分析专用工具 5.5”能看到 `2026.08.25 14:05:44 金额 5000.00` 等记录。
- 根因（三个叠加）：
  1. 日志入口 `9F4D` 只通过 GET DATA 读取，真实卡把它放在 SELECT AID 的 FCI `BF0C` 中。
  2. 真实卡是 PBOC 纯 SFI `0x0B`，旧代码按 EMV 规则右移 3 位，发出 `00B2010C00` 而不是 `00B2015C00`。
  3. 卡内没有 `9F4F` 日志格式，旧代码没有回退到 JR/T 0025.13 的 45 字节默认格式。
- 修复：`DolLogs.kt:108-144` 改为 FCI 优先、GET DATA 回退；原始 SFI 不是 8 的倍数时先按纯 SFI；无格式时按 45 字节解析；现金日志 `0x0C`；增加严格长度校验与告警。
- 验证：`DolLogsTest` 8 个、`CardReaderTest` 6 个全部通过；**没有在真实银行卡上复验**。
- 副作用：读取 APDU 增多，个别卡可能返回 `6A82`；告警文案会提示“按 PBOC 45 字节日志解析”，不要把它当错误。下一步必须让用户拿同一张卡复验。

### P3 通行证早期出现乱码、TD1 误标、照片无法解码

- 症状（用户截图）：证件姓名/号码为乱码，格式被标成 TD1，照片无法显示，MRZ 行疑似错位（如 `CSCK084...`、`NFMFL...`），并伴随校验/日期解析告警。
- 根因：中国通行证使用 3×30 字符的专用机读码，不是标准 TD1；早期用 TD1 长度猜测格式。BAC 三元组顺序和 `EXTERNAL AUTHENTICATE` 的 `Le` 处理也与部分芯片不兼容。
- 修复：`EmrtdMrz.kt:70-111` 增加 `isCnCard`/`parseCnCard`，先识别 `CS`/`CD` 前缀和 30 字符首行；`EmrtdReader.kt:62-95` 先试通行证 BAC 顺序；`353-376` 增加 `Le=0` 重试；照片走 `EmrtdPhoto.kt`/`jp2-android`。
- 验证：17 个 `EmrtdTest`、9 个 `EmrtdPhotoTest` 通过；据用户反馈，真机通行证后来能读出信息并反馈性别文案问题，说明主链路已通；1.3.2 之后未再真机复验。
- 副作用：通行证 BAC 会多尝试一种顺序，耗时略增；失败告警会提示“已按通行证机读码顺序完成 BAC 认证”。不要为了“快”删掉回退顺序。

### P4 代码修好后，旧卡包仍显示旧文案

- 症状：性别文案修复后，打开“我的卡包”里的旧记录仍显示“未注明”，看起来像没修好。
- 根因：卡包保存的是完整报告字段文本，不是每次渲染时重新计算；旧 JSON 是修复前写的，不会自动迁移。
- 修复/处理：生产代码不需要为这次文案改动做迁移；验证时可在 `.tmp` 构造新 JSON，用 `adb run-as com.superreader.app` 临时替换 `files/saved_cards.json`，截图后清除应用数据。不要为了测试去改生产 JSON 解码逻辑。
- 验证：替换后截图确认字段换行正常。
- 副作用：临时注入的数据会污染本机卡包；测试结束要清理或还原，别把它当真实用户数据。

### P5 “未读取到交易记录”告警与已读到的交易同时出现

- 症状：交易列表非空，但告警区仍显示“未读取到交易记录”。
- 根因：读取阶段先加了告警，后续合并/解析出交易后没有撤销。
- 修复：`CardReader.kt:84-92` 在构建报告时按 `transactionKey` 去重，并在交易非空时移除包含该文案的告警。
- 验证：`CardReaderTest` 覆盖。
- 副作用：这是按字符串匹配移除告警；如果以后改文案，必须同步更新清理逻辑或改成结构化告警码。

### P6 模拟器没有 NFC，贴卡永远不会读

- 症状：模拟器里点“等待贴卡”没有任何反应；只有演示卡能进入结果页。
- 根因：AVD 没有 NFC 硬件/射频；应用的 `enableReaderMode` 不会收到 Tag。
- 处理：UI 走演示卡；协议走 `FakeCardTransport` 单元测试；真实读取只能真机。不要因为模拟器无反应就改 reader mode 或加假数据。
- 验证：`adb devices` 常为空；AVD 为 `.tools/avd/superreader.avd`（Pixel 5，API 35，无 Play Store）。
- 副作用：UI 截图不能证明协议正确；任何“读卡成功”的结论必须有用户真机确认。

### P7 构建环境是定制的离线环境

- 症状：直接运行系统 `gradle` 或未设置 `JAVA_HOME` 会找不到 JDK/依赖，或尝试联网失败。
- 根因：JDK 17、Gradle 8.9、依赖缓存、Android SDK 都在项目 `.tools`/`.gradle-home`；构建必须 `--offline`。
- 修复/命令：
  ```bash
  export JAVA_HOME=<PROJECT_ROOT>/.tools/jdk17
  export GRADLE_USER_HOME=<PROJECT_ROOT>/.gradle-home
  cd <PROJECT_ROOT>
  .tools/gradle-8.9/bin/gradle testOfficialDebugUnitTest testPreviewDebugUnitTest testDevDebugUnitTest assembleOfficialDebug assemblePreviewDebug assembleDevDebug --offline -q
  ```
- 验证：2026-11-01 重跑退出码 0，三 flavor 各 145 个测试全部通过；生成 1.7.0 正式 APK、1.8.0-preview1 预览 APK 与 1.9.0-dev1 开发 APK（`assembleDevDebug`）。
- 副作用：不要删除 `.tools`、`.gradle-home`；新增依赖需要先解决离线缓存，不能假设有网。

### P8 Git Bash 的工作目录和 Android 路径

- 症状：命令在错误目录执行；`adb push /sdcard/...` 被 Git Bash 改写成 Windows 路径。
- 根因：shell 的工作目录可能停留在 `.tmp`；MSYS 会做路径转换。
- 处理：每条命令显式 `cd /f/Program/SuperReader`；涉及 Android 设备路径或 `aapt` 参数时加 `MSYS_NO_PATHCONV=1`。
- 验证：`pwd` 和 `adb shell ls /sdcard` 结果符合预期。
- 副作用：无，但能避免大量“文件不存在”的假故障。

### P9 dist 里的 APK 是可调试的 debug 包

- 症状：`dist/SuperReader-1.6.0-dev3.apk` 能安装，但 `aapt` 显示 `application-debuggable`，`apksigner` 显示 `CN=Android Debug`。
- 根因：构建命令是 `assembleDevDebug`，`app/build.gradle` 没有 release 签名配置。
- 处理：侧载可以继续用；不要把它描述为正式发布包。要做 release 时先创建/备份 keystore，再评估换签名导致卸载丢数据的问题。
- 验证：`apksigner verify --print-certs` 和 `aapt dump badging`。
- 副作用：debug 包性能与安全模型都不是发布级；debug 证书不能被信任为发布身份。预览版和正式版包名不同，可以并存；同一包名内才能 `adb install -r` 覆盖；换机/换 key 会报 `INSTALL_FAILED_UPDATE_INCOMPATIBLE`，卸载重装会丢本地历史与卡包。

### P10 给持久化模型加字段会静默破坏旧 JSON

- 症状：新增交易标记/设置字段后，旧卡包或历史加载失败，或字段恒为 false/0。
- 根因：`ReportCodec`/`HistoryStore` 是手写 `org.json` 解码；`opt*` 对缺失键会给默认值，但如果新增必填字段、改枚举名或改语义而没有默认值，就会丢数据。
- 处理：新增字段一律给 Kotlin 默认值；解码用 `optString`/`optBoolean`/`optJSONArray` 并容错未知枚举；不要改已有字段含义；必要时提升 `version` 并写迁移。
- 验证：加“旧 JSON 无新字段仍可加载”的单元测试；用现有 `saved_cards.json` 样本做回归。
- 副作用：`version: 1` 目前只是标记，没有迁移器；不要误以为改了版本号就会自动迁移。

### P11 读卡识途的资源标签/数据库列名不等于算法

- 症状：已经找到 `FlagDawn`、`FlagDiscount`、`FlagTransfer`、`isFree`、`isDiscount` 等标签和列，却仍无法生成正确标记。
- 根因：这些只是资源名和表结构；真正的推断逻辑在 R8 混淆的方法里，需要反编译控制流或从真实记录反推。当前 `dexdump` 只有字符串/字节码文本，不能直接读出高级逻辑。
- 处理：不要根据标签猜“清晨=某个固定小时”“免费=金额为 0”；先收集真实卡记录和 TripReader 同卡同交易的输出，再做对照实验。参考证据在 `.tmp/tripreader/resources.txt` 和 `.tmp/tripreader/dexdump.txt`（约 145 MB）。
- 验证：任何标记规则都要有真实记录 + 单元测试 + 用户确认；没有真卡时只能标为“未验证”。
- 副作用：错误标记比不显示更糟，会直接误导用户对扣费的理解。

### P12 深色模式下“深底深字”

- 症状：切换深色后，证件页选中 chip 的 `Paper` 文字、首页读取阶段文字、`PineDeep` 背景上的文字几乎不可读。
- 根因：`PineDeep` 在浅色/深色两套 palette 里都保持深绿，原本配 `Paper`（浅色）的文字在深色主题下变成深色，直接叠在深绿上。`Paper` 在深色 palette 里也变深了。
- 修复：`PineDeep` 固定背景上的文字一律用 `Color.White` 或新 token `OnAccent`；正文强调色用 `Pine`，不要用 `PineDeep`。`SuperReaderApp` 当前阶段文字改为 `Pine`。代码：`DocumentScreen.kt`、`SuperReaderApp.kt`、`ResultScreen.kt`。
- 验证：模拟器逐页切浅色/深色截图；`SettingsScreen`/`HomeScreen`/`ResultScreen`/证件页没有回归。
- 副作用：以后新增“深色底”组件时，先确认底色在两套 palette 下是否都深；不要想当然用 `Paper` 当文字色。

### P13 诊断导出仍带完整应用序列号

- 症状：导出的 txt 顶部卡号已脱敏，但“卡片字段/应用字段”里仍有完整应用序列号或 PAN，和“卡号已脱敏”的说明矛盾。
- 根因：初版 `buildDiagnosticText` 只对 `identity.number` 调了 `maskNumber`，字段值是原样输出。
- 修复：`maskNumberLike` 同时检查字段 `sensitive` 标记、标签关键字（卡号/序列号/账号/证件号/PAN）以及字段值是否包含卡号数字；命中统一 `Hex.maskNumber`。原始 APDU/原始文件仍保留，因为诊断目的使然，文件末尾有“请勿公开分享”提醒。
- 验证：`DiagnosticExportTest` 2 个测试；模拟器实际导出后检查 txt。
- 副作用：脱敏会降低诊断可读性；不要为了“好排查”把完整 PAN 写回导出文件，除非用户单独确认。

### P14 免费乘车显示成“−¥0.00”

- 症状：零金额的消费记录在交易列表显示 `−¥0.00`，看起来像扣了钱。
- 根因：`amountText` 对 SPEND 一律加负号。
- 修复：金额为 0 时只显示 `¥0.00`，并配合“免费”标记。
- 验证：临时构造含 0 元消费的演示数据截图后已还原；规则本身有 `TransactionFlagsTest` 覆盖。不要为截图保留临时演示数据。

### P15 双通道卡只显示交通联合，城市一卡通信息消失

- 症状：一张卡同时带交通联合和城市一卡通应用时，结果页只有交通联合的城市、序列号和卡种；交易记录也看不出哪笔走 CU。
- 根因：`ReadSession` 只保存一个 `transitIdentity`，第二份交通身份读出来后因为“已有主身份”被丢弃；交易虽然合并，但 UI 没有通道字段。
- 修复：`ReadSession.transitIdentities` 按协议保留每一份身份；`mergeTransitIdentities` 取主身份 + 首个不同协议的副身份，经 `combineTransitChannels` 合并；`TransactionInfo.protocol` 驱动交易行 TU/CU 徽标；诊断导出补“通道”字段。
- 验证：`readsTUnionAndCityUnionDualChannelCard` 用分层 APDU 响应模拟两应用交叠，断言协议并集、副应用字段、3 笔交易通道分布。**没有真实双标卡复验**。
- 副作用：合并字段会多出“另含应用”等条目；单交通通道卡不显示徽标。若真实卡第二个应用读取失败，只会看到主通道，需结合告警判断，不要当成已经合并成功。

### P16 NfcF 读块帧少写块数，测试一开始就失败

- 症状：`FelicaFramesTest` 期望 `10060123456789ABCDEF0117018000`（15 字节），实际构造器输出 16 字节。
- 根因：FeliCa `Read Without Encryption` 的参数是“服务数 + 服务码 + 块数 + 块号”，最初漏了块数；同时 Android `NfcF.transceive` 的 `LENGTH` 字节包含自身，不需要 SoD/EoD CRC（系统会自动加）。
- 修复：`FelicaFrames.readBlock` 固定补块数字节，正确帧为 `10 06 IDm 01 17 01 01 8000`；`stripLength` 在响应首字节等于总长时去掉 LENGTH，兼容部分设备回显差异。
- 验证：`FelicaFramesTest` 5 个、`OctopusReaderTest` 4 个通过；**没有真实八达通验帧**。
- 副作用：不要按 ISO 7816 的习惯给 NfcF 帧加 Le/CRC；如果真机返回 `6A82` 或无响应，先抓原始帧核对 LENGTH 与 System Code 字节序。

### P17 悠游卡余额为 0：把扇区块号当成了绝对块号

- 症状：`EasyCardReaderTest` 期望 24,500 分（NT$245.00），实际为 0，交易也读不到。
- 根因：`MifareBlockTransport.readBlock` 的契约是“绝对块号”，而 `EasyCardReader` 传入的是“扇区内块号”（如扇区 2 块 0），真实卡上会读到块 0，测试桩也查不到对应块。
- 修复：`EasyCardReader` 读取前换算 `绝对块 = 扇区 × 4 + 块`，日志同时记录扇区/块与绝对块；`MifareClassicTransport.readBlock` 仍只接受绝对块。
- 验证：`EasyCardReaderTest` 3 个通过，余额 24,500 分、4 条记录、默认密钥告警正确。
- 副作用：当前只针对 MIFARE Classic 1K（每扇区 4 块）；若以后支持 4K 卡，扇区 32 起每扇区 16 块，不能继续用固定乘 4。

### P18 东莞银行（国际）港卡 BIN 在公开库里查不到

- 症状：用 `bankcard`、`card-bin-db`、`binlist`、`banks-db` 等公开数据检索“东莞银行（国际）/ Bank of Dongguan International / 東莞銀行（國際）”，只能找到母公司东莞银行和东莞农商行的内地号段，没有香港子行的号段；该行 2025-08-11 才开业，BIN 库尚未收录。
- 根因：公开 BIN 数据集更新滞后；新开业香港子行的发卡号段不会出现在内地卡表里；bincheck/binlist 的银行页也无法通过常规抓取访问（TLS/403）。
- 解决路径：先查到两条卡圈公开报告——Mastercard 号段 `54346440`（2025-06-18 Mastercard 发卡行 BIN 表更新，发卡机构记为 Bank of Dongguan Co., Ltd，卡等级 World、地区香港）和银联号段 `62245442`（DocOfCard 持卡人投稿）；两者互相独立，但不是银行官方公布。已加入离线表并在 `bank_bins_LICENSE.txt` 第 6 节标注低置信度。
- 验证：`BankBinsTest.bundledAssetMatchesDongguanInternationalHongKongCards` 只验证前缀匹配，不验证真实卡；**没有真实卡或银行确认**。
- 副作用：如果真实卡号段与报告不同，会显示“未收录”或匹配错误；不要为单张卡继续猜号段，先让用户提供卡号前 8 位，再决定增删行。也不要通过任何在线 BIN 查询接口核验（会把卡号前缀发给第三方）。

### P19 增量构建会产出 ZIP 结构不一致的胖 APK

- 症状：D53 第一次 `assembleOfficialDebug` 得到 14,116,766 B 的包，比同一份源码的干净包大 426 KB；ZIP 里有 148 个 local header，central directory 只有 138 条，三处 gap（153,275 / 141,391 / 131,207 B）。
- 根因：Gradle 增量打包在 assets 变动后复用了旧 `app-official-debug.apk`，把上一版的部分 entry 留在文件尾部成了孤儿数据；central directory 是重新写的，所以工具不报错，Android 也能装，但哈希、大小和“包里到底有什么”都和源码对不上。
- 处理：删除 `app/build/outputs/apk/<flavor>/debug/*.apk` 后重跑同一 task，得到 13,689,346 B、138 = 138 的干净包。
- 验证：出包后数一次 `python -c`（或 unzip -l）比对 local header 与 central entry 条数，再看 `aapt dump badging` 与 `apksigner verify`。**local header 数 ≠ central entry 数就重打包，不要直接发布。**
- 副作用：胖包一旦进了站点、Release 或镜像，清单 SHA-256 会记录一个无法从源码复现的哈希，后续同名重建必然与已发布字节不一致，而发布规则禁止覆盖已分发安装包。

## 4. AI 生成 vs 人工修改边界

### 4.1 AI 生成的部分

- 按现有会话记录，`app/` 下的 Kotlin 源码、Gradle 配置、Manifest、测试、Compose UI、协议解析、持久化和本文件均由 AI 在本项目内编写（第三方依赖、公开数据与参考资料除外）。
- 本地仓库现已初始化（`main` 基线 `19ee6cc`），但版本晋升与更新检查等改动尚未提交，公开仓库只含发布快照；因此仍没有完整 `git blame`/提交历史可证明逐行归属。以上是会话记录层面的判断，不是法律意义上的著作权归属。
- AI 生成的代码已经过 JVM 单元测试和本地构建，但没有经过完整的人工代码审查，也没有完整真机回归。

### 4.2 人工输入与人工修改

- 用户负责：产品定位、真实卡片测试、真机截图/录屏、验收结论、UI/文案反馈，以及提供参考 APK/PDF/公开数据。
- 已知的用户反馈包括：通行证读取失败与性别文案、银行卡无交易记录、交联卡缺少换乘/免费/清晨信息、首页轮播应取消、需要设置/夜间模式/关于/检查更新。
- 没有发现用户直接编辑 Kotlin 源码的证据；如果接手后发现某段代码风格/注释与 AI 不一致，先当作人工修改对待，查清意图前不要重写。
- 用户明确要求“只认最终文件”：交付必须是真实可安装 APK/真实演示，不接受只给代码或口头结论。

### 4.3 尚未经过完整生产验证的文件/路径

- `DolLogs.kt` / `EmvReader.kt` 的 PBOC 日志修复：只有合成 APDU 测试，**没有真实银行卡复验**。
- `TUnionReader.kt` / `TransitParsing.kt`：真实 T-Union 卡的城市/线路/合并覆盖不完整；换乘/免费/清晨标记是推断，**没有用真实记录校准**。
- `CityUnionReader.kt`：近期没有真机复验记录，城市数据依赖 `transit` 资源。
- `EmrtdReader.kt` 的 BAC/安全报文：有 ICAO 向量和测试，真机通行证曾读通，但 1.3.2 后没有再次复验。
- `SavedCardStore.kt` / `HistoryStore.kt`：没有旧版本 JSON 迁移测试；新增字段前必须补。1.5.0 预览系列没有改历史/卡包 JSON schema；preview2/preview3 只扩充 BIN 资源与展示字段，不新增持久化字段。
- `Theme.kt` / `MainActivity.kt`：浅色/深色/跟随系统已在模拟器验证；没有覆盖所有厂商系统栏、手势导航和系统强制深色（force dark）行为。
- `SettingsScreen.kt` / `AboutScreen.kt` / `InfoScreens.kt`：新布局只在 720×1280 模拟器上验证浅色/深色；没有真机 DPI、大字体、横屏、厂商 ROM 验证。“自动保存读卡历史”只在模拟器里验证了开关与持久化，**没有真实卡片验证关闭后的读卡路径**；清空历史用过临时 JSON 历史，确认框与清空文件已验证。
- `ReaderViewModel.kt` 的 `autoSaveHistory`：没有 JVM 测试（`SettingsStore` 依赖 Android `SharedPreferences`），只能靠 UI 回归。
- 预览包构建：`preview` flavor 使用 debug 签名，和正式包包名不同；没有在真机同时安装两包后的 NFC 读卡对比。
- `TransactionFlags.kt`：推断规则有 7 个单元测试，但阈值（90 分钟、05:00–06:59、22:00）是临时值，没有城市政策依据。
- `DiagnosticExport.kt`：脱敏有 2 个单元测试；真实银行卡/证件导出后的敏感字段覆盖仍需抽查。
- 交通联合 + 银联双应用：只有合成 APDU 测试，**没有真实双应用卡复验**；合并视图、银行卡号展示和 22 秒总预算在真卡上的表现未知。
- 交通联合 + 城市一卡通双通道：只有 `FakeCardTransport` 分层响应的合成测试，**没有真实双标卡复验**；副应用信息合并、TU/CU 徽标和诊断导出通道字段都未在真机确认。
- `BankBins.kt` / `GlobalBankBins.kt` / `assets/data/bank_bins.tsv`：发卡行/卡种底表来自 npm `bankcard` 3.1.9（MIT），部分国际卡组织号段与港澳台号段来自 `card-bin-db`、`banks-db`、`amosnothing/card_bin` 公开整理和银行公告；东莞银行（国际）的 `54346440` / `62245442` 来自卡圈公开报告。预览版与开发版另有 163 家银行产品名与卡等级、131,926 条全球 6 位 BIN（精选表优先），正式版只有三家银行 294 行产品名、无全球表。数据可能过期、缺行或误标。只有合成卡测试和已知 BIN 的离线查询测试，**没有任何真实银行卡复验**；境内发行的 Visa/万事达/AMEX/JCB、港卡 BIN、全量产品名与全球 BIN 都未逐张核对，仍可能落入“未收录”分支或匹配错误。
- `TMoneyReader.kt` / `SuicaReader.kt` / `EZLinkReader.kt`：只有合成帧测试；**没有真实 T-money、Suica、EZ-Link/NETS FlashPay 卡复验**。Suica 的 14 块分片依赖 NfcF 1 字节长度上限；EZ-Link 的记录类型与 CAN 前缀可能随卡版变化，`[24..25]` 失效 / `[26..27]` 生效的偏移未经真卡核验（目前靠“失效早于生效就不显示”的保护兜底）；T-money 的 `B0` 标签布局可能因卡版不同。
- `OctopusReader.kt`：只读余额服务 `0x0117`；offset 默认 500，`raw < 500` 回退 350，**不再按扫描时间选择**。`SYSTEM_CODE = 0x8008` 仅用于展示/日志/应用 AID，真实选卡由 Android `NfcF` 完成，不要把它当成射频参数去改传输层。交易记录在加密专用服务，当前无密钥路径，**不要把它当“遗漏功能”**。真实八达通未验；卡内无可读发行日期，`raw >= 500` 的旧卡仍可能低 HK$15.00。澳门通目前只有 PBOC/ISO-DEP 版，MIFARE 版未实现。
- `UpdateChecker.kt` / 设置页“检查更新”：已接官网、GitHub 与镜像站三路 HTTPS 清单，按渠道比较 versionCode；GitHub raw 与镜像站已实网验证成功路径，官网仍待 DNS。模拟器验证过“全部失败”的 UI，但三路混合失败的真机 UI 尚未逐组合验收。清单 SHA-256 只做格式校验，应用不会下载或校验 APK 本身。
- 所有“读卡成功”的结论都必须以用户真机为准；模拟器/演示卡不算。

### 4.4 看起来可以优化、但请不要擅自改的部分

- 不要扩大 `INTERNET` 的用途：它只允许用于用户手动触发的版本清单 GET 与开发版手机桥接（D1、D33）。不要加后台自动检查、应用内下载、统计上报，也不要把卡片数据/APDU/设备标识放进请求。见附录 A.3。
- 不要删 `DolLogs.kt` 的纯 SFI、FCI 优先、45 字节回退分支；它们是为真实 PBOC 卡加的，不是冗余。
- 不要把 `EmrtdMrz.kt` 的 CN_CARD 性别改回“未注明”；字段确实不存在。
- 不要放宽 `HistoryStore` 的脱敏/去除原始 APDU；不要把证件自动写进历史。
- 不要把 `enableReaderMode` 换成前台分发“简化代码”；会破坏贴卡即读和 NFC 状态联动。
- 不要在屏幕里重新写死 `Color(0xFF...)`；新颜色必须进 `AppPalette` 两套 palette。`Ink`/`Pine` 等 getter 只能在 `@Composable` 中使用。
- 不要把交通工具图标再换回文字/emoji；`TransportIcons` 是用户明确要求的矢量图标。
- 不要把 `TransactionFlag` 的推断标记当成城市优惠结论，也不要据此计算折扣金额；要改阈值先拿真实记录和 TripReader 同卡对照。
- 不要把实验协议的回退判断改回“报告里是否已有交通身份”；必须用各 reader `read()` 返回的认领标记，否则一张 T-money 会被误当 EZ-Link、一张余额异常的八达通会被误当 Suica。
- 不要把八达通 `SYSTEM_CODE` 改回 `0x0880`，也不要把它塞进 `NfcF.transceive`；它是 `0x8008`，只用于展示/日志/AID。
- 不要为了“兼容”放宽 Suica 余额上限到 50,000，也不要删掉 EZ-Link 的日期自洽保护；两项都是按复核意见加的。
- 不要为了“诊断方便”移除 `DiagnosticExport` 的脱敏和提醒，尤其不要导出完整 PAN。
- 不要把交通+银行双应用的“银行卡号（脱敏）”字段重新过滤掉；它只会在合并视图里出现，主卡号仍是交通应用序列号。
- 不要把双通道 TU/CU 徽标改成常显；只有一份报告里存在一种以上交通通道时才显示，否则单通道卡会满屏“TU”噪音。
- 不要在合并交通身份时丢掉 `ReadSession.transitIdentities` 的副应用信息；城市、序列号、有效期就靠它补全。
- 不要清理 `.tmp/tripreader`（约 155 MB 的反编译证据）；`.tmp` 里可能还有用户测试数据，清理前先确认。
- 不要把 `SettingsScreen` 的三段结构重新合并成“外观 + 两个入口”；用户明确要求设置更完整、关于更简单。
- 不要把 `SupportScreen` / `PrivacyScreen` 的说明删掉或重新塞回 `AboutScreen`；隐私、标准和许可需要保留，但不应占据“关于”首屏。
- 不要删除“自动保存读卡历史”开关或把它默认改成关闭；关闭时必须仍允许结果页手动保存到卡包。
- 不要把 `preview` flavor 的 `applicationId` 改回 `com.superreader.app`；预览版必须与正式版并存，数据隔离。转正式版时提升 `official` 版本号，而不是复用预览包名。
- 不要删除 `bank_bins_LICENSE.txt` 或“隐私与数据”里的 bankcard / card_bin / 发卡行公告署名；MIT 要求保留版权与许可声明，`card_bin` 没有明确许可证，必须保留来源与可移除声明。不要改成在线 BIN 查询（会外发卡号前缀；`INTERNET` 仅限手动更新检查与开发版桥接），也不要把 BIN 结果当权威结论；它是静态离线库，仅供参照。东莞银行（国际）两条号段是社区报告，LICENSE 第 6 节已注明低置信度；没有真实卡复验前，不要为单张卡猜造或手改 BIN 数据。
- 不要把 `bank_products.tsv`、`bank_bins_global.tsv` 或 `bank_bins_global_meta.tsv` 从 `app/src/experimental/assets/` 挪进 `main`；只有 `preview` 与 `dev` 的 `sourceSets` 引用该目录，挪进 `main` 会让正式版也带上全量产品名或全球表并显著增大包体。也不要让全球表覆盖精选表结果，或把全球表的 6 位匹配改成 4–5 位模糊匹配。
- 不要覆盖 `dist/` 里已有的 1.1.0–1.3.2 APK 和 1.4.0/1.5.0 包；新版本用新文件名，保留回滚能力。
- 不要执行未授权的 git 操作：本地仓库已存在，公开仓库 `ZSOF-Rui/SuperReader` 已发布；未经用户明确要求，不要提交当前未跟踪改动、不要推送完整源码、不要创建新 Release 或修改 Pages/DNS 设置。
- 不要把 debug APK 称为正式版；签名和 debuggable 状态见 P9。
- 不要在没有真机结论时写“已修复/已验证”；只能说“代码与单元测试通过，待真机复验”。

## 5. 接手后前三个安全动作（改代码之前）

### 动作 1：复现基线构建与测试

```bash
export JAVA_HOME=<PROJECT_ROOT>/.tools/jdk17
export GRADLE_USER_HOME=<PROJECT_ROOT>/.gradle-home
cd <PROJECT_ROOT>
.tools/gradle-8.9/bin/gradle testDevDebugUnitTest testOfficialDebugUnitTest testPreviewDebugUnitTest --offline --rerun-tasks -q
.tools/gradle-8.9/bin/gradle assembleOfficialDebug assemblePreviewDebug assembleDevDebug --offline -q
```

预期：退出码 0；三个 flavor 各 222 个测试、30 个测试类、0 失败/0 错误（`UpdateCheckerTest` 直接读取实际 `site/data/releases.json` 与 `dist/qsite/data/releases.json` 校验发布一致性）。生成 `app/build/outputs/apk/official/debug/app-official-debug.apk`（`com.superreader.app` 1.7.2/17）、`app/build/outputs/apk/preview/debug/app-preview-debug.apk`（`com.superreader.app.preview` 1.8.0-preview7/31）和 `app/build/outputs/apk/dev/debug/app-dev-debug.apk`（`com.superreader.app.dev` 1.9.0-dev7/33）。如果测试数变化，先查是不是有人加了/删了测试，不要直接改断言。再用 `aapt dump badging` / `dump permissions` 确认三个包的 applicationId、versionCode/versionName；三个 flavor 现在都应只有 `NFC` + `INTERNET` 与各自包名的 AndroidX 动态接收器权限，`INTERNET` 是手动更新检查所需，不是“读卡联网”。

### 动作 2：模拟器走一遍核心用户路径

启动 AVD（无 NFC，仅 UI）：

```bash
export ANDROID_AVD_HOME=<PROJECT_ROOT>/.tools/avd
.tools/android-sdk/emulator/emulator.exe -avd superreader
```

Windows 下可直接运行 `scripts\start-emulator.cmd`（双击或 `cmd /c` 均可；脚本自动设置 `ANDROID_HOME`/`ANDROID_SDK_ROOT`/`ANDROID_AVD_HOME`，已实测能启动 `superreader`）。SDK/AVD 路径、给其他项目复用与排错见 `docs/emulator.md`。

安装并打开：

```bash
MSYS_NO_PATHCONV=1 .tools/android-sdk/platform-tools/adb.exe install -r app/build/outputs/apk/dev/debug/app-dev-debug.apk
MSYS_NO_PATHCONV=1 .tools/android-sdk/platform-tools/adb.exe shell am start -n com.superreader.app.dev/com.superreader.app.MainActivity
```

按顺序检查：首页（应无卡种轮播，右上角是设置齿轮）→ 设置（三段：外观 / 读卡与数据 / 支持与关于；浅色/深色/跟随系统切换；自动保存开关跨进程保持；清空历史有确认框。预览版与开发版的“外观”还应有配色行，可选松岚/墨檀/曜石/霁青，说明文字为“四套配色都支持浅色、深色与跟随系统；主题只改变颜色，不改字体、圆角与页面结构。”）→ 支持的卡片与限制（三个 flavor 都应显示八达通/澳门通/悠游卡/T-money/Suica/EZ-Link 六行与“实验协议、未真卡验证”说明）→ 支持与隐私（原“支持的卡片与限制”和“隐私与数据”已合并为一个入口；应看到 `INTERNET` 仅用于手动检查更新与开发版桥接、不上传卡片数据的说明，以及 bankcard、card_bin、全球 BIN 和发卡行公告署名）→ 检查更新（会并发请求官网、GitHub 与镜像站；官网不可达时应显示官网失败、GitHub/镜像成功，而不是“已是最新”）→ 关于卡阅（开发版版本 1.9.0-dev7 (33)、预览版 1.8.0-preview7 (31)、正式版 1.7.2 (17)；开发版有开发版角标，协议标签含 OP/MP/EC/TM/SU/EL）→ 返回首页 → 演示交通卡 → 结果页（交易行是矢量交通工具图标）→ 导出诊断文本（SAF，保存到 Downloads，确认卡号与应用序列号已脱敏）→ 保存到本机 → 历史 → 卡包 → 返回。再来一遍银行卡演示，应看到标题“中国银行 · 长城跨境通（VISA） · 金卡”，卡片信息含“卡种（BIN）/卡产品名/卡等级/卡 BIN”。自定义名称在模拟器里无法走真实保存：演示卡 `report.demo = true` 不显示保存按钮，模拟器也没有 NFC；只能注入 `files/saved_cards.json` 合成条目检查“主标题保存名 + 副标题原卡片名”的渲染，且必须在材料中标明是注入数据。保存、重命名与重启持久化按附录 A.5 在真机验收。证件页在预览版与开发版检查六个类型按钮应显示官方全称“港澳居民来往内地通行证（回乡证）”“台湾居民来往大陆通行证（台胞证）”，号码占位应为“机读区中的号码，如 E12345678”；正式版只有四种证件。截图保存到 `.tmp`。演示数据不触发换乘，“推断”标记可能不出现，这是预期；不要为了截图把假地铁数据留在生产代码里。这一步只证明 UI 没回归，不证明读卡。若要检查全球 BIN 展示，用演示卡无法覆盖，必须真实银行卡命中精选表之外的号段；不要为了截图伪造“全球 BIN”字段。

### 动作 3：真机/真实卡片前置验证，再决定是否改解析器

把 `site/downloads/SuperReader-1.7.1.apk`、`site/downloads/SuperReader-1.8.0-preview3.apk` 与 `app/build/outputs/apk/dev/debug/app-dev-debug.apk`（或 `dist/SuperReader-1.9.0-dev3.apk`，两者同一文件）装到用户的 NFC 真机（三者都是 debug 签名，包名不同，可并存且数据不互通；需要对照旧版时可另装 `dist/SuperReader-1.7.0-preview3.apk`）。六张实验卡优先在预览版与开发版验证，正式版至少抽验一张；银行卡产品名、卡等级与全球 BIN 在预览版与开发版验证。请用户完成以下事项：

1. **PBOC 银行卡**：确认交易记录是否出现；同时核对结果页的**标题、发卡行、卡种与 `卡 BIN`** 是否和卡面一致（BIN 为离线推断）。**标题规则：有产品名时为“发卡行 · 卡产品名 · 卡等级”，有产品名但无等级时只拼两段，无产品名时回退“发卡行 · 卡种”，电子现金仍为“发卡行 · 电子现金”。** 用户报告的 621790 中国银行卡在离线表中产品名为 `借记IC联名卡`、等级为空，预期标题是“中国银行 · 借记IC联名卡”且没有 `卡等级` 字段；这是数据缺口，不是 bug，不要为了截图补造等级。**优先测试一张境内发行的 Visa/万事达/AMEX 单标卡、一张普通银联卡，以及一张精选表未收录的境外或地方银行信用卡**；如果标题仍是“银联借记卡/Visa 银行卡”或显示“离线库未收录该卡号段”，记录卡片品牌、发卡行、卡号前 6–10 位和卡面名称。**预览版与开发版应显示全量银行的产品名，正式版仍只在中行/建行/工行显示；请分别核对标题与卡面是否一致。** 境外卡若只有 6 位命中全球表，应出现“（全球 BIN 推断）”“BIN 来源 = 全球公开库（预览/开发）”，并可能用 `BIN 发卡地` 兜底国家。如果交易记录仍为空，记录卡片类型、应用 AID、`9F36/9F13`、原始 APDU 和告警。不要在没有复验前继续改 `DolLogs`。
2. **交联卡普通行程**：确认交易行图标、余额、时间正确；用结果页“导出”生成诊断文本（已脱敏），发给开发者。不要直接发完整 PAN。
3. **交联卡换乘/免费/清晨**：找一次有换乘优惠或免费换乘的行程，记录交易前后余额、时间、终端、0x18/0x1E 原始记录，并附 TripReader 对同一张卡同一批交易的截图。只有这些真实记录才能把推断标记校准成城市规则；没有它们，只能保留“推断”。
4. **八达通（实验功能）**：核对 HKD 余额与八达通 App/闸机显示；本版没有交易记录，不要按“缺失”处理。失败时记录 IDm、告警、原始 FeliCa 帧与卡面类型。
5. **澳门通（实验功能）**：核对卡号、有效期、MOP 余额（已扣 MOP 10 备用金）与交易条数；确认是否需要 AMTJAVACARD 回退。失败时记录 AID 选择顺序、原始 APDU 与告警。
6. **悠游卡（实验功能）**：核对余额（整 TWD）与最近 4 条左右记录的时间/金额；本版只用公开默认 Key A，认证失败属预期，不要尝试密钥破解或写卡。失败时记录 UID、可读扇区、告警与原始块。
7. **T-money（实验功能）**：核对韩元余额与最近几条乘车/充值记录；记录 AID、余额响应、SFI 4 原始记录与 purse info `B0` 字段。失败时记录 AID 选择顺序、原始 APDU 与告警。
8. **Suica（实验功能）**：核对日元余额与最近记录（日期、线路/站点、票价）；本版按 14 块分片读历史。失败时记录 IDm、属性块/历史块原始帧与告警，不要按八达通余额结果误判。
9. **EZ-Link / NETS FlashPay（实验功能）**：核对 SGD 余额、CAN 前缀、有效期与最近记录；记录 purse 原始数据和历史记录类型。失败时记录选文件结果、原始 APDU 与告警。
10. **香港与境内外币卡 BIN（已补正数据，待真卡）**：东莞银行（国际）`543464` 万事达借记卡、`62245442` 银联借记卡；中信银行（国际）`546099` 万事达借记卡；中信 `377138`、广发 `370330`/`374819`、平安 `370129` 美国运通借记卡；另按公开国际借记卡资料补正工行/邮储/平安/兴业等号段。**发卡行与卡种只在读到卡号后生效**；若结果页仍是 0 个支付应用，说明 PPSE/AID 阶段就没通，BIN 表无法补救（preview3 已把 Maestro AID `A0000000043060` 加入空应用与纯银联卡探测列表）。真卡失败时从结果页导出诊断文本，记录卡面发卡行、卡号前 6–10 位与原始 APDU，不要现场猜号段。

另外请在真机上确认：设置页三段在小屏/大字体下不截断；关闭“自动保存读卡历史”后读一张真实卡，历史不新增、结果页仍可手动保存；再打开开关，下一张卡能正常写入历史。

注意：三个 flavor 都包含的八达通/澳门通/悠游卡/T-money/Suica/EZ-Link **均未在真实卡片上验证**；八达通没有交易记录（加密专用服务）。悠游卡只尝试公开默认密钥，读不到是预期结果之一。东莞银行（国际）`543464`/`62245442`、中信银行（国际）`546099` 与中信/广发/平安美国运通 BIN 均来自卡圈公开报告、公开 BIN 查询或公开借记卡资料，**没有银行官方或真实卡确认**。换乘/免费/清晨标记只是基于时间、金额和连续不同交通工具的推断，**尚未在真实卡上验证**。BIN 卡种同样只是离线数据推断，**没有逐张真实卡对照**。同卡号多应用合并（中信 Amex 曾出现“储蓄卡/借记卡”两条）只有合成测试，需真卡确认。不要向用户宣称“已支持某城市换乘优惠”“月度累计优惠已实现”“六张卡已适配完成”“东莞银行（国际）/信银国际 BIN 已官方确认”或“543464 已修复”。

如果用户暂时不能测，就把相关项标为“未验证”，只做只读代码审计，不要声称修复完成。

## 6. 官网、发布工作流与跨平台可行性（2026-10-31）

### 6.1 站点是什么

`site/` 是纯静态、无外部字体/脚本/CDN/统计的站点，使用相对路径，可直接放在 GitHub Pages 项目子路径。页面展示品牌、功能、支持卡片、正式版与预览版下载、开发进展；主站已移除 Windows/iOS/Web 跨平台区与相关入口。关键文件：

- `site/index.html`、`site/assets/styles.css`、`site/assets/ui.js`、`site/assets/app.js`、`site/assets/logo.svg`、`site/assets/og.png`、`site/CNAME`（`superreader.828696.xyz`）
- `site/lab/web-nfc.html`（NDEF 只读实验页，未列入导航）、`site/assets/lab.css`、`site/assets/lab.js`
- `site/data/releases.json`：`stable` 指向 1.7.1 (16)，`preview` 指向 1.8.0-preview3 (27)，预览渠道标记 `experimental: true` 且使用独立包名 `com.superreader.app.preview`
- `site/downloads/SuperReader-1.7.1.apk`（11,839,137 B，SHA-256 `9b25e037360a8f0258901302e37c5b12db00861252324aa4b7b94018ca436269`）、`SuperReader-1.8.0-preview3.apk`（13,508,918 B，SHA-256 `211e1fe26f2845a23f87466b2a69829cf1d7fc38e31f5bf2b0f8a355eb26d604`）、历史包 1.7.0、1.8.0-preview2、1.8.0-preview1、1.6.1、1.7.0-preview3、1.7.0-preview2、1.6.0、1.7.0-preview1、1.5.0 与 1.6.0-preview1，以及 Windows ZIP；开发包不上站
- `scripts/check-site.mjs`：扫描 `site/**/*.html`（含 lab），按页面目录解析链接，拒绝绝对路径/越界/缺失资源/第三方脚本样式；校验清单字段、APK 存在性/大小/ZIP 头/SHA-256，并要求恰好存在 `stable` 与 `preview` 两个渠道

站点保留滚动进度条、IntersectionObserver 进场动效、导航下划线/移动菜单过渡、英雄区与悬浮标签微动效，并尊重 `prefers-reduced-motion`。预览下载面板明确写出独立包名、测试签名、六张实验卡未真卡验证等边界。Web NFC 实验页需要 HTTPS/localhost 与 Android Chrome，桌面会显示“Web NFC API 不可用”。

“检查更新”的真实边界：Android 应用有三个 flavor 的 `INTERNET`，只在用户点击时并发 GET 官网、GitHub 与镜像站的 `releases.json`，不自动检查、不上传；站点表单仍要求用户选择渠道并输入当前 `versionCode`，浏览器读取 `releases.json` 后与对应渠道的 `latest.versionCode` 比较，`localStorage` 只保存最近输入的 versionCode 与渠道。官网域名已解析到 Cloudflare（104.21.30.65 / 172.67.172.53）；本机直连 DNS 失败，经 `127.0.0.1:7890` 代理访问官网、GitHub raw 与镜像站均成功，2026-11-01 已实网复核三处清单与两个 APK 哈希一致。GitHub raw 在部分网络仍可能被阻断，镜像站作为回退。

### 6.2 发布一条新版本

1. 构建目标 flavor 的 debug APK：`official` 发到 `stable`，`preview` 发到 `preview`；`dev` 不上站。复制到 `site/downloads/`，使用带版本号的新文件名，不覆盖旧包。
2. 计算 `stat -c '%s'` 与 `sha256sum`；把对应渠道的旧 `latest` 移入该渠道 `history`，写入新 `versionName`、递增的 `versionCode`、`releasedAt`、`file`、`sizeBytes`、`sha256`、`notes`。预览渠道保持 `experimental: true` 与独立包名，并写明未真卡验证的范围。
3. 运行 `node scripts/check-site.mjs` 与 `testOfficialDebugUnitTest testPreviewDebugUnitTest testDevDebugUnitTest`；`UpdateCheckerTest` 会直接读取清单并核对版本/大小，过不了就不要发布。
4. 同步公开仓库 `ZSOF-Rui/SuperReader` 的 `site/`、相关文档与安装包；正式版另传 GitHub Release（APK + `SHA256SUMS`）。`pages.yml` 会再次运行站点检查并部署 `site/`。
5. 把同一份 `releases.json` 与最新两个 APK 同步到 `dist/qsite/`，删除镜像中不再引用的旧包，运行 `node scripts/check-qsite.mjs`，再用同一 Qoder Site 重新发布并抽查远端清单/APK 哈希。

`release.yml` 在推送 `v*` 标签时会构建并测试三个 flavor，但**只把 official 包**放进 GitHub Release（`release/SuperReader-<正式版本>.apk` + `SHA256SUMS`）；它**不会自动改 `releases.json`，也不会把 APK 复制进 `site/downloads/`**。不要把工作流当成自动发布站点的机制。

### 6.3 GitHub 工作流现状

- `ci.yml`：push/PR 时跑三 flavor 单元测试、构建三个 debug APK、用 `aapt` 确认 `NFC` 与 `INTERNET` 存在并拒绝存储/通讯录/定位权限，并跑站点检查。三个 flavor 都因手动更新检查声明 `INTERNET`；开发包只作为 CI 产物，不进入站点；预览包需人工复制进 `site/downloads/` 并写入 `preview` 渠道。
- `pages.yml`：`site/**` 变更或手动触发；先跑站点检查，再走 `configure-pages` / `upload-pages-artifact` / `deploy-pages`，部署根目录为 `site`。
- `release.yml`：标签 `v*` 或手动触发；构建、测试、权限检查、按 `app/build.gradle` 提取正式版 versionName 重命名，创建/更新 Release。产物为 **debug / 测试签名**，不是商店签名。
- 签名延续：GitHub 临时 runner 不保证保留同一把 debug keystore；依赖 runner 自带的 debug 签名时，新包可能无法覆盖旧包。`ci.yml` / `release.yml` 支持仓库 secret `ANDROID_DEBUG_KEYSTORE_BASE64` 把固定 debug keystore 还原到 `~/.android/debug.keystore`；**推送 `v*` 标签时该 secret 为必填**，缺失会直接失败，`ci.yml` 缺失只告警。生成与设置方法见 `site/README.md`；不要提交 keystore/base64。
- 仓库已生成 Gradle Wrapper 8.9，但工作流仍用 `gradle/actions/setup-gradle@v4` 固定 Gradle 8.9；JDK 17、Android SDK 35 / build-tools 35。
- 托管现状：**公开仓库** `ZSOF-Rui/SuperReader` 使用精简的 `site-check.yml` + `pages.yml`，两次运行均成功，Pages Source 为 GitHub Actions，自定义域名已写入仓库设置；完整源码仓库的 `ci.yml` / `release.yml` / 原 `pages.yml` 尚未推送运行。`site/README.md` 有本地预览、清单流程与限制说明。

**状态**：公开仓库的站点检查与 Pages 部署已实际成功（历史 run `41199632585`、`41199775478`），最新发布提交为 `e005814`（发布 1.7.2 与 1.8.0-preview7；此前 `3ed7cc8` 发布 1.7.1 与 1.8.0-preview3），Release 已建 `v1.7.2`（latest）与 `v1.8.0-preview7`（prerelease）；**自定义域名 DNS 已解析到 Cloudflare（172.67.172.53 / 104.21.30.65）**，默认地址会 301 到该域名。镜像站已发布并公开，2026-11-02 经 GitHub raw 复核 1.7.2 / preview7 清单字节与两个 APK 哈希一致；本机 Cloudflare 直连被重置，真机网络待确认。完整源码仓库的 CI/Release 工作流仍只做过本地 YAML 与 `version_name` 提取验证，**没有在 GitHub Actions 上运行**。

### 6.4 iOS / Windows / Web 交付状态

详见 `docs/platform-feasibility.md`（含官方来源、逐卡矩阵、PoC 顺序、Web NFC 边界、风险与工作量粗估）：

- Windows（已有可运行切片）：`windows/` 是 Java 17 + Swing + `javax.smartcardio` 的 PC/SC 只读读卡器，支持终端选择、ATR、PPSE/AFL/EMV 公开数据、原始 APDU 控制台与 CLI。1.1.0-preview2 / dev1 已统一 Android 正式版视觉（品牌标、松绿/琥珀配色、自绘 `PillButton`、中文字体对话框）；产物 `dist/windows/SuperReader-Windows-1.1.0-preview2.zip`（SHA-256 `78e9265e…`）与 `SuperReader-Windows-1.1.0-dev1.zip`（SHA-256 `f0df6d32…`），各自附独立 JAR。dev1 增加“手机读卡”桥接：通过局域网 GET 拉取 Android dev 的脱敏诊断结果，不转发 APDU。本机验证了构建、`--selftest` 26/26、无读卡器错误路径、150% DPI 截图与桥接对话框渲染；**没有 PC/SC 读卡器、没有真卡验证、没有代码签名**。
- Web（NDEF 实验）：`site/lab/web-nfc.html` 与 `assets/lab.js` 只在 Android Chrome、安全上下文、页面前台时调用 `NDEFReader.scan()`，解码 text / url / mime / smart-poster / unknown，最多保留 6 条消息；不写标签、不上传。桌面浏览器会显示 API 不可用并禁用扫描；已用模拟 NDEF 记录验证 5 类渲染，**没有真实 NDEF 标签与 Android Chrome 实测**。Web NFC 不暴露 ISO 7816 APDU，也不支持 FeliCa / MIFARE Classic，因此完整交通卡/银行卡/护照网页版不可行。
- iOS（只有源码脚手架）：`ios/` 是 SwiftUI + CoreNFC 工程，`NFCTagReaderSession(.iso14443)` 只选护照 AID `A0000002471001`，读取 EF.COM 公共目录（LDS/Unicode 版本与数据组列表），不做 BAC/PACE、不读个人数据；iOS 16+，需要 `com.apple.developer.nfc.readersession.formats = TAG` entitlement 与 Info.plist AID 声明。当前机器**没有 macOS/Xcode，未编译、未签名、无 IPA、未真机测试**。CoreNFC **不能**访问支付类 AID，银行卡不可行；**不支持** MIFARE Classic，悠游卡不可行；FeliCa 取决于授权与 60 秒前台会话限制。上架流程与替代方案见 `ios/APP-STORE.md`。
- 不要写成“已支持 iOS/Windows/Web 全卡种”；Windows 只验证了构建与 UI，Web 只验证了模拟记录，iOS 连编译都未验证。

### 6.5 不要做的事

- 不要扩大 `INTERNET` 的用途：只允许用户手动触发的官网/GitHub 版本清单 GET（D1、D33），不要做后台自动检查、遥测或卡片数据上传；`INTERNET` 本身是产品需求，不是漏洞，但任何新用途都要单独审查。
- 不要把站点做成需要后端、数据库或第三方统计的服务；当前没有后端。
- 不要覆盖 `site/downloads/` 或 `dist/` 的旧 APK；新版本新文件名，保留回滚。
- 不要把 debug 签名包描述成正式包，也不要把六张实验卡写成“已适配完成”。
- 不要在用户未明确要求时提交、推送、部署或创建新的 Release；公开仓库与 Pages 已存在，改动发布快照要同时更新清单、安装包和哈希。
- 站点内不要加入外部字体、CDN、埋点或自动上传；`check-site.mjs` 会拒绝第三方脚本/样式。
- 不要提交 `~/.android/debug.keystore`、`*.jks` 或 `ANDROID_DEBUG_KEYSTORE_BASE64` 的内容；它只是测试签名密钥，泄露后需更换，而更换会导致已安装用户无法覆盖升级。

## 附录 A：未完成需求、逆向证据与建议路径

### A.1 用户最新需求清单

| 需求 | 当前状态 | 备注 |
| --- | --- | --- |
| 交联卡显示换乘优惠、换乘免费、清晨用卡等 | 四个 flavor：推断标记 | 换乘/免费换乘/异地用卡/清晨/夜间；同交通方式也可判换乘（终端号或线路/站点区分），异地按发卡城市与乘车城市比较并覆盖出租/小额消费；没有城市折扣与月度累计；见 D13、D55、D56、N4 |
| 常州交通卡适配 | 地铁：代码/测试完成；公交：无站点数据 | 新增 `3040,terminal,5,8` 终端取位，常州地铁 1/2 号线 46 个站点可查；上游与本地都没有常州公交站点表，公交卡只能显示终端/编码，不猜线路名；未真卡验收；见 D55 |
| 交易记录用公交/地铁等交通工具图标，不用文字 | 已完成 | `TransportIcons.kt` 用 `ImageVector`；模拟器截图验证 |
| 取消首页卡种轮播 | 已完成 | `HomeScreen.kt` 已删轮播 |
| 增加设置 | 已完成（1.5.0 预览重构） | 首页齿轮入口；设置分“外观 / 读卡与数据 / 支持与关于”；新增自动保存历史开关与清空历史；见 D19 |
| 设置更完整、关于更简单 | 已完成（模拟器验证） | 关于页只保留品牌/版本/原则/协议标签；标准、限制、隐私、数据来源拆到设置子页；真机 DPI 未验；见 D19 |
| 夜间模式 + 跟随系统 | 已完成 | `AppPalette` + `ThemeMode`；模拟器验证 |
| 关于 + 检查更新 | 已完成（三路联网，GitHub/镜像成功路径已实网验证） | 关于页精简；检查更新在用户点击时并发查询官网、GitHub 与镜像站清单，按渠道比较 versionCode；预览版关于与正式版同为四项；见 D33、D34 |
| 预览版包名/版本与正式版独立 | 已完成 | `preview` flavor：`com.superreader.app.preview` 1.8.0-preview7 (31)，线上已更新为 preview7；正式版 `com.superreader.app` 1.7.2 (17)，线上已更新为 1.7.2；开发版 `com.superreader.app.dev` 1.9.0-dev7 (33)，仍只在本地；三者可同时安装、数据隔离；见 D20、D33、D34、D36、D37、D39、D40、D44、D45、D46、D47 |
| 银行卡标题展示产品名与等级 | 已完成代码、测试与模拟器演示；未真卡验证 | 有 BIN 时标题为“发卡行 · 卡产品名 · 卡等级”，无等级只拼两段，无产品名回退“发卡行 · 卡种”；字段新增“卡产品名/卡等级”；621790 离线表无等级，不能补造；见 D39、AI_HANDOFF |
| 三版本自定义卡名称 | 已完成代码、测试与模拟器渲染验证；未真机验证 | 结果页主标题显示保存名、副标题显示原卡片名；卡包重命名当前卡即时同步；名称 trim 后最多 40 字；演示数据不可保存；见 D40、AI_HANDOFF |
| 诊断导出 | 已完成 | SAF 文本；卡号类字段脱敏；原始 APDU 保留并提示风险；交易行带 TU/CU 通道 |
| 银联 + 交通联合双应用卡 | 已完成（合成卡测试） | 合并为“双应用”视图；协议取并集；银行卡号脱敏追加；真卡未复验；见 D16 |
| 交通联合 + 城市一卡通双通道卡 | 已完成（合成卡测试） | 两份交通身份合并；交易行 TU/CU 徽标；副应用信息追加；真卡未复验；见 D17 |
| 通过 IIN/BIN 识别发卡行与银行卡种 | 已完成（离线库 + 合成测试） | 精选库 7,149 条记录、6,298 个号段；4–10 位最长前缀匹配；展示发卡行/卡种/BIN 字段；真卡未复验；见 D18 |
| 全球 BIN 兜底（预览版/开发版） | 已完成代码与构建，未真卡验证 | 131,926 个 6 位 BIN、56,652 条发行方元数据；精选表优先；排除中国内地/港澳台；展示卡等级/卡组织/发卡地/来源；正式版不包含；见 D32、D33 |
| 境内发行的外币卡匹配银行 | 已完成（数据扩充 + 合成测试） | 保留 Visa/万事达/AMEX/JCB 号段；预览版与开发版产品名覆盖 163 家银行，正式版仅中行/建行/工行；真卡未复验；见 D21、D27、D32、D33、D38 |
| 适配八达通 / 澳门通 / 悠游卡 | 三个 flavor：实验读取（未真卡验证） | 八达通只读余额；澳门通读余额与交易并支持 AMTJAVACARD 回退；悠游卡只用默认 Key A 读余额与最近记录；见 D22 |
| 适配 T-money / Suica / EZ-Link | 三个 flavor：实验读取（未真卡验证） | T-money 余额 + SFI 4 记录；Suica 余额 + 最近 20 条（14 块分片）；EZ-Link 钱包 + 历史；见 D23 |
| 全球交通卡识别（Metrodroid 目录） | 三个 flavor：代码、测试与本地构建；未真卡验收 | DESFire 21 种、FeliCa 8 种、MIFARE Classic 5 种、Ultralight 8 种；只读公开应用/文件/服务/块；MIFARE Classic 仅 4 个公开/出厂默认 Key A；不认证 DESFire/FeliCa、不暴力破解、不写卡；余额/交易解析待后续；见 D44 |
| 福师大校园卡 / SAK 0x28 双接口 CPU 卡 | 三个 flavor：代码、测试与本地构建；兼容区已真卡验证 | ISO-DEP 应用全部不可访问后，回退读取同一卡 MIFARE 兼容区公开扇区、厂商块与 MAD；无公开密钥时仍识别为双接口卡并显示 0/N 受保护；不读 CPU 应用、余额、消费、门禁权限；不猜学校名；D46 按 AN10787 修正 MAD/CRC/GPB 并校验厂商块 BCC/SAK/ATQA，official 1.7.2、preview7、dev7 均已包含；2026-11-02 真卡确认该卡 16/16 可读但 48 个数据块全 0、GPB 69h、MAD CRC 失败，CPU 侧只有空 PSE，因此只能识别为双接口卡，不能读取校园业务数据；见 D45、D46、D47 |
| 香港与境内外币卡 BIN | 已补正离线表（公开来源，未官方核验） | 东莞银行（国际）`543464` 万事达借记卡、`62245442` 银联借记卡；中信银行（国际）`546099` 万事达借记卡；中信 `377138`、广发 `370330`/`374819`、平安 `370129` 美国运通；工行/邮储/平安/兴业等借记卡号段补正；真卡未复验；见 D23、D36 |
| 同卡号多支付应用合并 | 已完成合成测试 | `CardReader.buildVariants` 按协议 + 卡号分组；中信 Amex“储蓄卡/借记卡”两条应合并；真卡未复验；见 D36 |
| 官网：正式版 + 预览版双通道 | 已发布，实网校验通过 | `releases.json` 含 `stable` 1.7.1 (16) 与 `preview` 1.8.0-preview3 (27)；`site/downloads/` 含十二个 APK 与 Windows ZIP；预览标注实验卡与两项实验证件未真卡验证、测试签名；跨平台区已移除；浏览器按所选渠道比较 versionCode；Pages 已部署，2026-11-01 经代理访问官网、GitHub raw 与镜像站，1.7.1 / preview3 清单与 APK 哈希一致；见 D29、D33、D34、D37、D39、D40、第 6 节 |
| Qoder 镜像第三更新源 | 已发布并公开 | `https://superreader-update-ch09cuq83vg.qoder.website/`；产物 `dist/qsite/` 不提交公开仓库；1.7.2 / preview7 清单与 APK 已发布并复核；见 D34、D39、D40、D48 |
| 预览/开发版卡产品名 | 已完成代码与构建，未真卡验证 | 预览版与开发版 1,215 行/163 家银行，含 50 行卡等级；正式版 294 行/三家、26 行等级；见 D27、D32、D33、D38 |
| GitHub 托管与 CI / Pages / Release | 公开仓库与 Pages 已上线；主源码仓库工作流未运行 | 公开仓库 `ZSOF-Rui/SuperReader` 只含站点/文档/参考资料/安装包；最新发布提交 `e005814`（发布 1.7.2 与 1.8.0-preview7；此前 `3ed7cc8` 发布 1.7.1 与 1.8.0-preview3），site-check 与 Pages 工作流已成功；Release 已建 `v1.7.2`（latest）与 `v1.8.0-preview7`（prerelease）；完整源码仓库工作流仍未推送运行；见 D33、D34、D37、D39、D40、D48、6.3 |
| iOS / Windows 可行性 | 已交付 Windows 切片；iOS 源码脚手架 | Windows preview1 可运行但未接读卡器/未签名；iOS 未编译/未签名/无 IPA；上架与替代方案见 `ios/APP-STORE.md` 与 6.4 |
| 其他功能“你看着来” | 本批次未再加功能 | 保持只读/离线边界 |

### A.2 读卡识途逆向现状（只到“线索”层，未到“算法”层）

- 参考包：`tripreader-1.7.17-cn.apk`，包名 `com.domosekai.cardreader`，versionCode 104，versionName 1.7.17-cn，minSdk 21，targetSdk 34；权限包含 NFC、旧版写存储、INTERNET。
- 已确认的资源标签（`resources.txt`）：`FlagDawn` 清晨用卡、`FlagDiscount` 换乘优惠、`FlagMan` 月度累计优惠、`FlagNew` 新卡、`FlagNight` 夜间用卡、`FlagOff` 下车/出站、`FlagOn` 上车/进站、`FlagStart` 换乘优惠起算时间、`FlagTransfer` 换乘（不论是否享受优惠）、`FlagTravel` 异地用卡。
- 已确认的数据库列（`dexdump.txt` 中的 `new_tran_table`）：`isOn, isOff, isTransfer, isMan, isFree, isDiscount, isTravel, isNight, isDawn, isNew, isFinished, isCurrentStart, txTrip, txTrip2, txYCT, txLine, txTUType, txTUSubtype, txCarrier, txDate, txAmount, txBalance` 等。
- 未确认：这些标记的具体计算方式、时间窗、换乘匹配范围、免费/优惠的判定依据、0x18/0x1E 的哪些字节参与计算。资源标签和列名不能反推出算法。
- 工具限制：本机没有 jadx/apktool；REA MCP 不可用；外网 DNS 解析失败。已用 Android SDK 的 `aapt`、`apkanalyzer`、`dexdump` 取得包信息、资源名和字节码文本。`.tmp/tripreader/` 下有 `classes.dex`、`dexdump.txt`（145 MB）、`resources.txt`、`packages.txt`。
- 公开数据：`tripreader-data-master/` 为 CC BY 4.0；README 明确允许使用但要求署名、不担保准确性。当前“隐私与数据”页已署名。

### A.3 检查更新：已落地三路 HTTPS 方案

1. **官网 + GitHub + 镜像站三路清单（已实现，D33/D34）**：`UpdateChecker` 并发 GET 官网、GitHub raw 与 `https://superreader-update-ch09cuq83vg.qoder.website/data/releases.json`；只接受 HTTPS，8 秒连接/10 秒读取；校验 schema、渠道、包名、APK 相对路径，读取大小/SHA 字段；取 versionCode 更高者，同版本按官网 > 镜像站 > GitHub；只有更高才提示更新。三路都失败时同时显示三条错误。仅手动触发，无后台任务。
2. **站点浏览器检查（已实现）**：用户选渠道并输入当前 versionCode，浏览器读取同一份 `releases.json` 比较；`localStorage` 只保存 versionCode 与渠道。
3. **应用内下载/安装（未做）**：当前只展示新版本、下载地址与校验值，不请求 `REQUEST_INSTALL_PACKAGES`，也不静默下载 APK。
4. **自动检查（未做）**：不做启动检查、定时检查、推送或遥测；任何自动联网都要重新做隐私评估并更新 D1。

当前网络状况：`superreader.828696.xyz` 已解析到 Cloudflare（104.21.30.65 / 172.67.172.53），本机直连 DNS 失败，但经 `127.0.0.1:7890` 代理可访问；`github.com` 同样需经代理。2026-11-01 已实网复核官网、GitHub raw 与镜像站的清单及两个 APK，SHA-256 一致；真机直连网络仍待用户确认。发布新版本时必须同步 `releases.json`、`site/downloads/`、公开仓库快照与 `dist/qsite/`，并跑 `UpdateCheckerTest`、`check-site.mjs` 与 `check-qsite.mjs`。

### A.4 实现顺序与当前进度（1.7.2 + 1.8.0-preview7 + 1.9.0-dev7 + 0.1.0-lab2）

1. **交易标记模型（已完成推断版）**：`TransactionInfo.flags` 带默认值，标记在展示时重算，不改 JSON；`TransactionFlagsTest` 7 个测试。
2. **交通工具图标（已完成）**：`TransportIcons` 用 Material path 构建 `ImageVector`，没有引入 `material-icons-extended`；覆盖地铁/公交/轮渡/出租车/消费/充值/进出站。
3. **移除轮播（已完成）**：首页只保留主读卡面板与功能区。
4. **设置与主题（已完成）**：`AppPalette`、`ThemeMode`、`SettingsStore`、系统栏跟随；模拟器切换验证。1.5.0 预览系列在设置页增加自动保存历史开关与清空历史。
5. **关于/检查更新（已完成三路版，D33/D34）**：关于页精简为品牌、版本、协议标签与三条原则；标准/限制、隐私/数据来源迁到设置子页；检查更新并发查询官网、GitHub 与镜像站清单，预览版关于与正式版同为四项。
6. **诊断导出（已完成）**：SAF 文本、脱敏、风险提示；`DiagnosticExportTest` 2 个测试。
7. **双应用/双通道合并（已完成合成测试）**：交通+银行合并（D16）、交通联合+城市一卡通合并与 TU/CU 交易徽标（D17）；`CardReaderTest` 现为 13 个。
8. **银行卡 BIN 识别（已完成离线版，D18/D21 反转）**：内置精选表 `assets/data/bank_bins.tsv`（7,149 条记录、6,298 个号段、845 个多银行号段；底表 npm `bankcard` 3.1.9 MIT，国际/港澳台号段来自 `card-bin-db`、`banks-db`、`card_bin` 公开整理与银行公告）；4–10 位最长前缀匹配，重复号段按卡号长度消歧；识别发卡行与卡种，展示 `卡 BIN`、`卡种（BIN）`、`BIN 匹配`、`BIN 校验`；预览版与开发版另加产品名与全球 6 位 BIN 兜底，正式版只有三家银行产品名（见 22）；`BankBinsTest` 17 个 + `CardReaderTest` 3 个 BIN 用例。
9. **设置/关于重排（已完成模拟器验证，D19/D36）**：设置分“外观 / 读卡与数据 / 支持与关于”；新增自动保存历史开关（默认开）与带确认的清空历史；关于页精简；原“支持的卡片与限制”和“隐私与数据”合并为“支持与隐私”，由 `SupportScreen` 承接标准、限制、隐私、本机保存与数据来源许可；导航与返回键已接。
10. **预览包分离（已完成，D20/D28/D33/D34/D37/D39/D40/D44/D45/D46）**：Gradle 增加 `official` / `preview` / `dev` flavor；本地工作区预览版 `com.superreader.app.preview`、1.8.0-preview7 (31)、应用名“卡阅预览版”；正式版 `com.superreader.app`、1.7.2 (17)；开发版 `com.superreader.app.dev`、1.9.0-dev7 (33)；三者可同时安装。线上已更新为正式版 1.7.2 (17) 与预览版 preview7 (31)；dev7 未发布（D48）。
11. **dev 实验三卡（已完成代码与合成测试，D22）**：新增 `dev` flavor（`com.superreader.app.dev`、本地当前 1.9.0-dev5 (31)、应用名“卡阅开发版”、`BuildConfig.DEV=true`）；FeliCa 八达通只读余额；澳门通 ISO-DEP 余额/交易 + AMTJAVACARD 回退；MIFARE Classic 悠游卡默认密钥余额/记录；新增 14 个协议测试。D33 后六张实验卡随预览版进入三个 flavor。
12. **dev 新增 T-money / Suica / EZ-Link（已完成代码与合成测试，D23）**：`TMoneyReader` 读余额与 SFI 4 记录；`SuicaReader` 读属性块余额与 0x090F 历史（14 块分片）；`EZLinkReader` 读 CEPAS 钱包与历史；`CardReader` 在交通身份未命中时依次尝试（dev5 改为按各 reader `read()` 的认领标记）；`Common.kt` 补三张卡的配色；`AboutScreen` 开发版补充协议标签；`SupportScreen` 的标准清单与“能读到什么”补三张卡；新增 6 个协议测试。D33 后同样进入三个 flavor，开发版独有功能只剩四套配色与手机桥接。
13. **香港与境内外币卡 BIN（已补正数据，待真卡，D36）**：东莞银行（国际）`543464` 万事达借记卡、`62245442` 银联借记卡；中信银行（国际）`546099` 万事达借记卡；中信 `377138`、广发 `370330`/`374819`、平安 `370129` 美国运通借记卡；工行/邮储/平安/兴业等借记卡号段补正；来源写入 `bank_bins_LICENSE.txt` 第 6、9 节；`BankBinsTest` 覆盖上述号段；真卡未复验。同卡号多支付应用按协议 + 卡号合并（`CardReaderTest` 2 个用例）；Maestro AID `A0000000043060` 加入空应用与纯银联卡探测。
14. **版本与交付（已完成，D33–D48）**：正式包 `site/downloads/SuperReader-1.7.2.apk`（1.7.2/17，11,970,209 B，SHA-256 `3a4fda823a07afec7103ec792895102bc4c6e0820706b4a711e0004763ffc14d`）、预览包 `site/downloads/SuperReader-1.8.0-preview7.apk`（1.8.0-preview7/31，13,639,990 B，SHA-256 `28ccd164c3cf248d6b9ae86a46055fcb61aaef67fd1f8c72ba5deaf21ff1707c`）、开发包 `dist/SuperReader-1.9.0-dev7.apk`（1.9.0-dev7/33，13,607,222 B，SHA-256 `84a06336bf36104f4f1aaa19e8b005732ad629d6ae6bb878334834cadd6e7c21`；与 `app/build/outputs/apk/dev/debug/app-dev-debug.apk` 同一文件）；1.7.0、1.8.0-preview2、1.6.1、1.7.0-preview3、1.8.0-preview1、1.7.0-preview2、1.6.0、1.7.0-preview1、1.5.0、1.6.0-preview1 与 dev1/dev3/dev4/dev5/dev6 保留用于回滚；三 flavor 各 222 个测试通过（最近一次：official 1.7.2、preview7、lab2）；权限为 NFC + 各自包名的 AndroidX 动态接收器 + `INTERNET`（手动更新检查/开发版桥接），签名仍为 debug。dev5 按用户复核意见修正八达通 System Code、Suica 余额上限与回退边界，并补 7 个测试（见 D24）；dev6 补 KRW 钱包展示测试、八达通负余额保护、Suica 零票价语义与字节序注释（见 D25）；dev7 把八达通偏移改为“默认 500、raw<500 回退 350”并补回退测试（见 D26）；dev8/preview3 恢复三家银行产品名（见 D27）；dev3 扩全量产品名并加全球 BIN（见 D32）；D33 顺序晋升三 flavor 并加入双路更新检查；D34 加入镜像站第三路并重出 1.6.1/preview2/dev2；D35 开发版加入回乡证/台胞证实验入口并出 dev3；D36 合并设置入口、证件改用官方全称、补正港卡/外币卡 BIN 并合并同卡号支付应用，重出 preview3/dev4；D37 顺序晋升 1.7.0 / 1.8.0-preview1 / 1.9.0-dev1，主题改名为松岚/墨檀/曜石/霁青，并把主题与两项实验证件提升到预览版；D38 补产品名/等级数据到 163 家银行；D39 结果标题展示产品名与等级，晋升 preview2/dev2；D40 三 flavor 结果页显示自定义卡名称，晋升 1.7.1/preview3/dev3；D41–D43 的本地包（official 1.7.1/16、preview4 1.8.0-preview4/28、dev4 1.9.0-dev4/30）见第 0 节；D44 全球卡种识别完成后三 flavor 各 199 个测试通过，本地 official 1.7.1/16、preview5 1.8.0-preview5/29、dev5 1.9.0-dev5/31，指纹见第 0 节；dev5 已复制到 `dist/`。D45 补 SAK 0x28 双接口卡后三 flavor 各 205 个测试通过，本地 official 1.7.1/16、preview6 1.8.0-preview6/30、dev6 1.9.0-dev6/32；dev6 已复制到 `dist/`。D46 按 AN10787 修正 MAD/GPB/BCC 后三 flavor 各 216 个测试通过，dev7 1.9.0-dev7/33 已复制到 `dist/`；D47 实验室版加入完整报告导出后各 222 个测试通过，lab2 0.1.0-lab2/2 已复制到 `dist/`，official 1.7.2/17 与 preview7 1.8.0-preview7/31 按同一源码同步重建并已复制到 `dist/`；official 1.7.2 与 preview7 已于 D48 发布，dev7 与 lab2 未发布。
15. **下一步（需要用户真机）**：用预览版/开发版验收八达通余额（同时记录结果页“余额偏移/偏移说明”和原始块前 4 字节，确认是否触发旧版回退）、澳门通余额/交易、悠游卡默认密钥余额/记录、T-money 余额/记录、Suica 余额/记录、EZ-Link 钱包/历史；用真实东莞银行（国际）`543464`、中信银行（国际）`546099` 与中信 Amex 卡核对发卡行、卡种和同卡号应用合并（543464 若仍显示 0 个支付应用，导出诊断文本，BIN 表无法补救 AID 探测失败）；用精选表外银行卡抽验全球 BIN 兜底与 163 家银行产品名/卡等级；复验 PBOC 交易日志；复验双应用/双通道真卡；用真实回乡证与台胞证验证 BAC、DG1 行宽与 DG11 姓名；用真实 T-Union 记录校准换乘窗口、免费规则、清晨/夜间边界；对照 TripReader 同卡截图；验证设置页在小屏/大字体下的表现与自动保存开关的实际读卡行为。另需在真机确认官网可达性后，实测三路更新检查的回退组合；另需用 dev7 对全球 DESFire / FeliCa / MIFARE Classic / Ultralight 各抽验一张，记录原始应用 ID / 系统码 / 扇区块 / 页面签名与识别结果；并用 dev7 重贴福师大校园卡，确认双接口标题、UID、厂商块 BCC/SAK/ATQA、GPB、MAD 版本/CRC/发行方扇区/AID 与新的诊断文本，确认未读取 CPU 应用/余额/消费/门禁权限。
16. **之后（需单独设计）**：八达通交易记录（需更多公开资料/真卡日志）；城市优惠策略表（换乘优惠金额、免费换乘次数、月度累计），必须可配置、可测试、可标注“以当地政策为准”；不要塞进 `inferTransactionFlags`。
17. **下次发布前**：提升对应 flavor 的 versionCode/versionName；更新 `releases.json`、`site/downloads/`、`dist/qsite/`、公开仓库快照与 GitHub Release；重新计算 APK 哈希并跑 `UpdateCheckerTest`、`check-site.mjs`、`check-qsite.mjs`；如转 release 签名，先备份 keystore 并告知会丢本地数据。
18. **官网上架预览版并移除跨平台描述（已完成，D29/D33/D37）**：`releases.json` 含 `preview` 渠道，`site/downloads/` 放入预览 APK；首页为双下载面板，更新检查按渠道比较；主站跨平台区、导航、开发进展卡、页脚入口与网页版 FAQ 移除；NDEF lab 页保留直接 URL；dev 仍不上站。站点已由 D33 部署到 GitHub Pages，自定义域名 DNS 已解析到 Cloudflare，2026-11-01 经本机代理访问，清单与 APK 哈希一致。
19. **卡产品名与卡等级（D27/D32/D33/D38/D39）**：正式版只对中行/建行/工行，294 行、26 行等级；预览版与开发版 1,215 行/163 家银行、50 行等级；`bank_products.tsv` 放 flavor 资源；预览版与开发版已移除 `PRODUCT_BANKS` 白名单，正式版由自身资源文件限定。全球 BIN 表随预览版/开发版打包，正式版不含。D39 起结果标题为“发卡行 · 卡产品名 · 卡等级”（有数据时），字段同步显示产品名与等级；无产品名时保持“发卡行 · 卡种”。
20. **Windows preview1（已完成首个切片）**：`windows/` Java 17 + Swing + `javax.smartcardio`；GUI + CLI；`--selftest` 24/24；产物 ZIP/JAR 在 `dist/windows/`；未接读卡器、未签名。
21. **iOS 源码脚手架（已完成源码，未编译）**：`ios/` SwiftUI + CoreNFC 护照 EF.COM 切片；Info.plist、entitlement、Xcode 工程、单元测试与 `APP-STORE.md` 已写；当前机器无 Xcode，不能产出 IPA。
22. **dev3 全量产品名与全球 BIN（已完成代码/构建，D32）**：`bank_products.tsv` 1,163 行/162 家银行；`GlobalBankBins.kt` 读取 131,926 个 6 位 BIN 与 56,652 条元数据，精选表优先；结果页显示卡等级、BIN 卡组织、BIN 发卡地与全球来源；开发版 APK 13,732,615 字节；未真卡验证。
23. **公开仓库与三路更新（已完成发布，D33/D34/D37/D39/D40/D48）**：公开仓库 `ZSOF-Rui/SuperReader` 只含站点/文档/参考资料/安装包；Pages 部署成功；最新发布提交 `e005814`（发布 1.7.2 与 1.8.0-preview7；此前 `3ed7cc8` 发布 1.7.1 与 1.8.0-preview3、`aa4ce4b` 发布 1.8.0-preview2、`c33c674` 发布 1.7.0 与 1.8.0-preview1）；GitHub Release 已建 `v1.7.2`（latest）与 `v1.8.0-preview7`（prerelease）；应用端 `UpdateChecker` 已接官网 + GitHub + 镜像站并发检查；Qoder 镜像已公开并复核；预览版关于页收敛为四项；自定义域名 DNS 已解析到 Cloudflare，2026-11-02 经 GitHub raw 复核清单字节与两个 APK 哈希一致。
24. **全球卡种识别（D44，已完成代码/测试/构建；official/preview 已于 D48 发布）**：`GlobalCardCatalog` 收录 21 个 DESFire、8 个 FeliCa、5 个 MIFARE Classic、8 个 Ultralight 条目；`PublicKeyLibrary` 只有 4 个公开/出厂默认 Key A；`GlobalDesfireReader`、`GlobalFelicaReader`、`GlobalClassicReader` 与 Ultralight 目录匹配接入 `CardReader` 的回退链；只读公开应用/文件/服务/块，不认证 DESFire/FeliCa、不暴力破解、不写卡；余额与交易解析留待后续；三 flavor 各 199 个 JVM 测试；preview5/dev5 本地构建，dev5 已复制到 `dist/`；**未真卡验收；相关代码已随 official 1.7.2/preview7 在 D48 发布**。
25. **福师大校园卡 / SAK 0x28 双接口卡（D45，已完成代码/测试/构建并真卡验证兼容区；official/preview 已于 D48 发布）**：新增 `CampusClassicReader`；ISO-DEP 全部失败后关闭通道，改用 `MifareClassic` 读取兼容区公开扇区、厂商块与 MAD；普通 MIFARE 门禁/校园卡也接入；仅 4 个公开/出厂默认 Key A，不猜学校名、不读 CPU 应用/余额/消费/门禁权限；三 flavor 各 205 个 JVM 测试；preview6/dev6 本地构建，dev6 已复制到 `dist/`；**福师大卡兼容区已真卡验证（16/16、48 块全 0、GPB 69h、MAD CRC 失败），没有校园业务数据；普通 MIFARE 校园卡仍无真卡样本；相关代码已随 official 1.7.2/preview7 在 D48 发布**。
26. **AN10787 MAD/GPB/BCC 修正（D46，已完成代码/测试/构建，未发布）**：`GlobalCardCatalog` 按规范重写 `parseMad`（CRC-8、Info/发行方扇区、AID 小端 7+8 布局、特殊管理码）与 `gpbLabel`/`parseManufacturerBlock`；`CampusClassicReader` 与 `GlobalClassicReader` 读取扇区 0 块 3 的 GPB（不保存尾块原文），展示 BCC/SAK/ATQA/GPB/MAD CRC；三 flavor 各 216 个 JVM 测试；dev7 1.9.0-dev7/33 已构建并复制到 `dist/`；official 1.7.2/17 与 preview7 1.8.0-preview7/31 已按同一源码同步重建；**BCC/SAK/ATQA/GPB/MAD 已在福师大卡上真卡确认（BCC 5D、GPB 69h、MAD CRC 失败）；official 与 preview 已在 D48 发布，dev7 未发布**。
27. **独立实验室版（D47，已完成代码/测试/构建，未发布）**：新增 `lab` flavor（`com.superreader.app.lab`、0.1.0-lab2/2、卡阅实验室），`BuildConfig.LAB` 单独控制首页入口、贴卡路由与写入路径；`LabProbe` 记录 ATS/历史字节、37 个公开 AID、文件树、SFI 1–30 与记录，`LabMifareProbe` 用 4 个公开/出厂默认密钥全量读块（含尾块），可选写入测试只对非尾块全零块执行备份/写入/校验/恢复/再校验；`LabScreen` 增加 SAF “导出”完整 TXT（默认名 `卡阅实验室-yyyyMMdd-HHmmss.txt`，UTF-8，不经过剪贴板），修复 lab1 报告复制截断问题；实验室版禁用更新检查与手机桥接，不进入站点/镜像/清单/Release；四 flavor 各 222 个 JVM 测试；`dist/SuperReader-0.1.0-lab2.apk` 13,639,990 B / `8a70a314…`；lab1 已在真机对福师大双接口卡（UID `<已脱敏 UID>`）完成 ISO-DEP + 扇区 0–7 探测，确认 MIFARE 兼容区出厂空白、尾块为出厂配置；lab1 报告被剪贴板截断；lab2 的完整 TXT 导出与写入恢复测试已在真机跑通（13:31 报告含扇区 0–15/统计/写入测试/尾行，块 4 写入校验通过并恢复全零）；D47 同步时 official 1.7.2/17 与 preview7 1.8.0-preview7/31 也已重建；**未发布、不可分发**。

### A.5 真机验收清单（交给用户）

- PBOC：交易记录非空；金额/时间/余额与银行或第三方工具一致；无重复记录；`9F36/9F13` 计数合理。
- T-Union：普通消费、进站/出站、换乘优惠、免费换乘、清晨/夜间、异地用卡分别截图；同时用“导出”生成诊断文本（已脱敏），并附 TripReader 同卡同批交易的截图。标注哪些是本应用显示、哪些是 TripReader 对照。
- 双应用/双通道卡：找银联+交通联合、交通联合+城市一卡通各一张，确认协议标签、副应用信息、交易行 TU/CU 徽标与导出文本中的“通道”字段一致；记录是否有“读卡时间已用尽”告警。
- 设置与关于：确认正式版、预览版与开发版能同时安装、桌面名称可区分；设置三段在真机小屏/大字体下不截断；自动保存开关关闭后读卡不新增历史，再打开后恢复；清空历史只清历史、不动卡包；关于页不再出现长清单。
- 自定义卡名称（三个 flavor）：真实读卡 → 保存并命名 → 结果页主标题应为自定义名、副标题为原卡片名 → 退出结果页再打开卡包条目 → 名称仍在 → 在卡包重命名当前卡 → 返回结果页应立即同步 → 冷启动应用后名称仍保留。演示卡不可保存，模拟器无 NFC，这一项只能真机完成；失败时记录操作顺序与版本号，不要用注入数据当作通过。
- 银行卡 BIN：用 2–3 张不同银行的真实银行卡，核对结果页的发卡行、卡种、`卡 BIN` 与卡面/手机银行是否一致；重点测一张境内发行的 Visa/万事达/AMEX 单标卡、一张银联信用卡、一张储蓄卡，以及一张地方银行或境外卡（验证“未收录”分支）；把“导出”文本里的 BIN 字段一并附上。BIN 只是离线推断，不一致时不要改数据去迎合单张卡。
- 卡产品名与卡等级（预览版/开发版全量；正式版仅三家）：预览版与开发版用不同银行的真实卡核对结果页的 `卡产品名`、`卡等级` 是否与卡面/手机银行一致；正式版仍只在中行/建行/工行显示，其它银行不应出现产品名。产品名与等级来自离线表（含 Notion 公开整理），未逐张核对；不一致时记录卡号前 6–10 位与产品名，不要为单卡手写或临时扩大数据。
- 全球 BIN（预览版/开发版）：用一张精选表未收录的境外银行卡核对“（全球 BIN 推断）”、卡等级、`BIN 卡组织` 与 `BIN 发卡地`；再用一张已收录的中国内地/港卡确认精选表结果没有被全球表覆盖。全球表来自公开快照，不匹配时记录卡号前 6 位和卡面信息，不要为单卡猜号段。
- Windows（预览版）：需要一台 PC/SC 读卡器（如 ACR1252U）和驱动；先跑 `--list-terminals`，再插卡跑 `--read 0 --verbose`；核对 PPSE/AFL、卡号掩码与只读白名单。本机无读卡器，未验证真实 PC/SC 链路；ZIP 未签名，SmartScreen 可能提示。
- iOS（源码）：必须在 macOS + Xcode + 真机 + Apple Developer 账号下编译/签名；当前未编译、无 IPA。只支持护照 EF.COM 公共目录，不能读银行卡/悠游卡。
- 东莞银行（国际）港卡（三个 flavor）：若持有该行 Mastercard 或银联扣账卡，确认发卡行显示“东莞银行（国际）”，记录卡号前 8 位；两条社区 BIN 未经银行确认，不匹配时删除/修正数据，不要现场猜号段。
- 八达通（三个 flavor）：贴卡后应出现“八达通”身份、FeliCa IDm 和 HKD 余额；核对余额与八达通 App/地铁闸机显示是否一致。若怀疑是 2017 前旧卡，差额按 **HK$15.00 ± HK$0.10** 判断（官方 App 可能按 0.1 元显示，避免因舍入误判模型）；`raw < 500` 应显示“旧版回退”，`raw >= 500` 应至少看到钱包旁“新版 500”与头部“旧卡可能低 HK$15”提示，`raw < 350` 应显示“数值异常”。本版**没有交易记录**，不要误报为缺失。失败时记录 IDm、余额块前 4 字节 `raw`、偏移字段、告警、原始 FeliCa 帧和卡面类型（成人/长者/小童/游客）。
- 澳门通（三个 flavor）：确认身份、卡号、有效期、MOP 余额与交易条数；核对余额是否已扣 MOP 10 备用金。若卡片需要 AMTJAVACARD 回退，告警里应出现对应提示；记录 AID 选择顺序、原始 APDU 和交易条数。不要把它和交通联合/城市一卡通的交易混淆。
- 悠游卡（三个 flavor）：确认是否使用默认 Key A 通过认证、余额是否为整 TWD、最近记录条数与时间/金额；本版**不破解密钥**，认证失败是预期结果之一。记录 MIFARE 类型、UID、可读扇区、告警和原始块，不要为读不通的卡尝试写卡或密钥攻击。
- T-money（三个 flavor）：核对韩元余额与乘车/充值记录；记录 AID、余额响应、SFI 4 记录与 `B0` purse info。失败时附原始 APDU 和告警。
- Suica（三个 flavor）：核对日元余额、最近记录日期/线路/站点/票价；本版按 14 块分片，若出现帧错误先记录 IDm、服务码、块号与原始 FeliCa 帧。不要用八达通余额结果判断 Suica 是否成功。
- EZ-Link / NETS FlashPay（三个 flavor）：核对 SGD 余额、CAN 前缀、有效期与历史记录；记录选文件结果、purse 原始数据和记录类型。
- 地方交通卡（三个 flavor，实验）：用岭南通、深圳通、天府通、苏州通、北京一卡通真卡各贴一次，确认能否命中对应私有 DF 名称、标题/发卡方/卡内编号是否正确、`80 5C` 余额单位与交易日期/金额是否合理；同时记录命中的 DF 名称、SELECT 状态字、FCI/0x15/记录原始 APDU 和告警。苏州通不要期待 SUXIN 结果（本应用不探测 PIN）。失败时先确认卡是否是纯单标卡、是否为 CPU 卡；不要为单卡猜 KEY 或发 VERIFY。
- 全球 DESFire / FeliCa / MIFARE Classic / Ultralight（三个 flavor，实验）：用 Opal、Clipper、ORCA、AT HOP、PRESTO、Myki、Oyster、TAP、Go card、八达通/深圳通 FeliCa、HSL/MRT Ultralight 等目录卡种尽可能抽验，确认标题、发卡方、应用 ID / 系统码 / 可读扇区 / 页面签名与“未解析余额与交易”文案；记录 GET_VERSION / GetApplicationIDs / SelectApplication / GetFileIDs / Request System Code / Read Without Encryption / MIFARE 认证与块读取的原始响应和状态字。DESFire 若拒绝枚举应用，应看到公开 ID 探测路径；MIFARE Classic 认证失败时应只显示源数据，不应尝试字典或写卡；不要用“识别成功”推断余额读取成功。
- 福师大校园卡 / SAK 0x28 双接口卡（三个 flavor，实验）：用 dev7 重贴这张卡，预期标题为“校园卡 · 双接口 CPU 卡”，字段含 UID `<已脱敏 UID>`、芯片、扇区数、可读扇区、公开密钥、厂商块、BCC、SAK、ATQA、GPB、MAD；扇区 0 可读时，BCC 应为 `5D（校验通过）`、SAK 应为 `28h`、ATQA 应为 `0004h`，GPB 应为 `C1h`（MAD1/可用/多应用）或 `69h`（非个性化）或 `82h`（MAD2，1K 卡会触发矛盾告警），MAD 应显示 CRC 通过/失败与发行方扇区/AID；若公开密钥打不开扇区 0，应显示 `0 / 16（受保护）` 而不是泛化源数据，此时不会有 BCC/GPB/MAD 内容。记录新的诊断文本（尤其 MIFARE AUTH/READ 的状态字与可读的 block0/block1/block2 原文），确认没有 CPU 应用、余额、消费或门禁权限被读出；保存后可在卡包中把发卡单位改为“福建师范大学”。不要期待应用自动识别学校名，也不要把“识别为双接口卡”或“MAD 正确”当成“校园业务已解析”。
- 卡阅实验室（仅 `com.superreader.app.lab`，未发布、不可分发）：安装 lab2 后先保持写入测试关闭，打开首页“实验室深度探测”贴福师大卡，确认出现 ATS/历史字节、AID 探测、文件树与 MIFARE 全量 dump（含尾块）；报告完成后点右上角“导出”，在系统文件选择器里保存 TXT，确认文件末尾有固定尾行且包含 `读取统计`、`写入测试` 段（有告警时还会有 `提醒` 段；没有告警时不会出现，不能据此判断截断）。导出文件含 Key A/访问位/Key B 原文，不要公开分享。确认报告后再决定是否打开写入测试；若打开，确认对话框、候选块条件（扇区 ≥1、非尾块、全零、出厂默认密钥）、备份/写入/校验/恢复/再校验五步结果都符合 D47。任何一步失败先停止并保留报告，不要为了“写成功”放宽条件；若写入中崩溃/断电，按报告中的原始数据人工恢复，不要重复写入。lab1 已在真机对福师大卡完成首次探测（报告仅到扇区 7，缺少写入测试段），确认 MIFARE 兼容区出厂空白；**lab2 的完整导出与写入恢复测试已在真机验证**（13:31 报告含扇区 0–15/统计/写入测试/尾行；块 4 写入校验通过并恢复全零），不要对同一块重复写入；完整报告缺失时不要判断写入结果；正式/预览/开发版没有实验室入口，不应出现尾块或写入测试。
- 交易标记：确认“推断”标记没有把普通连续乘车误报成换乘；如与 TripReader 不一致，记录时间差、交通方式、金额和终端。
- eMRTD：姓名/号码/有效期正确；性别文案符合证件类型；照片可显示并可另存 JPEG；BAC 失败时有可读提示。
- 全流程：历史脱敏、卡包完整保存、删除/清空、返回键、NFC 关闭提示；除手动“检查更新”外不发起网络请求。
- 任何一项未测，就在交付说明中写“未验证”，不要用演示卡替代。

### A.6 当前支持卡种与三版本差异（2026-11-02，D47 后）

#### 支持卡种

| 大类 | 卡种 / 范围 | 读取范围 | 版本 |
| --- | --- | --- | --- |
| 银行卡 | 银联、Visa、万事达、美国运通、JCB、Maestro 等 PBOC/EMV 非接支付卡；单标、双标、双应用 | 卡号（脱敏）、有效期、发卡行、卡种/产品名/等级、电子现金余额、交易日志 | 三版本 |
| 银行卡（双应用） | 银联 + 交通联合、交通联合 + 城市一卡通 | 两份应用身份合并，交易行带 TU/CU 通道 | 三版本 |
| 交通卡（全国） | 交通联合（T-Union）、城市一卡通（City Union） | 余额、交易、换乘/免费/清晨/夜间等推断标记 | 三版本 |
| 交通卡（地方单标） | 岭南通（YCT1/YCT2）、深圳通、天府通、武汉通 `AP1.WHCTC`、苏州市民卡 `SUXIN.DDF01`、北京一卡通根文件 | 基础信息、余额；苏州市民卡不读交易、不发 PIN；北京根文件仅在未识别出交通应用时回退 | 三版本 |
| 交通卡（Calypso） | Navigo、Tisséo、TaM 蒙彼利埃、Pass Pass 里尔、Oura 格勒诺布尔、Korrigo 布列塔尼、Envibus 昂蒂布、Gironde 波尔多、Opus 蒙特利尔、Mobib 布鲁塞尔、Pisa、Rav-Kav、Intercode、Lisboa Viva、Venezia | 环境/ICC/合约/日志公开文件；不按 EN1545 逐笔翻译 | 三版本 |
| 交通卡（日本） | Suica / PASMO（无法区分，含 PiTaPa/TOICA 共用说明）、ICOCA | FeliCa 余额与最近记录；ICOCA 按卡种代号区分 | 三版本 |
| 交通卡（韩国/新加坡/台湾/香港/澳门） | T-money、EZ-Link、NETS FlashPay、悠游卡、八达通、澳门通 | 余额与部分交易；八达通无交易记录 | 三版本 |
| 全球 DESFire 交通卡 | Opal、Clipper、ORCA、Myki、HSL、Waltti、Tampere、metroCARD、Hafilat、Leap、Hop Fastpass、MagnaCarta、Intercard、TPF、Nextfare、HOLO、Nortic、PRESTO、IstanbulKart、AT HOP、Nol（21 种） | 只枚举应用/文件并识别卡种；不解余额/交易；不认证 | 三版本（实验） |
| 全球 FeliCa 交通卡 | 八达通、深圳通、Suica/PASMO、Edy、KMT、MRTJ、FeliCa Lite、NDEF（8 种） | 系统码识别；部分公开服务读第 0 块；不认证 | 三版本（实验） |
| 全球 MIFARE Classic 交通卡 | Oyster、Go card、TAP、Go-To、Nextfare 通用（5 种） | 扇区 0 魔数识别；公开 Key A 可读扇区；4K 高扇区寻址 | 三版本（实验） |
| 全球 Ultralight / NTAG 交通卡 | HSL、MRT Jakarta、OV-chipkaart 单程票、Pisa、Venezia、Troika、Ventra、Compass（8 种） | 页面签名识别；只读公开存储区；不发 PWD_AUTH | 三版本（实验） |
| 校园 / 门禁 / 会员卡 | SAK 0x28 双接口 CPU 卡的 MIFARE 兼容区；普通 MIFARE Classic 门禁/校园卡；空白/未知卡 | UID、芯片、扇区数、可读扇区、厂商块 BCC/SAK/ATQA、GPB、MAD 版本/CRC/发行方扇区/AID；CPU 应用/余额/消费/门禁权限不读；不猜学校名 | 三版本（实验；D46 已进入 official 1.7.2 / preview7 / dev7） |
| 其他源数据卡 | 未识别的 ISO-DEP / FeliCa / MIFARE / Ultralight 卡、NTAG | UID、射频技术、NDEF 原文；不解析业务含义 | 三版本 |
| 证件 | 护照、往来港澳通行证、往来台湾通行证（ICAO 9303 eMRTD） | 机读区、姓名/号码/有效期/性别、DG2 照片另存 | 三版本 |
| 证件（实验） | 回乡证、台胞证 | 专用机读码、BAC、DG1/DG11；未真卡验收 | 预览版 / 开发版 |
| 其他 | 二代居民身份证 GUID/管理号、清华校园卡扩展、DESFire GetVersion | 只读公开标识；不读姓名/住址/照片 | 三版本（实验） |

#### 三版本差异

| 项目 | 正式版 official | 预览版 preview | 开发版 dev |
| --- | --- | --- | --- |
| 版本 / 包名 | 1.7.2 (17) `com.superreader.app` | 1.8.0-preview7 (31) `com.superreader.app.preview` | 1.9.0-dev7 (33) `com.superreader.app.dev` |
| 应用名 | 卡阅 | 卡阅预览版 | 卡阅开发版 |
| 卡产品名 | 仅中行/建行/工行，294 行 | 163 家银行、1,215 行 | 同预览版 |
| 全球 6 位 BIN 兜底 | 无 | 131,926 个 BIN、56,652 条发行方元数据 | 同预览版 |
| 四套配色 | 无（仅明暗/跟随系统） | 有 | 有 |
| 回乡证 / 台胞证实验入口 | 无 | 有 | 有 |
| 手机读卡桥接（局域网，仅脱敏诊断文本） | 无 | 无 | 有 |
| 自定义卡名称 | 有 | 有 | 有 |
| 银行卡标题产品名/等级 | 有（仅三家数据） | 有（全量数据） | 有（全量数据） |
| 全球交通卡目录、校园/双接口卡、地方交通卡、六张实验卡 | 有 | 有 | 有 |
| 历史 / 卡包 / 设置 | 独立 | 独立 | 独立 |
| 签名 | debug | debug | debug |
| 线上状态 | 已发布 1.7.2 (17) | 已发布 1.8.0-preview7 (31) | 仅本地 dev7 (33)，未发布 |

> 正式、预览、开发三个 flavor 都声明 `NFC` 与 `INTERNET`；`INTERNET` 只用于用户手动“检查更新”的三路 HTTPS 清单 GET，开发版另用于局域网桥接。没有后台自动检查、遥测或卡数据上传。实验室版是独立的第四包，同样声明 `NFC` 与 `INTERNET`，但隐藏更新检查并禁用桥接入口，`INTERNET` 实际未使用。

#### 实验室版（独立包名，不发布）

| 项目 | 实验室版 lab |
| --- | --- |
| 版本 / 包名 | 0.1.0-lab2 (2) `com.superreader.app.lab` |
| 应用名 | 卡阅实验室 |
| 入口 | 首页“实验室深度探测”（仅 `BuildConfig.LAB=true` 时显示） |
| 读取范围 | UID、技术列表、ATQA/SAK；ISO-DEP 历史字节/ATS/hi-layer/扩展 APDU；37 个公开 AID、MF/EF 文件树、GET DATA、SFI 1–30 READ BINARY、SFI 1–8 记录 1–4；MIFARE 全量块（含尾块）、4K 高扇区 |
| 写入测试 | 默认关闭；仅对扇区 ≥1、非尾块、全零、由 `FFFFFFFFFFFF`/`000000000000` 打开的块执行备份→写入→校验→恢复→再校验 |
| 报告导出 | 右上角“导出”调用 SAF `CreateDocument("text/plain")`，默认名 `卡阅实验室-yyyyMMdd-HHmmss.txt`，UTF-8 写完整报告；不经过剪贴板、不需要存储权限、不联网 |
| 网络 | 按预览通道检查更新；不启用手机读卡桥接；不发布、不分发 |
| 隔离 | 独立包名/数据目录；不进 `site/`、`dist/qsite/`、`releases.json`、GitHub 或 Release；不可分发 |
| 状态 | 本地构建 `dist/SuperReader-0.1.0-lab2.apk`，13,639,990 B，SHA-256 `8a70a31423e2dcecc7c51f5e955e177dbbdfee8b2ef58481c69bef3cd68c74cc`（lab1 真卡探测包 `dist/SuperReader-0.1.0-lab1.apk`，13,933,902 B / `b2469a90…` 保留）；lab1 已在真机对福师大双接口卡（UID `<已脱敏 UID>`）完成首次 ISO-DEP + MIFARE 探测，确认 MIFARE 兼容区出厂空白、CPU 侧只有空 PSE（lab1 报告仅到扇区 7）；lab2 的 SAF 完整导出已在真机跑通（13:31 报告含扇区 0–15、读取统计、写入测试与固定尾行），写入测试在扇区 1 块 4 写入校验通过并恢复全零，写入测试的失败分支未触发；未发布、不可分发 |

> 实验室类位于主源码集，因此四个 flavor 的 DEX 都包含它们；正式/预览/开发中 `BuildConfig.LAB=false`，首页入口、贴卡路由与 `writeBlock` 调用全部被拦截，行为仍是只读。若长期保留实验室版，建议移到独立 source set 并从发布包移除。
