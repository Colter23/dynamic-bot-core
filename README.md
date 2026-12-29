# dynamic-bot-core

dynamic-bot-core 是 dynamic-bot 的公共依赖库。普通用户通常不需要单独安装它；主程序和插件会在构建时依赖它。

主项目：[dynamic-bot](https://github.com/Colter23/dynamic-bot)

如果你只是使用 dynamic-bot，请优先阅读主项目和插件 README。

## 它是什么

core 提供主程序和插件之间共享的基础能力，例如：

- 动态、直播、消息、媒体、订阅等通用数据模型。
- 插件生命周期和插件能力接口。
- 插件配置表单。
- 插件私有数据存储接口。
- 命令、入站消息、链接解析和消息发送相关接口。
- 配置迁移和任务调度相关接口。

它的作用是让不同插件可以用同一套格式和主程序沟通。
入站消息采用单入口模型：平台网关插件只发布标准 `IncomingMessagePublishRequest`，主程序统一注入来源、识别命令、识别链接，再把过滤后的上下文交给普通消息消费者。

## 谁会用到

- 主程序开发者。
- 官方插件开发者。
- 想自己写插件的用户。
- 需要调试插件兼容性的维护者。

只安装和使用现成插件时，一般不需要直接操作 core。

## 构建

```powershell
.\gradlew.bat test
```

发布到本机 Maven 仓库：

```powershell
.\gradlew.bat publishToMavenLocal
```

本地开发插件时，如果插件依赖的是本地 core 版本，通常需要先执行上面的发布命令。

## 当前坐标

```text
top.colter.dynamic:dynamic-bot-core:0.0.10
```

插件的 `plugin.yml` 里还会声明插件 API 版本。主程序加载插件时会检查版本是否匹配。

`MediaRef.previewUri` 和发布者资料补全后的 `preparePublisherForDrawing` 钩子自 core 0.0.7 提供。使用这些能力的插件需要配套更新主程序；已有插件可继续使用原有的媒体构造器和默认绘图行为。

core `0.0.10` 新增 `MessageTemplateProvider`。使用新模板接口的插件需声明 API `8.0.0`。插件可为订阅推送、链接解析和最新动态查询声明类型、默认模板与专属字段。使用 `withTemplate` 返回的副本传递模板类型和字段，`__template` 是保留的元数据键。

core `0.0.9` 新增消息格式声明 `MessageFormatProvider`、富文本片段 `MessageTextRun` 和按钮限制。使用这些接口的插件需要声明 API `7.0.0`，并搭配支持 API 7 的主程序。已有 API 5、6 插件可继续使用普通消息，无需重新编译。

格式 ID 标识发送格式，`MessageTemplateSyntax` 决定模板按普通文字还是通用富文本解析。插件通过 `supportsVideo`、`automaticRichText` 和 `buttonLimits` 声明视频混排、自动排版和按钮限制。同一格式 ID 应使用一致的语法；内置 `markdown` 固定为富文本。

core `0.0.8` 新增引用消息内容接口 `QuotedMessageContentProvider`，并区分平台引用 ID 与发送消息 ID。使用新增接口的插件应声明 API `6.0.0`，搭配主程序 `0.0.12` 或兼容后续版本。已有 API 5 插件无需仅为此重新编译。

## 许可证

本项目使用 Apache License 2.0，详见 [LICENSE](LICENSE)。

## 插件开发

想写插件可以先看：

- [插件开发指南](PLUGIN_DEVELOPMENT.md)
- [配置迁移指南](CONFIG_MIGRATION.md)

第一版插件建议先做得小一些，只实现自己需要的能力。比如：

- 只做一个内容来源插件。
- 只做一个消息发送插件。
- 只监听过滤后的入站消息并回复。
- 只提供一个插件后台页面。

## 注意事项

- core 不包含具体平台 SDK。
- core 不包含数据库实现。
- core 不包含 Web 后台实现。
- core 不应该出现 Bilibili、微博、OneBot 等平台专属逻辑。

这些内容属于主程序或具体插件。
