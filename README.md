<p align="center">
  <img src="app/src/main/res/drawable/ic_hyperchanger_full.png" alt="HyperChanger 图标" width="128">
</p>

<h1 align="center"><strong>HyperChanger</strong></h1>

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

- 作用域列表中仍有第三方应用和 Google Play 服务，对应功能将在后续版本删除。**请不要勾选它们**：注入这些应用可能影响 Play Integrity 验证，或使账号被判定为在修改过的设备上使用。
- 包名仍与原版相同（`btm.m.os4.systemuihook`），但签名不同，无法覆盖安装原版。更改包名之前，GitHub Actions 的构建产物只用于确认能否编译，请不要安装。
- 应用内的更新检查仍指向原版，请不要通过它更新。
- 隔空投送的配套 KernelSU 模块已移除，应用内的隔空投送页面也将删除。

## 功能

| 范围 | 主要内容 |
| --- | --- |
| 通知与控制中心 | 面板材质、模糊与圆角，iOS 风格通知中心，磁贴布局与分组，顶部信息和按钮，经典控制中心，音量面板 |
| 状态栏与超级岛 | 时钟格式、信号与电池图标、图标布局，超级岛宽度、间距、材质，手势提示条 |
| 锁屏、息屏与壁纸 | 时钟外观与字体，锁屏小组件，音乐锁屏与歌词，上滑解锁过渡，动态壁纸与景深壁纸 |
| 桌面 | Dock、文件夹、应用图标、小部件、应用打开与关闭动画、最近任务 |
| 系统设置与背屏 | 设置首页与“我的设备”页面，设备参数预设，背屏歌词、应用、壁纸与截图外壳 |
| 相机与相册 | 相机功能与焦段、水印、快门声，相册工具栏与照片信息 |
| 其他系统应用 | 侧边栏、负一屏、传送门、拨号盘、小米智能卡、系统更新、屏幕录制、截屏、超级小爱、输入法、省电与电池 |
| 系统框架 | 小窗、音量、安装器、电源菜单等选项 |

柔光玻璃、清透磨砂等参数可以保存为预设，通过 JSON 或二维码分享。模块设置可以导出为 JSON 或包含资源的 ZIP。界面支持简体中文、英文和日文，也可以按 [languages/example.json](languages/example.json) 制作语言包。

## 兼容性

| 项目 | 要求 |
| --- | --- |
| 系统 | 主要适配 HyperOS 4（Android 17）。最低可安装于 Android 15，但不代表功能可用 |
| 架构 | `arm64-v8a` |
| 框架 | Root，以及支持 Xposed API 102 的 LSPosed 或 Vector |

许多 Hook 依赖特定版本的系统应用，应用更新后可能失效。能够编译不代表功能在真机上可用。

## 使用

1. 在 LSPosed 中启用模块，只勾选需要的系统组件和小米应用。全部可选项见 [scope.list](app/src/main/resources/META-INF/xposed/scope.list)，不能添加列表以外的应用。
2. 打开应用，阅读说明与协议，再开启需要的功能。
3. 按提示重启对应的作用域应用。首次启用桌面 Dock 时，需要勾选系统框架和系统桌面，并重启设备。

不要与原版 HyperChanger 同时启用。如果系统界面反复崩溃，请在 LSPosed 或 Recovery 中停用模块，再逐项排查。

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
| `hmc-enhanced/` | 内置的 HyperMusicCover-Enhanced 音乐引擎 |
| `hyper-transit/` | 内置的 HyperTransitIsland 导航岛 |
| `tools/` | 维护脚本 |

[nightly.yml](.github/workflows/nightly.yml) 在每次推送时和每天定时构建 Nightly。推送与 `versionName` 一致的标签（如 `v2.0.0`）时构建稳定版并创建 Release，说明取自 [CHANGELOG.md](CHANGELOG.md)；发布后请提高 `versionName`。签名密钥来自仓库 Secrets `KEYSTORE_BASE64` 与 `KEYSTORE_PASSWORD`，`SERVERCHAN_SENDKEY` 可选，用于推送构建结果。

