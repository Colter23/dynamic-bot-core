# 插件开发指南

主项目会从 `plugins/` 目录加载受信任的 JVM 插件 JAR。插件运行在主进程内，插件 API 版本按主版本号判定兼容；官方插件建议直接填写当前 `CORE_PLUGIN_API_VERSION`。

当前 API 为 `4.0.0`。`CommandSpec`、`LinkPreview` 和 `LinkResolution.Dynamic` 的构造与复制方法已发生 JVM 二进制签名变更；旧 API 3 插件需要用当前 core 重新编译后更新 `apiVersion`，不能只修改插件描述文件。

## plugin.yml

插件 JAR 根目录必须包含 `plugin.yml`：

```yaml
id: onebot-gateway
name: OneBot 网关插件
version: 0.0.1
mainClass: top.colter.dynamic.onebot.OneBotGatewayPlugin
apiVersion: 4.0.0
description: 通过 OneBot 发送消息并接收入站消息。
author: dynamic-bot
```

能力由实现的接口推导，不需要在描述文件中声明能力列表。

通过后台官方目录分发的插件，Release 除 JAR 和 SHA-256 外，还需附带从该 JAR 导出的 `plugin.yml`。后台会先读取这个小文件确认插件 ID、版本和 API，再下载 JAR，并再次校验其内置描述。缺少描述文件的 Release 不会被当成兼容版本。

官方目录按 API 主版本选择发布源：`release.tagsByApiMajor` 为新主程序指定标签（如 `{"4":"latest"}`），`release.tag` 保留为旧主程序可识别的 API 3 标签。切换 API 时同步更新这两个配置，避免旧主程序下载到新 API 插件。

如果插件需要提供平台专属绘图资源，可以在 `plugin.yml` 中声明静态资源。主项目会按 `platformId + key` 解析，不会把插件资源路径写入动态或发布者数据：
```yaml
drawAssets:
  - platformId: bilibili
    key: default.header
    kind: DEFAULT_HEADER
    resourcePath: draw/bilibili/header/default.png
  - platformId: bilibili
    key: avatarBadge.official.individual
    kind: AVATAR_BADGE
    resourcePath: draw/bilibili/avatar-badge/official-individual.svg
    mimeType: image/svg+xml
```

发布者头像右下角角标使用 `PublisherInfo.avatarBadgeKey` 表达，例如 `avatarBadge.official.individual`；默认头图和 Logo 使用标准 key：`default.header`、`logo.primary`。

## 生命周期

所有插件实现 `Plugin` 或扩展接口：

1. `onLoad(context: PluginContext)`
2. `onStart()`
3. `onStop()`
4. `onUnload()`

`PluginContext` 提供：

- `pluginId` 和 `descriptor`
- `configService`：用户可编辑配置，文件位于 `config/{configId}.yml`
- `dataStore`：插件私有 YAML 状态，文件位于 `data/plugins/{pluginId}/{name}.yml`
- 插件专属 `CoroutineScope`
- 插件专属 `TaskScheduler`
- `sourceUpdatePublisher`
- `incomingMessagePublisher`
- `messagePublisher`
- `sourceStateStore`
- `subscriptionQueryService`

插件应把定时任务、网络连接和长时间工作挂到 context 提供的 scope 或 scheduler 上，便于主项目停止和重载。

平台网关插件收到平台消息后，不直接广播内部事件，也不自行判断命令；统一调用 `context.incomingMessagePublisher.publish(IncomingMessagePublishRequest(...))` 提交标准入站消息。
主项目会注入真实 `sourcePlugin`，并在入站消息管线中识别命令、链接和普通消息。普通业务插件如需主动发送消息，调用 `context.messagePublisher.sendText(...)` 或 `sendBatches(...)`，默认会按“交互回复”短期记录并同步发送，继续复用主项目路由、媒体交付、回执和失败记录。插件确实要发送长期业务消息时，应显式设置 `recordPolicy = MessageRecordPolicy.Durable`；如长期消息不需要失败重试，再额外设置 `retry = false`。

### 入站消息链路

平台网关插件只负责把平台事件映射为 `IncomingMessage`，再发布 `IncomingMessagePublishRequest`：

```kotlin
context.incomingMessagePublisher.publish(
    IncomingMessagePublishRequest(
        message = incomingMessage,
        traceId = platformMessageId,
        replyToMessageId = platformMessageId,
    )
)
```

