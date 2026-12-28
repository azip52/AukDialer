# 翻译指南

AukDialer 使用 Android 资源选择语言。未翻译的资源会回退到默认英文。系统应用语言清单由 Gradle 自动生成，默认语言在 [resources.properties](app/src/main/res/resources.properties) 中声明。

| 资源 | 默认英文 | 简体中文 | 繁体中文 |
| --- | --- | --- | --- |
| 正式界面 | [strings.xml](app/src/main/res/values/strings.xml) | [简体](app/src/main/res/values-zh-rCN/strings.xml) | [繁体](app/src/main/res/values-b+zh+Hant/strings.xml) |
| 调试工具 | [strings_debug.xml](app/src/main/res/values/strings_debug.xml) | [简体](app/src/main/res/values-zh-rCN/strings_debug.xml) | [繁体](app/src/main/res/values-b+zh+Hant/strings_debug.xml) |

## 修改界面文字

1. 从默认资源找到对应的 `name`，在目标语言的同名文件中修改。新增语言时，可参考 `values-de-rDE` 或 `values-pl-rPL` 的目录结构。保留 XML 的元素名、资源名和引用关系。
2. 保留 `%1$s`、`%2$d`、`%d`、`%%`、`\n` 等占位符、换行和必要的转义。调整语序时，带编号的参数可随译文移动。不要翻译标为 `translatable="false"` 的条目。
3. 中文复数使用 `quantity="other"`。颜色数组中的顺序对应界面选项，请保留 20 项及它们的顺序。
4. 中文术语应符合各地区的习惯，例如“联系人／聯絡人”“运营商／電信業者”。本次繁体译文以 OpenCC 辅助转换并调整用词。后续更新请逐项校对，避免批量转换覆盖人工修订。
5. 正文、无障碍说明、通知和调试提示均使用字符串资源。Compose 使用 `stringResource`，非 Compose 代码通过 `context.getString` 取值。协议字段、日志标识和外部服务返回的原始错误需保持可诊断性。

## 验证

```shell
./gradlew :app:testDebugUnitTest --tests "auk.dialer.vroot.ChineseResourcesTest"
```

该测试检查两套中文资源是否包含全部可翻译条目，并比对格式参数、换行及数组长度。再运行 `./gradlew :app:assembleTrial` 检查资源编译和打包。

可在 Android 13 及以上系统的应用语言设置中依次切换简体中文、繁体中文和英语。检查大字体、深色模式、横屏、双卡场景以及通知的显示效果。Windows 用户请将命令中的 `./gradlew` 换成 `.\gradlew.bat`。
