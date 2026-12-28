# AukDialer 中文分支开发交接

更新于 2026-12-28，供下一位开发者或 AI 助手接手。先读 [README](README.md) 了解用户体验，再按本页复现构建和测试。

## 当前状态

- 目标仓库为 [azip52/AukDialer](https://github.com/azip52/AukDialer)，分支为 `main`。本次按维护者要求直接推送，未创建 PR。后续交付范围以当次任务为准，开始前先检查工作树及远端。
- [Victor-root/AukDialer](https://github.com/Victor-root/AukDialer) 是上游。本分支从 `e9c4387` 开始增加功能。独立参考仓库 [azip52/emerald-dialer](https://github.com/azip52/emerald-dialer) 的 `master` 在 `e21ad03`，仅供查阅，构建时无须依赖它。
- [f437dd4](https://github.com/azip52/AukDialer/commit/f437dd4) 首次接入拼音 T9。本次补齐了词典空缺，新增简繁中文，移除了标题和图标的 TEST 标记，并更新了文档与测试。
- 产品目前处于 `0.9.8-alpha` 系列。以 [app/build.gradle](app/build.gradle) 为准，版本号随构建时间递增，不能用版本名称判断是否来自同一提交。

## 代码入口

| 任务 | 入口及约束 |
| --- | --- |
| 拨号盘 | [Dialpad.kt](app/src/main/java/auk/dialer/vroot/view/screen/Dialpad.kt) 读取 `KEY_T9_DIALING`，调用 `matchesDialled`，最多显示 50 条候选。 |
| 联系人索引 | [ContactsViewModel.kt](app/src/main/java/auk/dialer/vroot/controller/ContactsViewModel.kt) 在 `Dispatchers.Default` 上生成 [SearchableContact](app/src/main/java/auk/dialer/vroot/controller/util/ContactSearch.kt)。号码先匹配，关闭 T9 后跳过文字索引。姓名、昵称和公司分开处理。 |
| 拼音算法 | [PinyinKeys.kt](app/src/main/java/auk/dialer/vroot/controller/util/PinyinKeys.kt) 首次遇到汉字时加载词典。每个字保留全拼和首字母的按键组合，倒序动态规划匹配，不展开多音字的笛卡尔积。普通文字搜索走独立的 `matches`。 |
| 词典 | [unicode_to_hanyu_pinyin.txt](app/src/main/resources/pinyindb/unicode_to_hanyu_pinyin.txt) 是 Java 资源。保留 [NOTICE.txt](app/src/main/resources/pinyindb/NOTICE.txt) 的来源与许可。更改后核对 R8 构建的 APK 中仍有两个文件。 |
| 本地化 | [翻译指南](TRANSLATING.md) 列出正式和调试资源。默认英文，简体为 `values-zh-rCN`，繁体为 `values-b+zh+Hant`。仓库内语言列表由 Android Gradle 插件生成。 |
| 桌面及标题 | [AukTopBarTitle.kt](app/src/main/java/auk/dialer/vroot/view/components/AukTopBarTitle.kt) 负责页面标题。trial 继承 main 的应用名和深浅色图标。合入上游时避免重新引入 `app/src/trial/res` 下的带标记资源。设置中的“调试”提示仍有用途。 |
| 仓库链接 | [Constants.kt](app/src/main/java/auk/dialer/vroot/Constants.kt) 指向本分支。关于页保留原作者资料，更新入口打开本分支工作流。 |

### 词典边界

原表包括 U+3007 和 U+4E00 至 U+9FA5，共 20,903 字。曾缺失的 525 字中，518 字使用 pinyin-data，6 字有其他汉语读音资料，“桛”使用日语检索别名。当前共 23,349 条读音及别名。声调不参与按键计算，ü 和 v 均落在 8 键。生僻字未收录时会中断当前匹配，后面的汉字仍可作为起点。

如要扩展到其他 Unicode 区段，需要同时检查 `isHan`、按码位分配的表、UTF-16 代理对和测试覆盖。不要只在文本表末尾追加超出数组范围的码位。参考项目中的 Java 匹配代码没有直接并入本分支。

## 复现构建

使用仓库自带的 Gradle Wrapper。CI 使用 Temurin 21，Android SDK 平台为 `android-37.2`。本地可用 Android Studio 自带的 JDK。通过 `ANDROID_HOME` 或未被跟踪的 `local.properties` 设置 SDK 路径。

```powershell
git status -sb
git remote -v
git log -4 --oneline
.\gradlew.bat :app:testDebugUnitTest :app:assembleTrial
```

Linux 或 macOS 下使用 `./gradlew`。这个项目没有 `testTrialUnitTest`，共享单元测试由 debug 变体运行。测试报告位于 `app/build/reports/tests/testDebugUnitTest/index.html`，测试 APK 位于 `app/build/outputs/apk/trial/`。

[自动构建](.github/workflows/build-apk.yml) 由推送到 `main` 或手动触发。构建产物为 `AukDialer-trial`。下载时确认运行记录的提交与 `SOURCE.txt` 指向同一版本，并核对 `SHA256SUMS`。CI 使用临时 Android 调试密钥。本机构建若配置了发布密钥，会继承上游的签名逻辑。签名不同会导致覆盖安装失败，卸载可能丢失私密联系人和录音。

## 回归检查

本次本地执行 32 项 JVM 测试全部通过，已生成 trial APK，检查过签名、简繁中文应用名、词典和声明文件。没有在用户手机上安装应用，真实通话和界面布局仍需单独验证。

- [ContactSearchTest](app/src/test/java/auk/dialer/vroot/controller/util/ContactSearchTest.kt) 覆盖词典每个读音、多音字、外文混排、号码回退和长姓名。
- [ChineseResourcesTest](app/src/test/java/auk/dialer/vroot/ChineseResourcesTest.kt) 分别检查两套中文的资源名、资源类型、复数、数组、占位符和换行。当前各有 835 项常规资源、60 项调试资源。
- 在获得真机测试授权后，用虚构联系人“张三”检查 `97`、`94264726`、`9726`，用“重庆”检查 `27`、`97`。关闭 T9 后，仍应能查号码。验证简繁切换、字号放大、深浅色图标、通知、锁屏和双卡布局。
- 开发者日志、协议字段、系统错误和第三方名称可能保留原文。不要提交个人通讯录、真实号码、诊断附件、密钥或本地环境文件。

## 仅传送 APK 时

先确认设备和下载文件名，保留此前的构建。将下方示例中的设备序列号、APK 路径和提交短号替换为实际值。不要在文档或提交中记录真实设备标识。

```powershell
adb devices -l
Get-FileHash -Algorithm SHA256 -LiteralPath .\AukDialer-trial.apk
adb -s SERIAL push .\AukDialer-trial.apk /sdcard/Download/AukDialer-SHORT_SHA.apk
adb -s SERIAL shell sha256sum /sdcard/Download/AukDialer-SHORT_SHA.apk
```

本机和设备的 SHA-256 应一致。传文件无需安装 APK、更改默认拨号应用或读取联系人。