`IncomingMessagePublishRequest` 不包含 `sourcePlugin`。主项目会按当前运行插件注入来源，插件不能伪造其他插件的来源。

`traceId` 只用于日志、追踪和串联一次处理过程；`replyToMessageId` 表示平台侧回复目标，例如 QQ/OneBot/QQ 官方机器人中的原始消息 ID。平台消息有稳定消息 ID 时，通常同时填入 `traceId` 和 `replyToMessageId`；如果没有，主项目会生成追踪 ID，并按请求值、消息 ID、追踪 ID 的顺序补齐回复目标。

入站管线会统一判断消息意图：

- `Command`：去掉开头的当前 Bot at 后，符合主项目命令前缀。
- `LinkText`：不是命令，且包含主项目支持解析的链接。
- `PlainText`：普通文本。
- `NonText`：没有可用文本，例如纯图片或未知段。

命令处理应实现 `CommandContributor`，不要在平台网关或普通入站消费者中再解析一套命令。入站事件总线只用于主项目观察和内部触发，不是插件提交消息的入口。

命令通过 `CommandSpec` 自我描述，其中 `category` 决定它在 `help` 里的分组：留空会归入「其它」，建议插件填写自己的分组名，不要占用主项目保留的分组（`订阅`、`链接`、`内容`、`过滤`、`管理`、`系统`）。主项目保留分组按固定顺序展示，插件分组按名称排序。

```kotlin
override val spec: CommandSpec = CommandSpec(
    path = listOf("translate", "list"),
    description = "查看翻译订阅",
    usage = "translate list",
    category = "翻译",
)
```

`IncomingMessageConsumerPlugin` 会收到 `IncomingMessageDispatchContext`。默认过滤器会接收 `PlainText` 和 `NonText`，但不会接收 `Command` 或 `LinkText`，避免普通自动回复、翻译等插件抢走命令和链接解析语义。确实需要观察这些消息时显式开启：

```kotlin
override val incomingMessageFilter = IncomingMessageFilter(
    receiveCommandMessages = true,
    receiveLinkMessages = true,
)
```

多 Bot 同时接收同一群消息时，普通消费者默认使用 `botDispatchPolicy = CANONICAL`：主项目会优先选择被明确 at 的 Bot；没有明确 at 时，使用消息路由里的主 Bot 账号；无法解析时才退回接收当前事件。插件确实需要观察每个 Bot 的入站副本时，可以显式设置 `IncomingBotDispatchPolicy.ALL_RECEIVERS`；只处理明确 at 当前 Bot 的消息时使用 `MENTIONED_ONLY`。

## 配置与私有数据

配置和插件私有状态都使用 YAML，但语义和路径不同：

- `ConfigService` 用于用户可编辑配置。实现 `ConfigurablePlugin` 后，配置会出现在后台配置页。
- `PluginDataStore` 用于插件运行态、缓存、内部映射等私有数据。它不进入后台配置页，也不需要表单 schema。
- 插件不应使用 `ConfigService` 存游标、缓存或临时状态。
- 规则列表、订阅列表等需要增删改查的业务数据，优先放在 `PluginDataStore` 或插件自己的仓储里，再通过插件后台页面管理；不要为了省页面开发把大量列表塞进配置表单。

示例：

```kotlin
val config = context.configService.loadOrCreate(pluginId) { MyConfig() }
context.configService.save(pluginId, config)

val state = context.dataStore.loadOrCreate("state") { MyState() }
context.dataStore.save("state", state.copy(lastSeen = "123"))
```

配置表单字段、校验错误和用户可见提示应使用中文。
配置结构变更时参考 `CONFIG_MIGRATION.md`：新增字段通常只需要默认值；字段改名、移动、合并或删除时追加 `ConfigMigration`。

## 主项目领域服务

`dynamic-bot-core` 只包含公共契约和数据模型，不包含 repository/table、插件加载器、事件总线、命令注册器、YAML 落盘实现或数据库实现。插件只依赖 `dynamic-bot-core:0.0.6` 时，从编译层面看不到主项目 runtime/storage 包。

插件不直接依赖 `top.colter.dynamic.core.repository.*`、`top.colter.dynamic.core.table.*`、`top.colter.dynamic.repository.*`、`top.colter.dynamic.table.*`、`top.colter.dynamic.plugin.*` 或 `top.colter.dynamic.event.*`。需要主项目领域状态时使用 context 中的窄服务：

