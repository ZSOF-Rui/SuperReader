# 卡阅 SuperReader

只读的 NFC 卡片信息工具。Android 版读取交通卡、PBOC / EMV 银行卡与 ICAO 电子证件；Windows 版通过 PC/SC 读卡器读取银行卡公开数据。读卡与解析都在本机完成，只有启动后自动检查一次或用户手动点击“检查更新”时，才通过 HTTPS 读取官网、GitHub 或镜像站的版本清单。

自 2.0.4 起，本仓库公开完整原创源码：Android（Kotlin / Jetpack Compose）、Windows 桌面版、iOS 首切片、测试夹具、公开数据与站点。真实卡片/证件数据、用户日志、签名密钥与代理凭据不进入公开仓库。

- 官网：[superreader.828696.xyz](https://superreader.828696.xyz/)
- GitHub Pages 原始地址：[zsof-rui.github.io/SuperReader](https://zsof-rui.github.io/SuperReader/)（仓库已设置自定义域名，会跳转到官网域名）
- 问题反馈：[Issues](https://github.com/ZSOF-Rui/SuperReader/issues)
- 版本历史：[CHANGELOG.md](CHANGELOG.md)

> 当前安装包均为**测试签名**，未上架应用商店，也不是银行或交通运营商的官方工具。六张实验卡、回乡证与台胞证实验入口、Windows 桌面版、卡产品名与全球 BIN 推断都还没有完成真实卡片验收；本机交易账本目前只经单元测试与模拟器演示数据验证，尚未在真卡上跨 30 条累计；交易详情的“记录字段”与卡内线路号显示依据公开记录格式与识别规则，未拿真实卡片逐城验收。

## 下载

| 渠道 | 版本 | 包名 | 下载 |
| --- | --- | --- | --- |
| Android 正式版 | 2.0.4 (24) | `com.superreader.app` | [SuperReader-2.0.4.apk](site/downloads/SuperReader-2.0.4.apk) |
| Android 预览版 | 2.0.4-preview1 (44) | `com.superreader.app.preview` | [SuperReader-2.0.4-preview1.apk](site/downloads/SuperReader-2.0.4-preview1.apk) |
| Windows 测试版 | 1.1.0-preview2 | 免安装 zip | [SuperReader-Windows-1.1.0-preview2-r2.zip](site/downloads/SuperReader-Windows-1.1.0-preview2-r2.zip) |

安装前请核对 SHA-256；方法见 [docs/VERIFY-RELEASES.md](docs/VERIFY-RELEASES.md)。正式版与预览版包名不同，可以同时安装；开发版 2.0.4-dev1 (48) 不对外发布。Qoder 镜像站需由 Qoder 端发布 `dist/qsite` 中的镜像。

### Android 版本差异

| 版本 | 内容 |
| --- | --- |
| 正式版 2.0.4 | 结果页首页新增“应用卡号”面板，分开列出交通联合卡号、澳门通卡号、八达通 FeliCa IDm 等；八达通明确区分芯片识别码与卡面 8/9 位号码，并支持将卡面号码仅保存在本机、按 IDm 关联后直接显示。首连优化：启动只后台预热站点表，大型 BIN 表延迟到确实识别出银行卡应用与卡号后再加载；已读取银行卡或交通卡后跳过无关 AID 盲扫与旧澳门通回退探测。保留 2.0.3 的多标合并、去重、交易摘要与公交/地铁显示修复。完整源码开源并修复 GitHub Pages 重复 artifact 问题。 |
| 预览版 2.0.4-preview1 | 同步正式版的应用卡号、八达通卡号本机补录与首连/启动优化；继续保留手机读卡桥接与开发设置项。 |
| 开发版 2.0.4-dev1 | 与预览版同源，用于内部核验；不对外发布 |

## 界面预览

<p align="center">
  <img src="docs/images/app-home.png" width="200" alt="首页：把卡片贴在手机背面，提供交通卡、银行卡与电子证件入口">
  <img src="docs/images/app-transit.png" width="200" alt="交通卡读取结果：余额与交易记录">
  <img src="docs/images/app-bank.png" width="200" alt="银行卡读取结果：Visa 信用卡公开信息">
  <img src="docs/images/app-settings.png" width="200" alt="设置页：版本信息与官网、GitHub、镜像三路检查更新">
</p>

截图来自 Android 模拟器，卡片、余额与交易均为**演示数据**，不是真实卡片的读取结果；六张实验卡、BIN 推断与 Windows 桌面版仍需真卡验收。1.6.1 发布时制作的[宣传海报](docs/images/release-1.6.1-poster.png)仍保留在仓库中，仅作历史资料。

## 能做什么

- **交通卡**：交通联合、城市一卡通余额与交易记录，线路与站点按卡内乘车城市而不是发卡城市查站点表；站点表只覆盖有公开数据的城市，查不到时显示卡内编码与终端号，不猜线路名。所有版本都会在交易记录上推断换乘 / 免费换乘 / 异地用卡 / 清晨 / 夜间标记，异地用卡也覆盖出租与小额消费；这些标记只作参考，不是城市优惠规则的确认结果。正式版与预览版另提供八达通、澳门通、悠游卡、T-money、Suica、EZ-Link 六张实验卡读取，开发版同样包含。
- **银行卡**：PBOC / EMV 公开数据，卡号默认脱敏；离线 BIN 表只用于参考发卡行、卡种与卡产品名。
- **电子证件**：电子护照与港澳台通行证公开字段、证件照；三个版本另提供回乡证（CR 机读码）与台胞证（CT 机读码）实验入口。读取公开数据，不做签证、真伪或签发机构认证。
- **本机保存**：历史、卡包、诊断导出都在应用私有目录；保存时可自定义卡名称，结果页标题优先显示自定义名，原卡片名作为副标题；可随时清空。四个版本都可以导入自己的 MIFARE Classic 密钥（最多 32 把），密钥只存本机、设置页掩码显示，不写进读卡报告与诊断导出。

## 不能做什么

- 不写卡、不克隆、不模拟、不圈存、不破解密钥：不做字典爆破，也不猜未提供的密钥；用户导入的密钥只用于读取自己的卡。
- 不上传卡号、BIN、证件信息或读卡结果；没有账号、统计、广告或崩溃上报。
- 更新检查只在启动后自动进行一次、或用户点击“检查更新”时访问下面三个 HTTPS 地址；只读取版本清单，同一个构建不重复提示，也没有后台轮询。版本号相同时按 `buildId` 与 `builtAt` 判断是否有新构建。
- 不保证实验卡、BIN 推断或余额解析的准确性；以卡面、银行与交通运营商官方信息为准。

## 更新检查

应用启动后会静默检查一次，发现更高版本或同版本号的新构建时弹窗提示；同一个构建只提示一次，首次启动若已是最新或三路都查询失败，会短暂提示一次检查结果。也可以在“设置 → 检查更新”手动复查。两条路径都并发查询三条来源，按版本号与构建标识选择较新的正式版或预览版清单：

1. 官网：`https://superreader.828696.xyz/data/releases.json`
2. GitHub：`https://raw.githubusercontent.com/ZSOF-Rui/SuperReader/main/site/data/releases.json`
3. 镜像站：`https://superreader-update-ch09cuq83vg.qoder.website/data/releases.json`

三处使用同一份 `site/data/releases.json`，只读取版本号、构建标识、下载地址、大小与 SHA-256，不上传任何设备或卡片数据。任一来源失败时其余来源仍可完成检查；`versionCode` 相同时比较 `buildId` 与 `builtAt`，同一版本号重发的包也能被发现；下载地址按官网、镜像站、GitHub 的顺序选择。应用只接受 `https`，会校验包名、APK 相对路径、版本号与哈希格式；下载仍在浏览器中完成。清单格式和失败回退规则见 [docs/UPDATE-CHECK.md](docs/UPDATE-CHECK.md)。

## 仓库内容

本仓库公开完整原创源码、测试、公开数据、站点与文档：

```
app/                  Android 主工程（Kotlin + Jetpack Compose）与 JVM 单测
windows/              Windows PC/SC 桌面版源码
ios/                  iOS CoreNFC 首切片
promo/                宣传视频 Remotion 源码与演示素材
site/                 官网、下载页、版本清单、Web NFC 实验页
docs/                 架构、平台可行性、模拟器、更新检查、数据来源与历史交接
references/           公开协议与开源项目索引（仅链接与说明）
scripts/              站点/镜像检查与模拟器启动脚本
.github/workflows/    CI（Android 单测、构建、站点检查）与 GitHub Pages 部署
```

签名密钥、keystore、真实卡片/证件数据、用户日志、代理凭据、第三方 APK、规范 PDF 与含第三方角色的宣传素材不在本仓库。完整边界见 [CONTRIBUTING.md](CONTRIBUTING.md)。

## 构建与测试

Android 源码需要 JDK 17、Android SDK 35、build-tools 35.0.0 与 Gradle 8.9（或 wrapper）。Windows 版见 `windows/build.ps1`；iOS 需要 macOS / Xcode。

```bash
./gradlew :app:testOfficialDebugUnitTest \
          :app:testPreviewDebugUnitTest \
          :app:testDevDebugUnitTest \
          :app:testLabDebugUnitTest

./gradlew :app:assembleOfficialDebug \
          :app:assemblePreviewDebug \
          :app:assembleDevDebug

node scripts/check-site.mjs
```

Debug APK 使用测试签名，适合侧载与开发验证，不是生产签名。正式发布前请配置自己的生产签名；不要提交 keystore 或签名口令。

## 本地预览

需要 Node.js 20+ 与 Python 3：

```bash
python -m http.server 8765 --directory site
# 打开 http://127.0.0.1:8765/
node scripts/check-site.mjs
```

不要直接双击 `site/index.html`：页面用 `fetch()` 读取 `site/data/releases.json`，`file://` 下会被浏览器拦截。

`site/lab/web-nfc.html` 是只读 NDEF 演示，官网首页右上角提供“网页 NFC”入口，镜像站同步了该页面；只在 Android Chrome 且 HTTPS / localhost 下可用；Web NFC 不能读取交通卡、银行卡或护照芯片。

## 发布流程

后续版本只需要提交源码：在 `app/build.gradle` 递增 official / preview（以及可选 dev / lab）的 `versionCode` 与 `versionName` 后推送到 `main`，GitHub Actions 会自动完成：

1. 四个 flavor 的 JVM 单元测试、Android Debug APK 构建、权限/HTTPS 端点与稳定测试签名校验；PR 和手动 `dry_run` 也可只运行测试与构建。
2. 自动检测版本递增，下载 Actions 构建的 APK，生成 `site/downloads/` 安装包、`site/data/releases.json`、首页版本/哈希/日期与更新说明，并同步 README 下载表与 CHANGELOG。
3. 创建或更新 GitHub Release（tag 为 `v<versionName>`），上传 APK 与 SHA-256 校验文件；正式版设为 latest，预览版设为 prerelease。
4. 将生成的站点与发布文件提交回 `main`，并自动部署 GitHub Pages。

没有递增版本号的提交只运行测试与构建，不产生重复 Release。稳定测试签名来自仓库 Actions Secret `ANDROID_DEBUG_KEYSTORE_BASE64`。Qoder 镜像站（第三更新源）仍需在 Qoder Desktop 端单独发布 `dist/qsite`。

完整说明与边界见 [docs/AUTOMATED-RELEASE.md](docs/AUTOMATED-RELEASE.md)。

## 数据与许可

- 原创 Android / Windows / iOS 源码、测试、文档、脚本与站点：MIT，见 [LICENSE](LICENSE) 与 [APP-LICENSE.md](APP-LICENSE.md)。
- `site/downloads/` 下的测试签名 APK / ZIP：原创部分适用 MIT；第三方组件继续适用各自许可。
- 第三方库、公开数据与协议来源：见 [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md) 与 [docs/DATA-SOURCES.md](docs/DATA-SOURCES.md)。
- 城市、卡种与站点数据参考读卡识途公开的 `tripreader-data`（CC BY 4.0）；BIN 数据来自 `bankcard`、`card-bin-db`、`banks-db` 等公开整理。数据可能过期、缺行或误标，不构成权威结论。

## 安全与隐私

- 只读取你本人持有或已获授权的卡片。
- 不要在 Issue 中粘贴完整卡号、证件号、证件照、密钥、签名文件或原始 APDU。
- 安全问题请按 [SECURITY.md](SECURITY.md) 私下报告，不要先开公开 Issue。
- 本项目按“现状”提供，不提供任何担保；详见 [LICENSE](LICENSE) 与 [APP-LICENSE.md](APP-LICENSE.md)。

## 参与

欢迎提交源码、测试、站点、文档、数据来源更正与 Bug 报告；请先阅读 [CONTRIBUTING.md](CONTRIBUTING.md) 与 [CODE_OF_CONDUCT.md](CODE_OF_CONDUCT.md)。

## 致谢

感谢 [读卡识途 Trip Reader](https://github.com/domosekai/tripreader-data)、[Metrodroid](https://github.com/metrodroid/metrodroid)、[bankcard](https://github.com/caijf/bankcard)、[card-bin-db](https://github.com/checkv4/card-bin-db)、[banks-db](https://github.com/ramoona/banks-db) 等公开项目与数据整理者。完整清单见 [references/README.md](references/README.md)。
