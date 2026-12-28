<div align="center">

<img src=".github/assets/logo.svg" width="100" height="100" alt="AukDialer 标志">

# AukDialer 中文版

**用拨号键盘搜中文联系人。输入 `97` 找到“张三”，无需切换输入法。**

[下载测试版](https://github.com/azip52/AukDialer/actions/workflows/build-apk.yml) · [更新记录](CHANGELOG.md) · [贡献指南](CONTRIBUTING.md) · [开发交接](HANDOFF.md)

</div>

这是 [Victor-root/AukDialer](https://github.com/Victor-root/AukDialer) 的中文分支。应用免费开源，无广告、无跟踪，无须 Google 服务。拼音索引在手机上生成，查询时无须联网。

## 本分支新增功能

- **中文拼音 T9**。在拨号键盘上按首字母、全拼或两者混合搜索姓名、昵称和公司名。支持从名字中间的汉字开始、简繁汉字、多音字和中英文混排。
- **补全原词典的 525 个空缺**。20,903 个条目均可按键检索。524 个补充了有出处的汉语读音。“桛”采用日语读法 `kase`、`kasei` 作为检索别名。详见[词典说明](app/src/main/resources/pinyindb/NOTICE.txt)。
- **简体与繁体中文界面**。覆盖首次设置、拨号、联系人、通话、录音、语音信箱、通知、无障碍说明和调试工具。保留原有语言。应用默认跟随系统语言，Android 13 及以上也可在系统的应用语言设置中选择中文。
- **测试版使用正常外观**。桌面名称为“电话”，应用图标与页面标题不显示 TEST 标记。独立包名和调试工具仍保留。
- **自动构建**。每次推送到 `main` 都会运行单元测试、生成测试签名 APK 并发布构建产物。

> **维护者指定的开发署名**
> “本 fork 的新增功能完全由 GPT-6.3-Astra 实现。”
>
> 这段署名由维护者提供，范围限于本分支新增工作。上游应用、参考实现、字典和第三方组件仍归各自作者所有。

## 如何使用拼音拨号

在“设置 → 通话设置”中开启 **T9 拨号**，然后打开拨号键盘。可随时在音节中间停止输入，查看匹配的联系人。

| 联系人 | 想输入的字母 | 按键 | 匹配方式 |
| --- | --- | --- | --- |
| 张三 | ZS | `97` | 首字母 |
| 张三 | ZHANGSAN | `94264726` | 全拼 |
| 张三 | Z + SAN | `9726` | 混拼 |
| 张三 | SAN | `726` | 从名字开始 |
| 重庆 | CQ 或 ZQ | `27` 或 `97` | 匹配“重”的不同读音 |
| Tom张三 | TOM + ZS | `86697` | 中英文混排 |

关闭 T9 后，拨号键盘仍会匹配电话号码。多音字会尝试词典中的所有读音，可能会出现同键候选。词典范围以原表为准，未覆盖全部 Unicode 汉字。普通搜索框仍按文字或号码搜索。

## 获取 APK

1. 打开 [GitHub Actions](https://github.com/azip52/AukDialer/actions/workflows/build-apk.yml)，选择 `main` 上最近一次成功的构建。下载产物通常需要登录 GitHub。
2. 在运行页面底部的 **Artifacts** 中下载 **AukDialer-trial** 并解压。
3. 核对 `SHA256SUMS` 后，将 APK 复制到手机。压缩包内的 `SOURCE.txt` 指向本次构建的完整源码，`LICENSE` 为 GPLv3 许可原文。

测试包名为 `auk.dialer.vroot.test`，可与正式版 `auk.dialer.vroot` 共存。两者图标和名称相同，可通过应用信息中的版本后缀 `-test` 辨认。仅在准备接管通话时才将它设为默认电话应用。

**升级前请留意签名。** GitHub 的全新构建环境会生成新的调试密钥。签名不一致时，Android 会拒绝覆盖安装。卸载会清除应用私有数据，请先确认私密联系人和录音已妥善备份。

## 主要功能与界面

| 最近通话 | 联系人详情 | 来电界面 | 个性化 |
| --- | --- | --- | --- |
| ![最近通话](.github/assets/screenshots/recents-light.png) | ![联系人详情](.github/assets/screenshots/details-light.png) | ![来电界面](.github/assets/screenshots/incoming-light.png) | ![个性化](.github/assets/screenshots/custom-light.png) |
| ![深色最近通话](.github/assets/screenshots/recents-dark.png) | ![深色联系人详情](.github/assets/screenshots/details-dark.png) | ![深色来电界面](.github/assets/screenshots/incoming-dark.png) | ![深色个性化](.github/assets/screenshots/custom-dark.png) |

以上为上游界面示意图。应用支持自定义通话背景和接听方式、通话记录筛选、加密私密联系人、来电拦截、模拟来电和悬浮球。可以使用 Material You 动态配色或 20 种预设颜色，并调整图标、头像、振动和导航方式。

通话录音可通过 Shizuku 录制双方声音。使用前请确认当地法律和相关人员的同意要求。可视语音信箱仍在试验阶段，兼容性取决于运营商。遇到问题时，可从“设置 → 语音信箱 → 复制诊断信息”获取报告，分享前请先检查个人信息。

## 开发与反馈

项目处于 Alpha 阶段。欢迎提交可复现的问题、翻译改进和新功能建议。分享截图前，请先在设置中开启“截图模式”并检查画面。

- [贡献指南](CONTRIBUTING.md) · [翻译指南](TRANSLATING.md) · [开发交接与验证步骤](HANDOFF.md)
- [上游项目及作者支持方式](https://github.com/Victor-root/AukDialer#readme) · [上游正式版](https://github.com/Victor-root/AukDialer/releases)

## 项目来源与许可

本分支按 [GNU GPL 第 3 版](LICENSE) 发布。原项目由 [Victor-root](https://github.com/Victor-root) 维护，源自 [Grinch_](https://github.com/user-grinch) 在 Rivo 转为闭源前以 GPLv3 发布的代码。感谢上游开发者、翻译者和测试者。

拼音检索思路参考 [Emerald Dialer](https://github.com/HenriDellal/emerald-dialer) 和 handsomezhou 的 PinyinSearch。Kotlin 匹配器使用 pinyin4j 词典，并合入 [pinyin-data](https://github.com/mozillazg/pinyin-data) 等来源的补充读音。原始许可、数据版本和修改说明见[词典声明](app/src/main/resources/pinyindb/NOTICE.txt)。