- `sourceStateStore`：来源游标、直播状态等主链可观测来源状态。
- `subscriptionQueryService`：查询 active 发布者、订阅目标和订阅策略快照。来源插件需要按事件类型决定是否轮询时，应读取 `PublisherSubscribers.subscriptions` 中的 `SubscriptionPolicy`，不要只按“有订阅者”判断。

官方插件会通过测试禁止 `src/main` 和 `src/test` 直接 import runtime/storage 包。

## 来源插件

来源插件实现 `PublisherSourcePlugin`，并通过 `context.sourceUpdatePublisher.publish(...)` 把平台动态交给主项目：

```kotlin
val result = context.sourceUpdatePublisher.publish(
    SourceUpdatePublishRequest(
        sourcePlugin = context.pluginId,
        update = update,
    )
)
if (result.accepted) {
    // 推进平台游标或保存直播状态
}
```

返回状态：

- `ENQUEUED`：主项目已创建新投递。
- `DUPLICATE`：主项目已见过该消息，不需要重复发送。
- `IGNORED`：没有可投递目标、被过滤或消息为空。
- `FAILED`：主项目未能可靠接收，来源插件不应推进游标。

不要通过内部事件总线提交动态或消息。来源插件必须等待 `SourceUpdatePublisher.publish(...)` 的返回结果；只有结果不是 `FAILED` 时，才推进平台游标或保存已处理状态。

### 动态内容模型

`DynamicPayload` 使用有序 `blocks` 表达动态正文。来源插件应按平台原始展示顺序构造块，而不是把文字、媒体、转发分别塞进独立列表。

- 文字使用 `TextBlock(DynamicContent(...))`，富文本节点可表达表情、链接、@ 和话题。
- 图片组使用 `ImageGridBlock`。
- 视频、专栏、直播、商品、普通链接等统一使用 `MediaCardBlock(DynamicMediaCard(...), style)`；`style` 必须由来源插件明确给出，可选 `LARGE`、`SMALL`、`MINI`。
- 转发/引用使用 `RepostBlock`，其中 `embedded` 可携带已转换后的原动态。
- 附加卡片放在 `blocks` 末尾，并设置 `role = ADDITIONAL`。

## 消息出口插件

消息出口插件实现 `MessageSinkPlugin`。主项目会把每个目标拆成独立 `MessageSendRequest`，并只路由到唯一匹配的 active sink：

```kotlin
override suspend fun sendMessage(request: MessageSendRequest): MessageSendResult {
    return runCatching {
        // request.target 是本次投递的唯一目标
        // request.message.batches 是需要发送的消息链
        // request.replyToMessageId 是平台回复目标，不需要再塞进 MessageContent.Reply
        MessageSendResult.sent()
    }.getOrElse {
        MessageSendResult.failed(it.message ?: "消息发送失败")
    }
}
```

发送结果：

- `MessageSendResult.Sent(receipts)`：主项目标记 delivery 为 `SENT`，并记录平台回执。
- `MessageSendResult.PartiallySent(receipts, reason)`：主项目记录已有回执，但不会继续切换路线或重试，避免重复发送。
- `MessageSendResult.Failed(reason, retryable = true)`：主项目按消息记录策略和投递配置决定是否重试。
- `MessageSendResult.Failed(reason, retryable = false)`：主项目直接标记为终态失败。

出口插件不再直接调用 `MessageDeliveryRepository`。普通消息、命令回复、系统通知、解析进度提示都由主项目统一发布，再通过 `MessageSendRequest` 进入出口插件。消息是否完整持久化由 `MessageRecordPolicy` 决定：`DURABLE` 进入 outbox 并可重试，`TRANSIENT` 短期记录和保留回执，`EPHEMERAL` 只即时发送不入库。

如平台支持撤回消息，可实现 `recallMessage(MessageRecallRequest)`；不支持的平台保持默认 `MessageRecallResult.Unsupported` 即可。`MessageSinkSendReceipt.sinkMessageId` 会被主项目用于后续 best-effort 撤回。

## 其他扩展接口

