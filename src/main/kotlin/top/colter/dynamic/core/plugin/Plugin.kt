package top.colter.dynamic.core.plugin

import top.colter.dynamic.core.data.SubscriberType
import top.colter.dynamic.core.event.CommandResultEvent
import top.colter.dynamic.core.event.MessageEvent
import top.colter.dynamic.core.event.SubscriptionChangedEvent

public data class MessageTargetCandidate(
    val platformId: String,
    val type: SubscriberType,
    val targetId: String,
    val name: String,
)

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
    public val targetPlatformId: String
        get() = ""

    public val supportedTargetTypes: Set<SubscriberType>
        get() = emptySet()

    public suspend fun onMessage(event: MessageEvent) {}

    public suspend fun onCommandResult(event: CommandResultEvent) {}

    public suspend fun listMessageTargets(type: SubscriberType? = null): List<MessageTargetCandidate> = emptyList()
}
