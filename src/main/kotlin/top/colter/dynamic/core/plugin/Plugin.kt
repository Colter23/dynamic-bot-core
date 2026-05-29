package top.colter.dynamic.core.plugin

import kotlinx.coroutines.CoroutineScope
import top.colter.dynamic.core.config.ConfigService
import top.colter.dynamic.core.data.TargetKind
import top.colter.dynamic.core.data.PlatformId
import top.colter.dynamic.core.data.TargetAddress
import top.colter.dynamic.core.event.CommandResultEvent
import top.colter.dynamic.core.event.EventBus
import top.colter.dynamic.core.event.MessageEvent
import top.colter.dynamic.core.event.SubscriptionChangedEvent
import top.colter.dynamic.core.task.TaskScheduler

public data class MessageTargetCandidate(
    val address: TargetAddress,
    val name: String,
)

public interface Plugin {
    public suspend fun onLoad(context: PluginContext) {}
    public suspend fun onStart() {}
    public suspend fun onStop() {}
    public suspend fun onUnload() {}
}

public data class PluginContext(
    val pluginId: String,
    val descriptor: PluginDescriptor,
    val eventBus: EventBus,
    val configService: ConfigService,
    val scope: CoroutineScope,
    val taskScheduler: TaskScheduler,
)

public interface PublisherSourcePlugin : Plugin {
    public val platformId: PlatformId

    public suspend fun onSubscriptionChanged(event: SubscriptionChangedEvent) {}
}

public interface MessageSinkPlugin : Plugin {
    public val platformId: PlatformId

    public val supportedTargetKinds: Set<TargetKind>
        get() = emptySet()

    public suspend fun onMessage(event: MessageEvent) {}

    public suspend fun onCommandResult(event: CommandResultEvent) {}

    public suspend fun listMessageTargets(kind: TargetKind? = null): List<MessageTargetCandidate> = emptyList()
}