## 免责声明

HyperChanger 是第三方模块，与小米无关。系统级 Hook 可能导致界面异常、应用崩溃或系统无法正常启动。使用前请备份数据，并确认可以在系统界面无法启动时停用模块。

## 许可证与致谢

感谢 btm_m 开发原版 HyperChanger。

本组合分发依据 [GNU AGPL 第 3 版](LICENSE) 提供：HyperChanger 原创文件保留 AGPL-3.0-or-later 授权，导入的新版 HyperMusicCover 为 AGPL-3.0-only，组合分发采用第 3 版。历史授权、第三方版权和修改说明见 [NOTICE](NOTICE)。

- 音乐锁屏、歌词与锁屏胶囊更新自 [HyperMusicCover](https://github.com/zyl6932/HyperMusicCover) 2026-10-30 源码快照（AGPL-3.0-only，部分 Apache-2.0 / GPL-3.0）；保留的旧通知中心代码继续适用原 Apache-2.0 授权。授权与修改说明见 [NOTICE](NOTICE)。
- 增强音乐引擎内置自 [HyperMusicCover-Enhanced 1.2.0](https://github.com/Lewewe/HyperMusicCover-Enhanced)（AGPL-3.0-only），提供平板适配、沉浸歌词与锁屏导航地图等能力。
- 导航岛内置自 [HyperTransitIsland 0.2.0](https://github.com/Amadeusssssss/HyperTransitIsland)（AGPL-3.0-only），提供高德导航超级岛、步行/骑行退出与背屏卡片。
- 收起岛平滑轮廓、大小岛间距及人脸解锁岛相关实现适配自 [HyperIsland 3.1.8](https://github.com/1812z/HyperIsland)（Copyright 2026 1812z，MIT）；完整声明见 [HyperIsland-MIT.txt](app/src/main/assets/licenses/HyperIsland-MIT.txt)。
- 省电与电池、视频工具箱温控去除相关代码参考并适配自 [HyperCeiler](https://github.com/ReChronoRain/HyperCeiler)（多个版本 · AGPL-3.0 / MIT，Copyright 2023–2026 HyperCeiler Contributions）。具体文件遵循各自的许可声明，本次电池与视频工具箱适配源文件为 AGPL-3.0-or-later；详见 [NOTICE](NOTICE)，上游 MIT 声明见 [HyperCeiler-MIT.txt](app/src/main/assets/licenses/HyperCeiler-MIT.txt)。
- 系统设置标题栏渐变模糊适配自 [HyperBackground 1.4.5-beta2](https://github.com/Solomonstery/HyperBackground)（MIT）；完整声明见 [HyperBackground-MIT.txt](app/src/main/assets/licenses/HyperBackground-MIT.txt)。
- 小部件白名单、堆叠与玻璃背景兼容性实现适配自 HyperModifier（GPL-3.0）；完整声明见 [HyperModifier-GPL-3.0.txt](app/src/main/assets/licenses/HyperModifier-GPL-3.0.txt) 和 [NOTICE](NOTICE)。
- 模块设置界面基于 [MIUIX 0.9.5-rc06](https://github.com/compose-miuix-ui/miuix)（Apache-2.0）构建，使用其 HyperOS 风格界面组件、偏好设置、可变符号图标、模糊与玻璃材质组件（`miuix-ui`、`miuix-preference`、`miuix-icons-symbol`、`miuix-blur`、`miuix-material`、`miuix-glass`），并集成 COUI 组件支持 ColorOS 界面风格。感谢 MIUIX 作者与贡献者提供的界面基础；详见 [官方文档](https://compose-miuix-ui.github.io/miuix/) 和 [NOTICE](NOTICE)。
- 感谢 AndroidLiquidGlass / Backdrop 及其他依赖项目；更多信息见应用内开源代码声明。
