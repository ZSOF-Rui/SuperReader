# 第三方组件与数据来源

本仓库的原创代码与文档适用根目录 [LICENSE](LICENSE)。以下第三方组件、数据和参考资料仍适用各自条款；本文件不改变、也不替代随包附带的许可证原文。

## Android 应用

| 组件 | 用途 | 许可 / 来源 |
| --- | --- | --- |
| Kotlin Standard Library、kotlinx.coroutines | 语言运行时与协程 | Apache License 2.0 |
| AndroidX Core、Activity、Lifecycle | 应用基础组件 | Apache License 2.0 |
| Jetpack Compose（UI、Material 3、Material Icons） | 界面 | Apache License 2.0 |
| AndroidX Splashscreen | 启动画面 | Apache License 2.0 |
| JUnit 4 | 单元测试 | Eclipse Public License 1.0 |
| org.json 20240303 | 仅 JVM 单元测试解析版本清单 | JSON License；本地 jar 位于 `app/libs/` |
| jp2-android 1.0.0 / OpenJPEG | 证件照 JPEG 2000 解码 | Apache License 2.0；本地 AAR 位于 `app/libs/` |
| AndroidX 自动生成的动态接收器权限 | 系统组件 | Apache License 2.0 |

## 离线 BIN 数据

`app/src/main/assets/data/bank_bins.tsv` 是离线静态表，仅用于本机显示发卡行与卡种。完整来源、修改说明、置信度和许可证原文见 [app/src/main/assets/data/bank_bins_LICENSE.txt](app/src/main/assets/data/bank_bins_LICENSE.txt)，包括：

- `bankcard` 3.1.9：MIT License，Copyright (c) 2019 caijf。
- `card-bin-db` 1.0.2：MIT License，Copyright (c) 2025 checkv4。
- `banks-db` 0.23.0：Creative Commons Attribution 4.0 International（CC BY 4.0）。
- `amosnothing/card_bin`：检索时没有明确许可证；仅使用事实性 BIN 前缀、发卡行与卡种行，并保留来源与可移除声明。公开再分发前应自行确认条件。
- 发卡行公开公告与卡圈公开报道：仅作为低置信度补充，未获银行确认。

预览版与开发版另带以下数据资源（正式版不包含全球 BIN 与完整产品名，仅带三家银行产品名）：

- `app/src/main/assets/data/bank_products.tsv`：正式版内置的三家银行（中国银行、中国建设银行、中国工商银行）294 行卡产品名与卡等级，其中 26 行带等级。
- `app/src/experimental/assets/data/bank_products.tsv`：163 家银行、1,215 个号段的卡产品名与可选卡等级，其中 50 行带等级。事实性产品名与等级来自 `amosnothing/card_bin`、发卡行公告以及公开 Notion 整理《可能是全网最全的国内国际借记卡分析》（https://faint-store-ef0.notion.site/231bd9fa-7ac18093b18ccbc035740193，页面未声明许可证）；仓库未声明许可证，仅供预览版/开发版参考，可在收到更正或移除请求时调整。
- `app/src/experimental/assets/data/bank_bins_global.tsv` 与 `bank_bins_global_meta.tsv`：131,926 个 6 位 BIN、56,652 条发行方元数据，来自 `card-bin-db` 1.0.2 的 `bindb/bincheck.csv`（MIT License，Copyright (c) 2025 checkv4，数据整理自 BinCheck）。已排除中国内地/港澳台与非银行处理机构，只在精选表未命中时兜底。

数据可能过期、缺行或误标；卡面与银行官方信息优先。所有 flavor 的 `INTERNET` 仅用于手动“检查更新”读取官网与 GitHub 的版本清单（开发版另用于局域网手机读卡桥接）；不会上传卡号、BIN 或任何卡片数据。

## Windows 桌面版

- 使用 JDK 17 与 `jpackage` 生成的运行时；JDK 运行时的许可与法律文件随 `runtime/legal/` 一起分发。
- 使用 Java Smart Card I/O（`java.smartcardio`）访问 PC/SC 读卡器。
- 不含 Android 的 BIN 数据、Compose 界面或第三方角色素材。

## iOS 首切片

- 使用 Apple 的 SwiftUI、CoreNFC 与 Foundation 框架，随 Xcode / iOS SDK 使用。
- 当前源码未编译、未签名、未真机验证；没有捆绑第三方库。

## 站点与构建

- 站点为零外部依赖的静态 HTML/CSS/JavaScript，不加载第三方字体、CDN、统计或追踪脚本。
- GitHub Actions 使用 GitHub 官方 Actions（`actions/checkout`、`setup-java`、`setup-gradle`、`setup-android`、`upload-pages-artifact`、`deploy-pages` 等），适用各自仓库的许可。
- Node.js 仅用于本地/CI 检查脚本，不进入应用或站点运行时。

## 未包含在仓库中的材料

以下材料因版权、许可或第三方权利原因不纳入公开仓库：

- 第三方 APK、第三方数据目录与逆向分析产物（例如 BusCard-Info、TripReader 相关文件）。
- GB/T、EMV 等规范 PDF；只在本地作为阅读参考，不再分发。
- 含第三方角色形象的宣传图与角色素材（例如 DeepSeek 娘同人插画）。
- 真实卡片数据、证件照片、卡号、密钥、签名文件与任何用户数据。

如果你认为某处署名或授权不完整，请通过仓库 Issue 指出，我们会核对来源并修正或移除相应内容。

## TrafArch（逻辑参考）

- 项目：https://github.com/TrafArch/TrafArch （MPL-2.0，自有源码；交通数据库与素材另有许可）
- 参考范围：天府通本地钱包/DF 1002 次卡、岭南通 PAY.APPY/PAY.TICL 读取顺序、CJ/T 331 CityUnion 余额与记录字段，以及行程进出站配对/实际用卡城市原则。本应用以 Kotlin 独立实现相关解析，未复制其 UI 或私有数据包。
- 读卡识途公开数据（CC BY 4.0）与行旅录公开数据库用于发卡地/城市别名核对；具体 IIN 与站点归属以随包公开表和测试夹具为准。
