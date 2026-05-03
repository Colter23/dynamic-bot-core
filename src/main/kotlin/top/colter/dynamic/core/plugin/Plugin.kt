package top.colter.dynamic.core.plugin

import top.colter.dynamic.core.event.CommandEvent
import top.colter.dynamic.core.event.CommandResultEvent
import top.colter.dynamic.core.event.MessageEvent

public interface Plugin {
    public fun init()
    public fun start()
    public fun stop()
    public fun cleanup()
}

public interface PublisherPlugin : Plugin

public interface SubscriberPlugin : Plugin {
    public suspend fun onMessage(event: MessageEvent) {}

    public suspend fun onCommand(event: CommandEvent) {}

    public suspend fun onCommandResult(event: CommandResultEvent) {}
}
