# iOS 上架与替代方案

## 先说结论

- **护照公开目录读取**可以按原生 iOS App 上架：CoreNFC + 护照 AID，功能真实、边界清楚。
- **银行卡 / 交通卡读取**不能按 Android 的方式复刻到 iPhone：支付类 AID、MIFARE Classic、FeliCa 都受平台限制。不要为了“功能看起来完整”而偷偷选择支付 AID，这会在审核或上架后被下架。
- 如果目标是“iPhone 上也能读银行卡/交通卡”，现实路径不是 CoreNFC，而是**外接 BLE / Wi-Fi 读卡器**或**桌面版**。这需要额外硬件、蓝牙权限和新的审核评估，不在本切片内。
- 当前 Windows 机器无法产出 IPA；以下流程必须在 macOS + Xcode 上执行。

## 一、原生 iOS 上架流程

### 0. 前置条件

| 项目 | 要求 |
| --- | --- |
| 开发者账号 | Apple Developer Program，99 美元/年（中国区按 Apple 当期价格） |
| 公司主体 | 组织账号需要 D-U-N-S 编号；个人账号可用个人身份 |
| 构建环境 | macOS 14+，Xcode 15+（建议 16） |
| 测试设备 | iPhone 8 或更新机型，iOS 16+，支持 NFC |
| 测试证件 | 本人持有的带芯片电子护照 |
| 隐私政策 | 可公开访问的 HTTPS 页面 |
| 中国大陆 | 需完成工信部 App 备案，并在 App Store Connect 填备案号 |

### 1. 注册 App ID 与 NFC 能力

