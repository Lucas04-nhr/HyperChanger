# 更新日志

## 2.0.0

本 fork 的首个版本，基于 btm_m 的 HyperChanger 1.2.5，版本号从 2.0.0 开始。1.2.5 及更早版本的变化请查看[原版的 Releases](https://github.com/ColdP/HyperChanger/releases)。

- 应用语言与 Android 的应用语言设置同步，新增繁体中文本地化。
- 包名改为 `top.lucas04.hyperchanger`，与原版独立安装。
- 作用域现在只包含系统组件和小米自有应用。Google Play 服务和所有第三方应用已移出作用域，也不再向其他应用安装 hook。
- 应用连接 LSPosed 时会尝试移除旧版残留的作用域项（如 `system`），不会自动勾选任何应用。
- 大部分 Hook 仅在开启相关功能时注入，减少对系统和应用的影响。
- 删除大量冗余功能和代码，精简配置层级。
- 其他细节优化。
