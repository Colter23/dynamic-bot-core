# Plugin Development Guide

## 1. Overview
The main application loads trusted in-process plugin JAR files from the `plugins/` directory.

The plugin system is intentionally lightweight:
- no sandbox or process isolation
- no plugin dependency resolver
- no hand-written capability list in `plugin.yml`

Capabilities are inferred at runtime from implemented interfaces:
- `PUBLISHER_SOURCE`: implements `PublisherSourcePlugin`
- `PUBLISHER_LOOKUP`: implements `PublisherLookupPlugin`
- `PUBLISHER_FOLLOW`: implements `PublisherFollowPlugin`
- `PUBLISHER_LOGIN`: implements `PublisherLoginProvider`
- `MESSAGE_SINK`: implements `MessageSinkPlugin`
- `COMMAND_CONTRIBUTOR`: implements `CommandContributor`
- `LINK_RESOLVER`: implements `DynamicLinkResolver`
- `CONFIGURABLE`: implements `ConfigurablePlugin`

This keeps plugin descriptors as metadata only, and keeps behavior coupled to actual code contracts.

## 2. plugin.yml
Each plugin JAR must contain `plugin.yml` in the root of JAR resources.

Required fields:
- `id`: unique plugin id.
- `name`: plugin display name.
- `version`: plugin version.
- `mainClass`: fully-qualified main class.
- `apiVersion`: exact core plugin API version. Current value: `3.0.0`.

Optional fields:
- `description`
- `author`

Example:
```yaml
id: onebot-gateway
name: OneBot Gateway Plugin
version: 0.0.1
mainClass: top.colter.dynamic.onebot.OneBotGatewayPlugin
apiVersion: 3.0.0
description: OneBot message sink and command gateway
author: dynamic-bot
```

Version policy:
- `apiVersion` must exactly match the core `CORE_PLUGIN_API_VERSION`.
- Official plugins and core are released together, so no compatibility shim is kept during development.

## 3. Lifecycle And Context
Every plugin implements `Plugin` directly or through one of the plugin extension interfaces.

Lifecycle methods are suspend functions and default to no-op:
1. `onLoad(context: PluginContext)`
2. `onStart()`
3. `onStop()`
4. `onUnload()`

`PluginContext` provides:
- `pluginId`
- `descriptor`
- injectable `EventBus`
- `ConfigService`
- plugin-owned `CoroutineScope`
- plugin-owned `TaskScheduler`

Plugins should use the context instead of hard-coding their plugin id or directly depending on global services.

Lifecycle requirements:
- `onStart()` and `onStop()` should be idempotent.
- `onStop()`/`onUnload()` must release resources such as threads, timers, sockets, and file handles.
- Long-running plugin work should run in the plugin scope or scheduler so the manager can drain or cancel it.

## 4. Extension Contracts
Publisher/source plugins can implement only the interfaces they need:
- `PublisherSourcePlugin`: receives subscription change events for its `platformId`.
- `PublisherLookupPlugin`: fetches `PublisherInfo` by external user id.
- `PublisherFollowPlugin`: checks/follows/unfollows publishers.
- `PublisherLoginProvider`: exposes cookie or QR login methods.

Message sink plugins implement `MessageSinkPlugin`:
- `platformId`: target platform id, for example `onebot`.
- `supportedTargetKinds`: supported `TargetKind` values.
- `listMessageTargets(kind)`: returns `MessageTargetCandidate(address: TargetAddress, name: String)`.
- `onMessage(MessageEvent)`: sends rendered dynamic messages.
- `onCommandResult(CommandResultEvent)`: sends command replies.

Incoming IM text should be broadcast as `CommandEvent` with raw text and a `CommandContext` based on `TargetAddress`. Sink plugins should not parse command prefixes or decide admin permissions.

Command plugins implement `CommandContributor`. The manager registers contributed handlers under the plugin id and unregisters them on stop or start rollback.

Link resolver plugins implement `DynamicLinkResolver`. The main application asks active resolvers to parse and resolve platform dynamic links.

## 5. Command And Permission Model
The main application owns command configuration:
- command prefix
- permission rules
- command registry and dispatch

命令处理器接收 `CommandInvocation`，其中包含匹配路径、参数、发送者 ID、目标地址和已解析角色。处理器应在 `CommandSpec.requiredRole` 声明最低角色。

权限规则在主配置中声明，例如：
```yaml
command:
  prefix: /db
  permissions:
    - platformId: onebot
      targetKind: GROUP
      targetId: "100123"
      scopeId: "*"
      threadId: "*"
      accountId: "*"
      senderId: "123456"
      role: ADMIN
```

`platformId`、`targetId`、`scopeId`、`threadId`、`accountId` 和 `senderId` 支持 `*` 通配；`targetKind` 可省略以匹配所有目标类型。

## 6. Threading And Event Model
- `EventBus` 必须显式注入，不提供全局默认总线。
- 事件分发是异步的。
- 消息后端处理器使用有界并发。
- 后端先于来源插件启动，确保来源轮询开始前输出端已经就绪。
- 关闭时来源插件先于后端停止。
- stop/unload 完成前，管理器会先将插件移出 active 集合，并在配置的 drain 超时时间内等待未完成回调。

插件应避免在默认调度器上执行长时间阻塞调用；需要定时任务时使用 `PluginContext.taskScheduler`。

## 7. Core Config Service
core 为插件提供 YAML 配置服务：
- 配置路径：`config/<pluginId>.yml`
- 首次 `loadOrCreate` 会按默认值自动生成文件
- 插件 ID 仅支持 `[a-zA-Z0-9._-]`

请使用 `PluginContext` 提供的 `ConfigService`：
- `context.configService.loadOrCreate<T>(pluginId) { DefaultConfig() }`
- `context.configService.save(pluginId, configObj)`
- `context.configService.reload(pluginId, ConfigClass::class)`
- `context.configService.exists(pluginId)`

## 8. Isolation And Observability
- Plugins are trusted JVM code running in-process.
- A plugin failure should move that plugin to `FAILED` without crashing unrelated plugins.
- Log with stable fields where possible: `pluginId`, `capabilities`, `state`, `eventId`, `action`.

## 9. Build And Deploy
1. Build plugin as JAR.
2. Copy JAR into main-app `plugins/` directory.
3. Start main-app; it scans and loads all plugins automatically.
