<p align="center">
  <img src="app/src/main/res/drawable/ic_hyperchanger_full.png" alt="Hyper Changer 图标" width="128">
</p>

<h1 align="center"><strong>Hyper Changer</strong></h1>

<p align="center">自定义 HyperOS 4 系统界面与系统应用的 Xposed 模块。</p>

<p align="center">
  <a href="https://github.com/Lucas04-nhr/HyperChanger/releases">发布版本</a> |
  <a href="CHANGELOG.zh-CN.md">更新日志</a>
</p>

<p align="center">
  <img src="https://img.shields.io/badge/HyperOS-4-3166FA?style=flat-square" alt="HyperOS 4">
  <img src="https://img.shields.io/badge/Android-17-green?style=flat-square&amp;logo=android" alt="Android 17">
  <img src="https://img.shields.io/badge/Xposed_API-102-5023CE?style=flat-square" alt="Xposed API 102">
  <img src="https://img.shields.io/badge/License-AGPL--3.0-yellow?style=flat-square" alt="许可证">
</p>

本项目是 [ColdP/HyperChanger](https://github.com/ColdP/HyperChanger) 的 fork，单独维护，基于其 1.2.5 版本，版本号从 2.0.0 开始。

## 当前状态

2.0.0 正在开发，尚未发布。本 fork 只打算保留系统组件和小米自有应用的功能，目前仍包含原版的大部分代码：

- 作用域只包含系统组件和小米自有应用，不再包含第三方应用和 Google Play 服务。为它们提供的功能已经删除。
- 音乐锁屏与歌词、锁屏胶囊、iOS 风格通知中心、导航岛、系统桌面和预测性返回桌面、省电与电池等功能已经删除，完整列表见[更新日志](CHANGELOG.zh-CN.md)。
- 本版包名为 `top.lucas04.hyperchanger`，与原版独立安装，不会继承原版设置。请勿同时启用两个模块。
- 在“设置 → 关于”中可手动检查 [Lucas04-nhr/HyperChanger](https://github.com/Lucas04-nhr/HyperChanger) 的更新。默认启动时检查 Stable（GitHub Releases）。在“设置 → 通用 → 更新检测”中可关闭启动时检查、切换到 Nightly（通过 nightly.link 下载最新的工作流构建）或开启自动安装。
- Stable 默认通过系统下载管理器保存 APK。开启“自动安装”或下载 Nightly 时，应用会在通知栏显示下载进度，校验文件后打开系统安装界面，仍需手动确认。
- 不再提供隔空投送和 Quick Share 相关功能，需要时请使用其他独立模块。

## 功能

| 范围 | 主要内容 |
| --- | --- |
| 通知与控制中心 | 面板材质、模糊与圆角，磁贴布局与分组，顶部信息和按钮，经典控制中心，音量面板 |
| 状态栏与超级岛 | 自有堆叠信号、网络类型样式、图标布局，超级岛宽度、间距、材质，手势提示条 |
| 锁屏、息屏与壁纸 | 时钟外观与字体，锁屏小组件，上滑解锁过渡，动态壁纸与景深壁纸 |
| 系统设置与背屏 | 设置首页与“我的设备”页面，设备参数预设，AI 背屏与自定义背屏中心（导入、预览、删除） |
| 相机与相册 | 相机主屏徕卡界面，相册水印、调色盘、滤镜、编辑器外观、工具栏与照片信息 |
| 其他系统应用 | 侧边栏、负一屏和本地小部件目录、传送门、拨号盘、小米智能卡、系统更新、超级小爱、输入法 |
| 电源菜单 | 电源菜单选项 |

柔光玻璃、清透磨砂等参数可以保存为预设，通过 JSON 或二维码分享。模块设置可以导出为 JSON 或包含资源的 ZIP。界面支持简体中文、英文和日文，也可以按 [languages/example.json](languages/example.json) 制作语言包。

## 与其他模块搭配使用

- 堆叠信号只移除了系统实现。开启后直接使用 Hyper Changer 自有实现，仍可调整缩放、位置、间距和信号柱圆角。不要与 HyperBackport 或 HyperCeiler 的同类功能同时开启。导入旧预设时，只有明确选择自有实现的预设才保留原开关状态。
- [HyperBackport](https://github.com/Lucas04-nhr/HyperBackport) 提供系统样式的堆叠信号、多应用音量及原入口隐藏、屏幕录制上岛和手机版工具箱柔光玻璃。侧边栏布局、卡片材质统一和平板适配仍在本模块中。
- [HyperCeiler](https://github.com/ReChronoRain/HyperCeiler) 提供小窗、音量键和高音量提示、强制深色、最近任务可见性、原生安装器、72 小时密码验证、设备名称校验、即时和受限界面截屏、刷新率列表、录屏参数和保存到 Movies 等选项。状态栏时钟与显秒、电池百分比、Wi-Fi 代数和网络活动指示器隐藏、手势提示线隐藏、桌面文件夹列数和行距、最近任务清理按钮也请在该模块中设置。
- 两边的选项并非一一对应。例如，HyperCeiler 的录屏保存位置不是任意目录，帧率和文件夹布局的可选范围也有差异。小窗“记住状态和位置”原本没有实际效果，已移除该开关。经典控制中心及其解锁、手势提示线外观仍由本模块提供。截图隐藏状态栏请使用 HyperCeiler；不再提供截图隐藏超级岛。

## 兼容性

| 项目 | 要求 |
| --- | --- |
| 系统 | 主要适配 HyperOS 4（Android 17）。最低可安装于 Android 15，但不代表功能可用 |
| 架构 | `arm64-v8a` |
| 框架 | Root，以及支持 Xposed API 102 的 LSPosed 或 Vector |

相机只支持 6.7.000710.0（670007100）的主屏徕卡界面，默认关闭。其他版本不安装相机 Hook，也不会清除已保存的开关。升级或导入旧预设时，只有原相机总开关和徕卡 UI 开关都开启才会保留开启状态。

相册、相册插件和相册编辑不依赖相机开关或相机版本。只使用这些功能时不必勾选相机。在“相机与相册编辑 → 相册编辑”中开启全部水印后，可自定义水印品牌、机型和特殊后缀。这些文字只用于水印，不改变设备身份。已移除相机专用水印包、快门声和徕卡一瞬二次处理。

负一屏的“显示本地安卓小部件”合并了原白名单和堆叠开关，旧设置或预设中任一项开启即保留开启状态。开启柔光玻璃背景不会自动开启本地目录。

AI 背屏解锁和去除自定义背屏限制合并为一个开关，默认关闭。旧设置或预设中任一项开启即保留开启状态。要让导入的卡片在背屏注册，请开启此项并重启背屏、主题壁纸和智能助理。

许多 Hook 依赖特定版本的系统应用，应用更新后可能失效。能够编译不代表功能在真机上可用。

## 使用

1. 在 LSPosed 中启用模块，只勾选需要的系统组件和小米应用。全部可选项见 [scope.list](app/src/main/resources/META-INF/xposed/scope.list)，不能添加列表以外的应用。
2. 打开应用，阅读说明与协议，在“配置”顶部搜索并开启需要的功能。
3. 按提示重启对应的作用域应用。

如果曾用原版或旧构建固化过系统桌面，请先用当时的版本还原桌面，再换用新构建。本版不再提供固化和还原功能。已固化的桌面仍包含旧的原生补丁，不会随模块更新。

不要与原版 HyperChanger 同时启用。如果系统界面反复崩溃，请在 LSPosed 或 Recovery 中停用模块，再逐项排查。

在首页下拉可重新检查作用域和运行中进程的 Hook 状态。快速连点首页状态卡 7 次可打开“故障排查”。首页黄色状态卡会提示可能仍在使用旧版 Hook 的应用或加载失败的 Hook。

点击首页右上角的重启按钮，进入“重启作用域应用”。该页右上角可全选或取消全选，点击旁边的星形“推荐”图标会重新扫描可能仍在使用旧版 Hook 的主进程和子进程，更新批量勾选结果并保留手动勾选的应用。确认后才会重启，已退出的应用会跳过。仅界面变更且新旧版本的 Hook 指纹一致时，不提示重启。旧版本没有指纹记录时，仍可能提示一次。

日志可以在“设置 → 模块安全”中导出为 ZIP。分享前请检查并移除其中的个人信息。

## 构建

需要 JDK 21、Android SDK 37.2、NDK 30.0.16248370 和 CMake 3.22.1：

```sh
./gradlew :app:assembleRelease   # 输出到 app/build/outputs/apk/release/
```

签名信息从环境变量 `SIGNING_STORE_FILE`、`SIGNING_STORE_PASSWORD`、`SIGNING_KEY_ALIAS`、`SIGNING_KEY_PASSWORD` 或 `local.properties` 中的 `signing.*` 读取。缺少时，Debug 版本使用调试密钥，Release 版本不签名。本地构建的版本名以 `-debug` 结尾，`-nightly` 和 `-stable` 只用于 CI 构建。

| 目录 | 内容 |
| --- | --- |
| `app/` | 应用界面、Hook 和原生补丁 |
| `tools/` | 维护脚本 |

[nightly.yml](.github/workflows/nightly.yml) 在每次推送时和每天定时构建 Nightly。推送与 `versionName` 一致的标签（如 `v2.0.0`）时构建稳定版并创建 Release，说明取自 [CHANGELOG.md](CHANGELOG.md)；发布后请提高 `versionName`。签名密钥来自仓库 Secrets `KEYSTORE_BASE64` 与 `KEYSTORE_PASSWORD`，`SERVERCHAN_SENDKEY` 可选，用于推送构建结果。

## 免责声明

Hyper Changer 是第三方模块，与小米无关。系统级 Hook 可能导致界面异常、应用崩溃或系统无法正常启动。使用前请备份数据，并确认可以在系统界面无法启动时停用模块。

## 许可证与致谢

感谢 btm_m 开发原版 HyperChanger。

本组合分发依据 [GNU AGPL 第 3 版](LICENSE) 提供：Hyper Changer 原创文件保留 AGPL-3.0-or-later 授权，改编自 HyperModifier 的文件为 GPL-3.0-only，组合分发因此采用第 3 版。历史授权、第三方版权和修改说明见 [NOTICE](NOTICE)。

- 相册水印条件的实现参考了 [HyperCeiler](https://github.com/ReChronoRain/HyperCeiler)（多个版本 · AGPL-3.0 / MIT，Copyright 2023–2026 HyperCeiler Contributions）；详见 [NOTICE](NOTICE)，上游 MIT 声明见 [HyperCeiler-MIT.txt](app/src/main/assets/licenses/HyperCeiler-MIT.txt)。
- 系统设置标题栏渐变模糊适配自 [HyperBackground 1.4.5-beta2](https://github.com/Solomonstery/HyperBackground)（MIT）；完整声明见 [HyperBackground-MIT.txt](app/src/main/assets/licenses/HyperBackground-MIT.txt)。
- 负一屏本地小部件目录适配自 HyperModifier（GPL-3.0）；完整声明见 [HyperModifier-GPL-3.0.txt](app/src/main/assets/licenses/HyperModifier-GPL-3.0.txt) 和 [NOTICE](NOTICE)。
- 模块设置界面基于 [MIUIX 0.9.5-rc06](https://github.com/compose-miuix-ui/miuix)（Apache-2.0）构建，使用其 HyperOS 风格界面组件、偏好设置、可变符号图标、模糊与玻璃材质组件（`miuix-ui`、`miuix-preference`、`miuix-icons-symbol`、`miuix-blur`、`miuix-material`、`miuix-glass`）。感谢 MIUIX 作者与贡献者提供的界面基础；详见 [官方文档](https://compose-miuix-ui.github.io/miuix/) 和 [NOTICE](NOTICE)。
- 感谢 AndroidLiquidGlass / Backdrop 及其他依赖项目；更多信息见应用内开源代码声明。