1. 登录 [Apple Developer](https://developer.apple.com/account)。
2. `Certificates, Identifiers & Profiles` → `Identifiers` → 新建 App ID（Explicit Bundle ID，例如 `com.yourname.superreader.ios`）。
3. 在 Capabilities 中勾选 **Near Field Communication Tag Reading**。
4. 如果使用 Xcode 自动签名，Xcode 通常会代为注册；若能力没有自动出现，回开发者后台手动添加后再刷新签名。

FeliCa 需要单独的 system code 授权；本 App 不使用 FeliCa，不需要申请。

### 2. 在 Xcode 里配置签名

1. 打开 `SuperReader.xcodeproj`。
2. Target → Signing & Capabilities：
   - Team 选择自己的账号；
   - Bundle Identifier 改成第 1 步的 App ID；
   - 确认 `Near Field Communication Tag Reading` capability 存在。
3. `Resources/SuperReader.entitlements` 应包含：
   ```xml
   <key>com.apple.developer.nfc.readersession.formats</key>
   <array><string>TAG</string></array>
   ```
4. `Resources/Info.plist` 应包含：
   - `NFCReaderUsageDescription`（用途说明，必须具体）
   - `com.apple.developer.nfc.readersession.iso7816.select-identifiers`，只列 `A0000002471001`

### 3. 真机验证（不能跳过）

1. 连接 iPhone，选择真机运行。
2. 点击“开始扫描”，把护照封面贴在 iPhone 顶部。
3. 记录：
   - SELECT AID 的状态字
   - SELECT EF.COM 的状态字
   - READ BINARY 的 SW1/SW2 与原始数据
   - LDS / Unicode 版本、数据组列表是否与证件一致
4. 至少测试：
   - 正常读取
   - 证件移开 / 贴偏
   - 带手机壳
   - 连续读两次
   - 非护照卡（应给出明确错误，不应崩溃）
5. 在模拟器跑单元测试（只覆盖 TLV 解析，不覆盖 NFC）。

### 4. 创建 App Store Connect 记录

1. 登录 [App Store Connect](https://appstoreconnect.apple.com)。
2. `My Apps` → `+` → `New App`。
3. 填写：
   - 平台：iOS
   - 名称：`卡阅`（若被占用，备选 `卡阅证件`、`卡阅护照`）
   - 主要语言：简体中文
   - Bundle ID：第 1 步创建的 ID
   - SKU：内部唯一编号，例如 `superreader-ios-001`
4. 在 App 信息中填写类别（建议 `Utilities` 或 `Reference`）、内容版权、年龄分级（4+）。

### 5. 准备审核材料

- **App 图标**：工程已带 1024×1024 无 Alpha 图标；App Store Connect 会再要求 1024 营销图标。
- **截图**：按 App Store Connect 当前要求提供（通常至少 6.9 英寸与 6.5 英寸 iPhone 截图），至少一张展示首页，一张展示读取结果。
- **描述**：明确写“读取电子护照 EF.COM 公开目录”，不要写“读取银行卡/交通卡”。
- **关键词**：护照、NFC、电子护照、证件读取；不要堆砌支付/银行卡关键词。
- **隐私政策 URL**：必须可公开访问。建议写明：
  - 不收集、不存储、不上传任何数据；
  - NFC 数据只在内存中解析，退出即丢失；
  - 无网络权限、无分析 SDK、无广告 SDK。
- **支持 URL**：可以是项目主页或问题反馈页。
- **App 隐私**：选择“不收集数据”（Data Not Collected）。
- **出口合规**：本切片没有自定义加密，`Info.plist` 已设置 `ITSAppUsesNonExemptEncryption = false`；按 App Store Connect 问题如实回答。
- **审核备注 + 演示视频**：审核员不一定有电子护照，NFC 也无法在模拟器测试。务必附上真机扫描视频和测试步骤。

审核备注模板（可中英双语）：

```text
本 App 仅使用 CoreNFC 读取 ICAO 9303 电子护照的 EF.COM 公开目录，
用于显示 LDS/Unicode 版本与数据组清单。
仅选择护照 AID A0000002471001，不选择任何支付类 AID，
不读取银行卡、交通卡，不实现 BAC/PACE，不读取姓名、证号、照片。
无网络访问、无数据收集、无存储。

NFC is unavailable in the Simulator. The attached video shows a scan of the
developer's own ePassport. To test: use an iPhone 8 or later with iOS 16+ and
an ePassport; tap Start Scan and hold the passport at the top of the iPhone.
The app selects only AID A0000002471001 and reads EF.COM. It never selects
payment-card AIDs and does not read payment or transit cards.
```

### 6. 归档、上传、TestFlight

1. Xcode 选择 `Any iOS Device (arm64)`。
2. `Product` → `Archive`。
3. Organizer → `Distribute App` → `App Store Connect` → `Upload`。
4. 在 App Store Connect 等待构建处理完成；如提示出口合规，按实回答。
5. 先加内部测试员（最多 100 人），确认安装、NFC、结果页都正常。
6. 再提交外部 TestFlight（最多 10,000 人，需要 Beta App Review）；构建 90 天过期。

### 7. 提交 App Store 审核

1. 在 App Store Connect 选择构建版本。
2. 填版本信息、截图、隐私、年龄分级、价格与销售范围。
3. 提交审核。
4. 在 `Resolution Center` 关注消息；常见补充材料：
   - NFC 用途说明
   - 真机演示视频
   - 隐私政策链接
   - 中国大陆备案号
5. 通过后选择手动发布或自动发布。

### 8. 中国大陆区特别注意

- 2023 年起，工信部要求 App 完成备案；Apple 在中国大陆区上架时要求提供备案号。
- 没有主体/备案时，**取消中国大陆区勾选**，只在其他地区上架；不要伪造备案号。
- 隐私政策建议提供简体中文版；如后续增加账号、云端、分析功能，需要重新评估备案与隐私标签。
- 护照数据属于敏感个人信息；当前“不读取个人资料、不存储、不上传”的设计本身就是最有力的合规说明。

## 二、常见拒审点与处理

| 风险 | 说明 | 处理 |
| --- | --- | --- |
| NFC 用途不明确 | 审核员不知道 App 用 NFC 做什么 | 审核备注写清 AID、EF.COM、只读边界；附视频 |
| 无法测试 | 模拟器无 NFC，审核员无护照 | 提供真机视频、详细步骤；后续可加“示例数据”页（必须标注示例，不冒充真卡） |
| 支付/交通卡 | App 选择支付 AID 或宣传读银行卡 | 不实现、不宣传、不声明此类 AID |
| 隐私 | 护照属于敏感证件 | 不存储、不上传、无网络；隐私政策写清 |
| 名称被占用 | `卡阅` 可能已被注册 | 准备备选名；App Store 名称全球唯一 |
| 中国大陆备案 | 无备案号 | 不上架中国大陆区，或先完成备案 |
| 出口合规 | 使用了自定义加密 | 本切片无加密；后续加 BAC/PACE 需重新评估 |

## 三、如果 App Store 走不通：分发替代

| 方案 | 覆盖 | 限制 | 适合 |
| --- | --- | --- | --- |
| TestFlight 外部测试 | 最多 10,000 人 | 需 Beta 审核；构建 90 天过期；不是公开商店 | 小范围验证 |
| Ad Hoc | 每个会员年度 100 台设备 | 需收集 UDID；证书/描述文件管理 | 固定测试团队 |
| Unlisted App Distribution | 链接可见，商店不搜索 | 仍需 App Store 审核 | 定向发给合作方 |
| Enterprise Program | 企业内部员工 | 需资质；禁止公开分发；违规可被封 | 企业内训/内部工具 |
| 欧盟替代市场 / Web Distribution | 欧盟地区 | 需 DMA 授权与资格；不适用于中国大陆 | 欧盟专项 |
| Android APK + Windows ZIP | 完整功能 | 需侧载；无商店信任背书 | 当前主力交付 |

## 四、如果一定要在 iPhone 上读银行卡/交通卡：功能替代

### 方案 A：外接 BLE / Wi-Fi 读卡器（唯一相对可行的原生路线）

- iPhone App 通过 CoreBluetooth 连接外置 PC/SC 读卡器（如 ACR3901U、ACR1255U 一类），由读卡器完成 ISO 7816 / ISO-DEP 收发。
- 优点：绕开 CoreNFC 的 AID 限制，能读银行卡、部分交通卡。
- 代价：
  - 需要硬件与固件配合；
  - 需要新增蓝牙权限与隐私说明；
  - Apple 审核仍会评估“支付卡读取”用途，存在被拒风险；
  - 硬件成本、配对稳定性、供电、兼容性都要重新验证；
  - 本项目当前**没有实现**，也没有样机。
- 建议：先做硬件 PoC 和一次预沟通/审核咨询，再投入 App 开发；不要先写完整 App 再赌审核。

### 方案 B：Windows / Android 承担完整能力

- Windows 版已能通过 PC/SC 读卡器读取 EMV/PBOC 公开数据，且只读白名单硬约束。
- Android 版已有银行卡、交通卡、护照能力（实验卡仍需真卡验收）。
- iOS 只做护照目录，产品上明确分工，比“iOS 残缺版”更诚实。

### 方案 C：相机 OCR / MRZ

- 用 VisionKit 识别护照资料页的 MRZ，得到姓名、证号、有效期等文本。
- 优点：不需要 NFC，所有 iPhone 可用。
- 缺点：不是读芯片，无法验证证件真伪，也不读取芯片内数据；只能作为辅助功能，不能宣称“电子护照读取”。

### 方案 D：网页 / PWA

- Safari 不向网页开放 ISO 7816 APDU，无法替代核心读卡功能。
- 网页只能做产品介绍、下载、说明；不能作为 iOS 读卡实现。

## 五、建议的落地顺序

1. **先上 iOS 护照目录版**：功能真实、边界清楚、审核材料好写。
2. 同时保留 Android / Windows 作为完整功能入口。
3. 若业务必须让 iPhone 读银行卡：先做 BLE 读卡器 PoC 与合规评估，再决定是否投入。
4. 任何情况下都不要：
   - 在 iOS 选择支付类 AID 后隐藏功能；
   - 宣传“支持银行卡/交通卡”但实际读不到；
   - 存储或上传护照个人资料；
   - 伪造中国大陆备案号。

## 六、成本与时间（估算）

| 项目 | 估算 |
| --- | --- |
| Apple Developer Program | 99 美元/年 |
| Mac（租用/借用也可） | 一次性或按需 |
| iOS 护照切片编译 + 真机调试 | 1–3 个工作日 |
| App Store 审核 | 通常数个工作日，首次可能 1–2 周 |
| 中国大陆备案 | 取决于主体与材料，数天到数周 |
| BLE 读卡器方案 | 硬件选型 + 固件/协议 + App + 审核，按月计 |

> 以上为工程估算，不是承诺；审核结果由 Apple 决定。
