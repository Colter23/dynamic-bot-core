package top.colter.dynamic.core.plugin

public interface Plugin {
    public fun init()
    public fun start()
    public fun stop()
    public fun cleanup()
}

public interface PublisherPlugin : Plugin

public interface SubscriberPlugin : Plugin {
    public suspend fun onMessage(event: top.colter.dynamic.core.event.MessageEvent)
}