- `PublisherLookupPlugin`：按平台外部 ID 获取发布者信息。
- `PublisherFollowPlugin`：查询、关注、取消关注发布者。
- `PublisherLoginProvider`：提供 Cookie 或二维码登录。
- `LinkResolver`：解析平台链接，可返回动态更新、预览卡片或直接消息。
- `IncomingMessageConsumerPlugin`：监听 QQ/其他平台的入站消息上下文，可读取标准段、原始 payload、来源插件、追踪 ID、回复目标和管线识别出的消息意图；默认不接收命令和可解析链接消息。
- `PluginAdminPageProvider`：提供插件自己的后台页面入口。
- `PluginAdminApiProvider`：提供插件后台页面调用的插件私有 API。
- `CommandContributor`：贡献命令处理器。
- `ConfigurablePlugin`：暴露用户可编辑配置表单。

### 插件后台页面

插件可以实现 `PluginAdminPageProvider`，把 JAR 内的静态 Web 资源挂到主项目后台标签栏中。主项目只负责鉴权、资源托管和把请求转交给插件，不允许插件直接注册 Ktor 路由。

```kotlin
class TranslatePlugin : PluginAdminPageProvider, PluginAdminApiProvider {
    override val adminPages = listOf(
        PluginAdminPageDescriptor(
            id = "rules",
            title = "翻译规则",
            subtitle = "管理群聊翻译订阅",
            navGroup = "插件功能",
            navIcon = "译",
            resourceRoot = "web",
            entryHtml = "index.html",
            entryScript = "index.js",
        )
    )

    override suspend fun handleAdminApi(request: PluginAdminApiRequest): PluginAdminApiResponse {
        return when (request.method to request.path) {
            "GET" to "rules" -> PluginAdminApiResponse.ok(loadRulesJson())
            "POST" to "rules" -> {
                saveRule(request.body)
                PluginAdminApiResponse.ok()
            }
            else -> PluginAdminApiResponse.notFound("接口不存在：${request.path}")
        }
    }
}
```

资源目录相对于插件 JAR 根目录，例如上面的页面需要包含：

```text
web/index.html
web/index.js
```

前端脚本使用和主项目页面相同的模块形式，导出 `mount(ctx)`。插件私有 API 通过 `ctx.pluginAdminApi(...)` 调用，路径会自动路由到当前插件，不需要手写插件 ID。

```js
export async function mount(ctx) {
  const rules = await ctx.pluginAdminApi("rules");

  await ctx.pluginAdminApi("rules", {
    method: "POST",
    body: JSON.stringify({ groupId: "123456", userId: "7890" }),
  });
}
```

后台页面默认只在插件处于 `ACTIVE` 状态时显示和访问。`PluginAdminPageDescriptor` 会校验页面 ID、资源目录和入口文件路径，资源路径不能包含空段、`.` 或 `..`。页面运行在主项目后台的同一 DOM 中，应避免污染全局变量和样式；插件数据仍由插件自己通过 `PluginDataStore` 或私有仓储管理。

### 普通消息插件示例

```kotlin
class EchoPlugin : IncomingMessageConsumerPlugin {
    private lateinit var context: PluginContext

    override suspend fun onLoad(context: PluginContext) {
        this.context = context
    }

    override suspend fun onIncomingMessage(dispatch: IncomingMessageDispatchContext) {
        val message = dispatch.message
        if (!message.text.contains("ping", ignoreCase = true)) return
        context.messagePublisher.sendText(
            target = message.target,
            text = "pong",
            options = PluginMessagePublishOptions(
                retry = false,
                expiresInSeconds = 60,
            ),
        )
    }
}
```

`dispatch.rawText` 是主项目用于命令和链接识别的规范化文本，例如群聊开头 at 当前 Bot 时会先去掉这个 at。`dispatch.intent` 可区分命令、链接文本、普通文本和非文本消息。
`IncomingMessage.rawPayload` 是平台原始事件字符串，例如 OneBot 插件会填入 `onebot-v11-json` 格式；通用插件应优先使用 `text`、`segments`、`target` 等标准字段，只有需要平台私有字段时再解析 raw。
`PluginMessagePublishOptions` 默认适合翻译、自动回复等实时性强的消息：`kind = INTERACTION_REPLY`，`recordPolicy = TRANSIENT`，主项目会尝试发送一次并保留短期记录，失败后不会进入长期重试队列。`retry = null` 表示按记录策略决定是否重试；`expiresInSeconds` 可进一步限制消息有效期，避免出口长时间不可用后再补发过期回复。

## 构建

官方插件项目提供 `fatJar` 任务。构建后把 JAR 放入主项目运行目录的 `plugins/`，启动主项目即可加载。
