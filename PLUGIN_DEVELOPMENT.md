# Plugin Development Guide

## 1. Overview
The main application loads plugin JAR files from the `plugins/` directory.

Supported plugin types:
- `PUBLISHER`: implements `PublisherPlugin` and emits `DynamicEvent`.
- `SUBSCRIBER`: implements `SubscriberPlugin` and consumes `MessageEvent`.

## 2. plugin.yml
Each plugin JAR must contain `plugin.yml` in the root of JAR resources.

Required fields:
- `id`: unique plugin id.
- `name`: plugin display name.
- `version`: plugin version.
- `mainClass`: fully-qualified main class.
- `type`: `PUBLISHER` or `SUBSCRIBER`.

Optional fields:
- `apiVersion`: plugin API version, defaults to `1.1.0`.
- `description`
- `author`

Version policy:
- `apiVersion` must use semantic version format `major.minor.patch`.
- Current core accepts `major=1` only.

## 3. Lifecycle
All plugins implement `Plugin` lifecycle:
1. `init()`
2. `start()`
3. `stop()`
4. `cleanup()`

Lifecycle requirements:
- `start()` and `stop()` must be idempotent.
- Exceptions in plugin logic must be handled and logged; do not crash the process.
- `stop()`/`cleanup()` must release resources (threads, timers, IO handles).

## 4. Threading and event model
- Event delivery is asynchronous.
- `SubscriberPlugin` handlers run with bounded concurrency.
- Plugins should avoid long blocking calls on default dispatchers; use dedicated IO dispatching if needed.

## 5. Isolation and observability
- A single plugin failure should not affect other plugins.
- Log with stable fields where possible: `pluginId`, `type`, `state`, `eventId`, `action`.

## 6. Build and deploy
1. Build plugin as JAR.
2. Copy JAR into main-app `plugins/` directory.
3. Start main-app; it scans and loads all plugins automatically.
