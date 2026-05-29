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

Command handlers receive `CommandInvocation`, which contains matched path, arguments, sender id, target address, and resolved role. A handler should declare its minimum role in `CommandSpec.requiredRole`.

Permission rules are configured in the main config, for example:
```yaml
command:
  prefix: /db
  permissions:
    - platform: onebot
      chatType: GROUP
      chatId: "100123"
      senderId: "123456"
      role: ADMIN
```

`platform`, `chatId`, and `senderId` support `*` as a wildcard. `chatType` may be omitted to match all target kinds.

## 6. Threading And Event Model
- `EventBus` is injectable. `EventBus.global` exists only as a default convenience.
- Event delivery is asynchronous.
- Message sink handlers run with bounded concurrency.
- Sinks start before sources so outputs are ready before source polling begins.
- Sources stop before sinks during shutdown.
- Before stop/unload completes, the manager removes the plugin from active dispatch and waits for in-flight callbacks up to the configured drain timeout.

Plugins should avoid long blocking calls on default dispatchers; use their context scheduler or dedicated IO dispatching where needed.

## 7. Core Config Service
Core provides YAML config service for plugins:
- config path: `config/<pluginId>.yml`
- first `loadOrCreate` will auto-generate file using defaults
- plugin ID supports `[a-zA-Z0-9._-]` only

Use the `ConfigService` from `PluginContext`:
- `context.configService.loadOrCreate<T>(pluginId) { DefaultConfig() }`
- `context.configService.save(pluginId, configObj, ConfigClass::class)`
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
