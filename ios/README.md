# 卡阅 iOS 版（第一切片）

> 状态：**源码工程已搭建，但本机是 Windows，没有 macOS / Xcode，因此未编译、未签名、未生成 IPA，也未在真机验证。** 这不是可直接安装的 iOS 包。

## 这一版做了什么

- SwiftUI 浅色界面，与 Android / Windows 保持同一套只读原则。
- 使用 CoreNFC 的 `NFCTagReaderSession`（ISO 14443）读取电子护照。
- 只选择护照 AID `A0000002471001`，只读取 EF.COM（FID `011E`）中的公开目录：
  - LDS 版本
  - Unicode 版本
  - 数据组清单（DG1、DG2……）
  - EF.COM 原始十六进制
- 不做 BAC/PACE 认证，因此**不读取姓名、证号、照片等个人资料**。
- 不写卡、不存储、不上传、无网络代码。

## 为什么不能复刻 Android 的全部功能

| 卡片 | iOS 可行性 | 原因 |
| --- | --- | --- |
| 电子护照 | 可做（本切片） | 护照 AID 是 CoreNFC 允许的公开用途 |
| 银行卡 / 银联 / PBOC | 不可做 | Apple 不允许第三方 App 把 iPhone 当支付卡读卡器；支付类 AID 不应声明 |
| 八达通 / Suica | 不可做 | FeliCa 需 Sony 系统码授权，并与 Apple Pay 业务冲突 |
| 悠游卡 | 不可做 | MIFARE Classic 不向第三方开放 |
| 澳门通 / T-money / EZ-Link | 不应做 | ISO 7816 可通，但属于支付/交通钱包，审核风险高 |

结论：iOS 原生版只能诚实地定位为“护照公开目录读取器”。完整银行卡 / 交通卡能力留在 Android 与 Windows。

## 工程结构

```
ios/
  SuperReader.xcodeproj/                  Xcode 工程（含共享 Scheme）
  SuperReader/
    App/SuperReaderApp.swift              App 入口
    UI/HomeView.swift                     浅色主界面
    Core/PassportNfcReader.swift          CoreNFC 会话与 APDU
    Core/PassportSummary.swift            EF.COM 语义解析
    Core/Tlv.swift                        BER-TLV / 十六进制
    Resources/Info.plist                  NFC 用途文案 + 护照 AID
    Resources/SuperReader.entitlements    NFC Tag Reading 能力
    Resources/Assets.xcassets/            1024×1024 App 图标
  SuperReaderTests/TlvTests.swift         TLV / EF.COM 单元测试
```

## 在 macOS 上构建

前置条件：

- macOS 14 或更新版本，Xcode 15 或更新版本（建议 Xcode 16）
- iPhone 8 或更新机型，iOS 16 及以上；**模拟器没有 NFC**
- Apple Developer Program 账号（真机调试可先用免费个人团队，但 App Store 分发必须付费账号）
- 一张带 NFC 芯片的电子护照

步骤：

1. 打开 `SuperReader.xcodeproj`。
2. 选中 `SuperReader` target → Signing & Capabilities：
   - 选择自己的 Team；
   - 把 Bundle Identifier 改成自己拥有的值，例如 `com.yourname.superreader.ios`；
   - 确认存在 **Near Field Communication Tag Reading** capability。若没有，点 `+` 添加。
3. 确认 `Resources/SuperReader.entitlements` 含：
   ```xml
   com.apple.developer.nfc.readersession.formats = [TAG]
   ```
4. 确认 `Resources/Info.plist` 含护照 AID：
   ```xml
   com.apple.developer.nfc.readersession.iso7816.select-identifiers = [A0000002471001]
   ```
5. 连接真机，选择该设备运行。首次运行会弹出 NFC 权限说明。
6. 把护照封面（有芯片标志的一侧）贴在 iPhone 顶部，点击“开始扫描”。

命令行归档（把 Team 换成自己的）：

```bash
xcodebuild \
  -project SuperReader.xcodeproj \
  -scheme SuperReader \
  -configuration Release \
  -destination 'generic/platform=iOS' \
  -archivePath build/SuperReader.xcarchive \
  DEVELOPMENT_TEAM=YOUR_TEAM_ID \
  archive
```

单元测试（可在模拟器跑，不依赖 NFC）：

```bash
xcodebuild test \
  -project SuperReader.xcodeproj \
  -scheme SuperReader \
  -destination 'platform=iOS Simulator,name=iPhone 15'
```

## 已验证 / 未验证

已在当前 Windows 机器上完成：

- 工程文件、Info.plist、entitlements、Scheme、资源目录结构检查
- `TlvTests.swift` 覆盖 EF.COM、嵌套 TLV、截断、非法十六进制、数据组位图
- App 图标生成（1024×1024，24 位无 Alpha）

未完成（必须补）：

- **没有任何 Swift 编译结果**；本机没有 Swift / Xcode
- 未在模拟器或真机运行
- 未用真实电子护照验证 SELECT AID、SELECT EF.COM、READ BINARY 的状态字与返回
- 未验证不同国家护照的 EF.COM 差异、PACE 强制策略、证件离开等错误路径
- 未做 App Store 签名、归档、上传、TestFlight
- 未验证 App Review 对“护照目录读取”这一用途的接受度

## 测试基准

解析器夹具（已写入单元测试）：

```
5F01 04 30313037          LDS 版本 1.7
5F36 06 303430303030      Unicode 4.0.0
5C 02 C006                DG1、DG2、DG14、DG15
```

真实证件验收时至少记录：

- SELECT AID 的状态字
- SELECT EF.COM 的状态字
- READ BINARY 的 SW1/SW2、长度、原始 EF.COM
- LDS / Unicode 版本与数据组是否和证件一致
- 同一证件连续读两次结果是否一致
- 证件移开、贴偏、手机壳过厚时的提示

## 上架与替代方案

见 [APP-STORE.md](APP-STORE.md)。
