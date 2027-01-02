# AukDialer 个人构建交接

本仓库为 `azip52/AukDialer`。应用功能跟随 `Victor-root/AukDialer` 的最新 `main`。个人版使用上游包名 `auk.dialer.vroot`，唯一的外观定制是默认桌面图标。

## 同步上游

1. 获取上游和 fork 的最新 `main`，记下两个提交 SHA。先查看本地工作区，保留用户尚未提交的工作。
2. 以上游最新提交的完整文件树为起点，带回本文件、`.github/workflows/build-apk.yml` 和下述 release 图标资源。上游自己的工作流随上游同步。
3. 旧 fork 的通话通知队列（PR #22）、`personal` 构建类型和 `.personal` 包名已弃用。已被上游合并的功能直接使用上游实现。
4. 用 `git diff --name-status <上游SHA> HEAD` 复核最终差异。和上游发生冲突时，按功能定位当前构建变体与默认桌面入口，再移植个人配置。保留已有 Git 历史即可。

## 构建与签名

- 维护原有的 `.github/workflows/build-apk.yml`，在推送到 `main` 或手动触发时执行 `:app:assembleRelease`。使用上游 release 的 `TRIAL=false` 和 `DEBUG_TOOLS=false` 配置。
- 工作流在 runner 的临时目录生成测试 keystore，通过上游 Gradle 支持的 `KEYSTORE_PATH`、`KEYSTORE_PASSWORD`、`KEY_ALIAS`、`KEY_PASSWORD` 完成签名。仓库所有者接受每次构建签名不同，安装新版时可能需要卸载旧版。
- 从 `app/build/outputs/apk/release/` 取 APK，用 Android SDK 的 `apksigner verify` 验证后，以 Actions artifact 提供 `AukDialer-release.apk`、许可证、对应提交链接和 SHA-256 校验文件。

## 图标与验收

- 个人定制放在 `app/src/release/res/`。普通桌面图标使用 AukDialer 的电话听筒轮廓、Pixel 风格蓝色 `#1A73E8` 和纯白底色 `#FFFFFF`，由启动器裁切圆形或其他自适应形状。
- 核对应用图标、圆形资源及 Manifest 中默认启用的桌面别名。当前默认别名是 `LauncherAlias_Violet`，也有独立图标资源。三处使用相同图案；其他可选配色沿用上游。Android 主题图标使用上游单色层，启用时由系统着色。
- 检查上游的构建、lint 和单测结果，以及个人工作流的签名验证与 APK 产物。安装验收使用 release APK，关闭启动器的主题图标检查蓝白配色，同时确认图标和标题栏没有 TEST 标识、设置中没有调试工具入口。
