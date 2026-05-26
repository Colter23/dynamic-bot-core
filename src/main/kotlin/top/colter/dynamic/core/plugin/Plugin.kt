package top.colter.dynamic.core.plugin

import top.colter.dynamic.core.event.CommandResultEvent
import top.colter.dynamic.core.event.MessageEvent
import top.colter.dynamic.core.event.SubscriptionChangedEvent

public interface Plugin {
    public fun init()
    public fun start()
    public fun stop()
    public fun cleanup()
}

public interface DynamicSourcePlugin : Plugin {
    public suspend fun onSubscriptionChanged(event: SubscriptionChangedEvent) {}
}

public interface MessageSinkPlugin : Plugin {
    public suspend fun onMessage(event: MessageEvent) {}

    public suspend fun onCommandResult(event: CommandResultEvent) {}
}
