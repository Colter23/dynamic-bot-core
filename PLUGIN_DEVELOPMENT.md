# Plugin Development Guide

## 1. Overview
The main application loads plugin JAR files from the `plugins/` directory.

Plugins declare capabilities instead of a single type:
- `DYNAMIC_SOURCE`: detects source updates such as dynamics or live-state changes on non-IM platforms and emits `SourceUpdateEvent`.
- `MESSAGE_SINK`: consumes outgoing `MessageEvent` and `CommandResultEvent` for IM platforms.
- `COMMAND_CONTRIBUTOR`: contributes command handlers to the main command registry.
- `LINK_RESOLVER`: parses platform links and resolves them into dynamic payloads on demand.

This keeps platform adapters small: IM plugins convert incoming text to raw `CommandEvent`, while the main application owns command prefix parsing and permission checks.

## 2. plugin.yml
Each plugin JAR must contain `plugin.yml` in the root of JAR resources.

Required fields:
- `id`: unique plugin id.
- `name`: plugin display name.
- `version`: plugin version.
- `mainClass`: fully-qualified main class.
- `capabilities`: one or more values from `DYNAMIC_SOURCE`, `MESSAGE_SINK`, `COMMAND_CONTRIBUTOR`.

Optional fields:
- `apiVersion`: plugin API version, defaults to `2.3.0`.
- `description`
- `author`

Example:
```yaml
id: onebot-gateway
name: OneBot Gateway Plugin
version: 0.0.1
mainClass: top.colter.dynamic.onebot.OneBotGatewayPlugin
capabilities:
  - MESSAGE_SINK
apiVersion: 2.3.0
```

Version policy:
- `apiVersion` must use semantic version format `major.minor.patch`.
- Current core accepts `major=2` only.

## 3. Lifecycle
All plugins implement `Plugin` lifecycle:
1. `init()`
2. `start()`
3. `stop()`
4. `cleanup()`

Lifecycle requirements:
- `start()` and `stop()` must be idempotent.
- Exceptions in plugin logic must be handled and logged; do not crash the process.
- `stop()`/`cleanup()` must release resources such as threads, timers, and IO handles.

## 4. Capability Contracts
`DYNAMIC_SOURCE` plugins implement `DynamicSourcePlugin`. Platform source plugins that support user profile lookup, follow state, or login can implement `PlatformPublisherPlugin`.

`MESSAGE_SINK` plugins implement `MessageSinkPlugin` and receive:
- `onMessage(MessageEvent)` for rendered dynamic messages.
- `onCommandResult(CommandResultEvent)` for command replies.

Incoming IM text should be broadcast as `CommandEvent` with raw text and sender context. Do not parse the command prefix or decide admin permissions in the sink plugin.

`COMMAND_CONTRIBUTOR` plugins implement `CommandContributor`; the manager registers contributed handlers under the plugin id and unregisters them on stop.

## 5. Command And Permission Model
The main application owns command configuration:
- command prefix
- permission rules
- command registry and dispatch

Command handlers receive `CommandInvocation`, which already contains matched path, arguments, sender context, and resolved role. A handler should declare its minimum role in `CommandSpec.requiredRole`.

Permission rules are configured in the main config, for example:
```yaml
command:
  prefix: /db
  permissions:
    - platform: onebot
      senderId: "123456"
      role: ADMIN
```

`platform`, `chatId`, and `senderId` support `*` as a wildcard. `chatType` may be omitted to match all chat types.

## 6. Threading And Event Model
- Event delivery is asynchronous.
- `MESSAGE_SINK` handlers run with bounded concurrency.
- Sinks start before sources so outputs are ready before source polling begins.
- Sources stop before sinks during shutdown.
- Plugins should avoid long blocking calls on default dispatchers; use dedicated IO dispatching if needed.

## 7. Core Config Service
Core provides YAML config service for plugins:
- config path: `config/<pluginId>.yml`
- first `loadOrCreate` will auto-generate file using defaults
- plugin ID supports `[a-zA-Z0-9._-]` only

Main API:
- `DefaultConfigService.loadOrCreate<T>(pluginId) { DefaultConfig() }`
- `DefaultConfigService.save(pluginId, configObj, ConfigClass::class)`
- `DefaultConfigService.reload(pluginId, ConfigClass::class)`
- `DefaultConfigService.exists(pluginId)`

## 8. Isolation And Observability
- A single plugin failure should not affect other plugins.
- Log with stable fields where possible: `pluginId`, `capabilities`, `state`, `eventId`, `action`.

## 9. Build And Deploy
1. Build plugin as JAR.
2. Copy JAR into main-app `plugins/` directory.
3. Start main-app; it scans and loads all plugins automatically.
