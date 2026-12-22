# 贡献指南

感谢你愿意帮助卡阅。本仓库公开 Android、Windows、iOS 源码、测试、公开数据、站点与文档。

## 可以贡献

- **Bug 报告**：描述设备、Android 版本、应用版本、复现步骤与实际/预期结果。
- **代码与测试**：协议解析、本地解析、界面可访问性、性能优化和回归测试。
- **数据更正**：BIN、银行名称、卡产品名、城市/卡种/站点信息；请附公开来源，不要只凭记忆。
- **站点与文档**：错别字、失效链接、可访问性、构建与校验脚本改进。
- **协议资料**：公开规范、官方文档或开源实现的链接，标明许可与适用范围。

## 提交前要求

- 涉及读卡行为时保持只读、零上传卡片数据；不要加入写入、克隆、模拟、充值、密钥爆破或绕过访问控制的代码。
- 不要提交真实卡号、完整 UID/IDm、证件号、证件照、完整 APDU、卡内原始数据、用户日志、密钥、keystore、签名文件、代理凭据或第三方 APK/PDF。
- 测试夹具请使用合成数据或无敏感含义的占位符；不要把实体卡面信息直接写进代码或 Issue。
- 新增第三方数据或代码须确认许可允许再分发，并更新 `THIRD_PARTY_NOTICES.md` 与来源说明。
- 不要修改历史版本 APK；新包必须升版本号。

## 报告 Bug

1. 搜索已有 [Issues](https://github.com/ZSOF-Rui/SuperReader/issues)。
2. 使用 Bug 模板，填写设备、系统、版本、卡片类型与复现步骤。
3. 诊断信息先脱敏：删除完整卡号/应用序列号、姓名、证件号、证件照、完整 UID/IDm、原始 APDU、密钥与任何账户信息。
4. 涉及安全问题时不要开公开 Issue，按 [SECURITY.md](SECURITY.md) 私下报告。

## 本地构建与测试

准备 JDK 17 与 Android SDK 35 / build-tools 35.0.0，然后：

```bash
./gradlew :app:testOfficialDebugUnitTest \
          :app:testPreviewDebugUnitTest \
          :app:testDevDebugUnitTest \
          :app:testLabDebugUnitTest

./gradlew :app:assembleOfficialDebug \
          :app:assemblePreviewDebug \
          :app:assembleDevDebug \
          :app:assembleLabDebug

node scripts/check-site.mjs
```

Android 当前使用 Debug 测试证书；正式发布需要另行配置生产签名。Windows 版见 `windows/build.ps1`；iOS 首切片需要 macOS/Xcode。

## 提交 Pull Request

1. Fork 仓库，从 `main` 创建分支。
2. 保持修改聚焦，补充对应测试；涉及 UI 时附上脱敏截图或说明模拟器验证范围。
3. 确认 `git diff` 中没有真实卡片/个人数据、构建产物、缓存、密钥或凭据。
4. 提交 Pull Request，说明影响范围、验证命令和未验证边界。

参与本项目即表示同意遵守 [CODE_OF_CONDUCT.md](CODE_OF_CONDUCT.md)。提交贡献即表示你有权提交该内容，并同意原创部分按 MIT 许可证发布。
