package top.colter.dynamic.core.plugin

import top.colter.dynamic.core.event.CommandResultEvent
import top.colter.dynamic.core.event.MessageEvent

public interface Plugin {
    public fun init()
    public fun start()
    public fun stop()
    public fun cleanup()
}

public interface DynamicSourcePlugin : Plugin

public interface MessageSinkPlugin : Plugin {
    public suspend fun onMessage(event: MessageEvent) {}

    public suspend fun onCommandResult(event: CommandResultEvent) {}
}
