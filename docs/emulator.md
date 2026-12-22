# 运行模拟器

本项目的 Android 模拟器完全放在项目目录内，不依赖 Android Studio。

## 本机路径

| 内容 | 路径 |
| --- | --- |
| Android SDK | `<PROJECT_ROOT>\.tools\android-sdk` |
| Emulator | `<PROJECT_ROOT>\.tools\android-sdk\emulator\emulator.exe` |
| adb | `<PROJECT_ROOT>\.tools\android-sdk\platform-tools\adb.exe` |
| AVD（虚拟设备） | `<PROJECT_ROOT>\.tools\avd`（`superreader.ini` + `superreader.avd`） |
| JDK 17 | `<PROJECT_ROOT>\.tools\jdk17` |
| Gradle 8.9 | `<PROJECT_ROOT>\.tools\gradle-8.9` |

AVD 名称是 `superreader`：Pixel 5、Android 35、x86_64、2 GB 内存、6 GB 数据分区。`.tools/` 已被 `.gitignore` 排除，不会提交到仓库；删除项目目录会同时删掉 SDK 和 AVD。

## 一键启动

双击或从项目根目录运行：

```bat
scripts\start-emulator.cmd
```

脚本会设置 `ANDROID_HOME`、`ANDROID_SDK_ROOT`、`ANDROID_AVD_HOME`，然后启动 `superreader`。额外参数会原样传给 emulator，例如跳过快照：

```bat
scripts\start-emulator.cmd -no-snapshot-load
```

Git Bash 中等价的手动命令：

```bash
cd /f/Program/SuperReader
export ANDROID_AVD_HOME=<PROJECT_ROOT>/.tools/avd
.tools/android-sdk/emulator/emulator.exe -avd superreader
```

## 安装并打开应用

```bash
MSYS_NO_PATHCONV=1 .tools/android-sdk/platform-tools/adb.exe devices
MSYS_NO_PATHCONV=1 .tools/android-sdk/platform-tools/adb.exe install -r dist/SuperReader-1.9.0-dev1.apk
MSYS_NO_PATHCONV=1 .tools/android-sdk/platform-tools/adb.exe shell am start -n com.superreader.app.dev/com.superreader.app.MainActivity
```

`adb devices` 正常时应看到 `emulator-5554  device`。

## 关闭

```bash
MSYS_NO_PATHCONV=1 .tools/android-sdk/platform-tools/adb.exe emu kill
```

直接关窗口也可以，但 `adb emu kill` 更干净。

## 其他项目能否复用

可以，分三部分：

1. **SDK / emulator / adb**：其他项目把 `ANDROID_HOME` 或 `ANDROID_SDK_ROOT` 指向 `<PROJECT_ROOT>\.tools\android-sdk`，或在它们的 `local.properties` 写 `sdk.dir=<PROJECT_ROOT>/.tools/android-sdk`。已安装 platform 35、build-tools 34.0.0/35.0.0 和 `system-images/android-35/default/x86_64`。
2. **AVD**：复制 `scripts\start-emulator.cmd` 到其他项目后，把 `ANDROID_AVD_HOME` 指到本目录的 `.tools\avd`，即可共用同一个虚拟设备。不要同时启动两份，否则会提示 AVD 正在使用。
3. **JDK / Gradle**：`<PROJECT_ROOT>\.tools\jdk17` 和 `<PROJECT_ROOT>\.tools\gradle-8.9` 也可以给其他项目用，但 Gradle 依赖缓存要各自准备或共用 `.gradle-home`。

如果要把 AVD 真正复制到别的项目，必须复制整个 `.tools\avd` 并改 `superreader.ini` 里的绝对路径 `path=...`；只复制 `superreader.avd` 会失效。AVD 的系统镜像路径是相对 SDK 的，换 SDK 时要确认新 SDK 里存在 `system-images/android-35/default/x86_64`。

## 限制与排错

- 模拟器没有 NFC，只能看界面和演示卡，不能验证真实卡片、BAC 或电子证件读取。
- 提示 `x86_64 emulation currently requires hardware acceleration`：在 Windows 功能里启用虚拟机平台/Hyper-V，并在 BIOS 打开 VT-x/AMD-V。
- 提示 AVD 找不到：确认设置了 `ANDROID_AVD_HOME`；一键脚本会自动设置。
- `adb devices` 显示 `offline` 或没有设备：先等模拟器完成开机，再执行 `adb kill-server` 后重新 `adb start-server`。
- 5554 端口被占用：先用 `adb emu kill` 关掉旧实例，或给 emulator 追加 `-port 5556`。
- 快照导致启动异常：追加 `-no-snapshot-load`。
