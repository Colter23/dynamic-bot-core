package top.colter.dynamic.core.plugin

import kotlinx.coroutines.CoroutineScope
import top.colter.dynamic.core.command.CommandPublisher
import top.colter.dynamic.core.config.ConfigService
import top.colter.dynamic.core.config.PluginDataStore
import top.colter.dynamic.core.data.CommandTarget
import top.colter.dynamic.core.data.MediaRef
import top.colter.dynamic.core.data.Message
import top.colter.dynamic.core.data.MessageBatch
import top.colter.dynamic.core.data.MessageDelivery
import top.colter.dynamic.core.data.TargetKind
import top.colter.dynamic.core.data.PlatformId
import top.colter.dynamic.core.data.TargetAddress
import top.colter.dynamic.core.event.SourceUpdatePublisher
import top.colter.dynamic.core.event.SubscriptionChangedEvent
import top.colter.dynamic.core.event.NoopSystemNotificationPublisher
import top.colter.dynamic.core.event.SystemNotificationPublisher
import top.colter.dynamic.core.task.TaskScheduler

public data class MessageTargetCandidate(
    val address: TargetAddress,
    val name: String,
    val avatar: MediaRef? = null,
    val sources: List<MessageTargetSource> = emptyList(),
)

public data class MessageTargetSource(
    val routeId: String,
    val transportId: String,
    val transportName: String = transportId,
    val accountId: String,
    val accountName: String = accountId,
    val accountAvatar: MediaRef? = null,
    val state: MessageSinkRouteState = MessageSinkRouteState.READY,
) {
    init {
        require(routeId.isNotBlank()) { "消息目标来源路由 ID 不能为空" }
        require(transportId.isNotBlank()) { "消息目标来源传输 ID 不能为空" }
        require(accountId.isNotBlank()) { "消息目标来源账号 ID 不能为空" }
    }
}

public data class MessageDeliveryRequest(
    val delivery: MessageDelivery,
    val message: Message,
) {
    public val target: TargetAddress
        get() = delivery.target

    public val batches: List<MessageBatch>
        get() = message.batches
}

public data class CommandResultSendRequest(
    val target: CommandTarget,
    val chain: List<MessageBatch>,
    val inReplyTo: String,
)

public data class MessageRecallRequest(
    val target: TargetAddress,
    val sinkMessageId: String,
    val sinkRouteId: String? = null,
    val sinkAccountId: String? = null,
)

public sealed interface MessageSendResult {
    public data class Sent(
        val sinkMessageId: String? = null,
        val sinkRouteId: String? = null,
        val sinkAccountId: String? = null,
        val sinkTransportId: String? = null,
        val sinkMessageIds: List<String> = emptyList(),
    ) : MessageSendResult

    public data class Failed(
        val reason: String,
        val retryable: Boolean = true,
        val partialSent: Boolean = false,
    ) : MessageSendResult

    public companion object {
        public fun sent(
            sinkMessageId: String? = null,
            sinkRouteId: String? = null,
            sinkAccountId: String? = null,
            sinkTransportId: String? = null,
            sinkMessageIds: List<String> = emptyList(),
        ): MessageSendResult = Sent(sinkMessageId, sinkRouteId, sinkAccountId, sinkTransportId, sinkMessageIds)

        public fun failed(
            reason: String,
            retryable: Boolean = true,
            partialSent: Boolean = false,
        ): MessageSendResult = Failed(reason, retryable, partialSent)
    }
}

public sealed interface MessageRecallResult {
    public data object Recalled : MessageRecallResult

    public data class Failed(
        val reason: String,
    ) : MessageRecallResult

    public data object Unsupported : MessageRecallResult

    public companion object {
        public fun recalled(): MessageRecallResult = Recalled
        public fun failed(reason: String): MessageRecallResult = Failed(reason)
        public fun unsupported(): MessageRecallResult = Unsupported
    }
}

public interface Plugin {
    public suspend fun onLoad(context: PluginContext) {}
    public suspend fun onStart() {}
    public suspend fun onStop() {}
    public suspend fun onUnload() {}
}

public data class PluginContext(
    val pluginId: String,
    val descriptor: PluginDescriptor,
    val configService: ConfigService,
    val dataStore: PluginDataStore,
    val scope: CoroutineScope,
    val taskScheduler: TaskScheduler,
    val commandPublisher: CommandPublisher,
    val sourceUpdatePublisher: SourceUpdatePublisher,
    val sourceStateStore: SourceStateStore,
    val subscriptionQueryService: SubscriptionQueryService,
    val notificationPublisher: SystemNotificationPublisher = NoopSystemNotificationPublisher,
    val incomingMessagePublisher: IncomingMessagePublisher = NoopIncomingMessagePublisher,
    val messagePublisher: PluginMessagePublisher = NoopPluginMessagePublisher,
)

public interface PublisherSourcePlugin : Plugin {
    public val platformId: PlatformId

    public suspend fun onSubscriptionChanged(event: SubscriptionChangedEvent) {}
}

public interface MessageSinkPlugin : Plugin {
    public val transportId: String

    public val transportName: String
        get() = transportId

    public val mediaDeliveryProfileId: String
        get() = ""

    public val supportedMessageFeatures: Set<MessageSinkFeature>
        get() = emptySet()

    public val supportedTargetPlatforms: Set<PlatformId>

    public val supportedTargetKinds: Set<TargetKind>
        get() = emptySet()

    public suspend fun sendMessage(request: MessageDeliveryRequest): MessageSendResult = MessageSendResult.sent()

    public suspend fun sendCommandResult(request: CommandResultSendRequest): MessageSendResult = MessageSendResult.sent()

    public suspend fun recallMessage(request: MessageRecallRequest): MessageRecallResult = MessageRecallResult.unsupported()

    public suspend fun listMessageTargets(kind: TargetKind? = null): List<MessageTargetCandidate> = emptyList()

    public suspend fun resolveMessageTarget(address: TargetAddress): MessageTargetCandidate? {
        if (!supportsTarget(address)) return null
        return listMessageTargets(address.kind).firstOrNull { candidate ->
            candidate.address.stableValue() == address.stableValue()
        }
    }

    public fun supportsTarget(address: TargetAddress): Boolean {
        if (address.platformId !in supportedTargetPlatforms) return false
        if (supportedTargetKinds.isNotEmpty() && address.kind !in supportedTargetKinds) return false
        return true
    }
}

public enum class MessageSinkFeature {
    MERGED_FORWARD,
}

public interface MessageSinkMediaDeliveryAdvisor {
    public suspend fun adviseMediaDelivery(
        request: MessageSinkMediaDeliveryAdviceRequest,
    ): MessageSinkMediaDeliveryAdvice = MessageSinkMediaDeliveryAdvice()

    public suspend fun probeMediaDelivery(
        request: MessageSinkMediaDeliveryProbeRequest,
    ): MessageSinkMediaDeliveryProbeResult = MessageSinkMediaDeliveryProbeResult.unknown()
}

public data class MessageSinkMediaDeliveryAdviceRequest(
    val routeId: String? = null,
    val accountId: String? = null,
    val webAdminEnabled: Boolean = false,
    val webAdminHost: String = "",
    val webAdminPort: Int = 0,
)

public data class MessageSinkMediaDeliveryAdvice(
    val clientName: String = "",
    val clientVersion: String = "",
    val localFileConfidence: MessageSinkMediaDeliveryConfidence = MessageSinkMediaDeliveryConfidence.UNKNOWN,
    val signedUrlBaseCandidates: List<String> = emptyList(),
)

public enum class MessageSinkMediaDeliveryConfidence {
    CONFIRMED,
    LIKELY,
    UNKNOWN,
    UNAVAILABLE,
}

public data class MessageSinkMediaDeliveryProbeRequest(
    val routeId: String? = null,
    val accountId: String? = null,
    val method: MessageSinkMediaDeliveryMethod,
    val uri: String,
    val media: MediaRef? = null,
    val sizeBytes: Long? = null,
)

public enum class MessageSinkMediaDeliveryMethod {
    LOCAL_FILE,
    SIGNED_URL,
}

public data class MessageSinkMediaDeliveryProbeResult(
    val status: MessageSinkMediaDeliveryProbeStatus,
    val reason: String = "",
) {
    public companion object {
        public fun available(reason: String = ""): MessageSinkMediaDeliveryProbeResult =
            MessageSinkMediaDeliveryProbeResult(MessageSinkMediaDeliveryProbeStatus.AVAILABLE, reason)

        public fun unavailable(reason: String = ""): MessageSinkMediaDeliveryProbeResult =
            MessageSinkMediaDeliveryProbeResult(MessageSinkMediaDeliveryProbeStatus.UNAVAILABLE, reason)

        public fun unknown(reason: String = ""): MessageSinkMediaDeliveryProbeResult =
            MessageSinkMediaDeliveryProbeResult(MessageSinkMediaDeliveryProbeStatus.UNKNOWN, reason)
    }
}

public enum class MessageSinkMediaDeliveryProbeStatus {
    AVAILABLE,
    UNAVAILABLE,
    UNKNOWN,
}

public data class MessageSinkRoute(
    val routeId: String,
    val transportId: String,
    val targetPlatformId: PlatformId,
    val accountId: String,
    val transportName: String = transportId,
    val accountName: String = accountId,
    val accountAvatar: MediaRef? = null,
    val enabled: Boolean = true,
    val state: MessageSinkRouteState = MessageSinkRouteState.READY,
    val mediaDeliveryProfileId: String = "",
) {
    init {
        require(routeId.isNotBlank()) { "消息出口路由 ID 不能为空" }
        require(transportId.isNotBlank()) { "消息出口路由传输 ID 不能为空" }
        require(accountId.isNotBlank()) { "消息出口路由账号 ID 不能为空" }
    }

    public fun toTargetSource(): MessageTargetSource = MessageTargetSource(
        routeId = routeId,
        transportId = transportId,
        transportName = transportName,
        accountId = accountId,
        accountName = accountName,
        accountAvatar = accountAvatar,
        state = state,
    )
}

public enum class MessageSinkRouteState {
    READY,
    UNAVAILABLE,
}

public enum class MessageSinkRoutingStrategy {
    ROUND_ROBIN,
    PRIMARY_BACKUP,
}

public data class MessageSinkRoutingPolicy(
    val strategy: MessageSinkRoutingStrategy = MessageSinkRoutingStrategy.PRIMARY_BACKUP,
    val primaryAccountId: String = "",
    val failureCooldownSeconds: Int = 60,
) {
    init {
        require(failureCooldownSeconds >= 1) { "消息出口失败冷却时间不能小于 1 秒" }
    }
}

public interface AccountRoutedMessageSinkPlugin : MessageSinkPlugin {
    public suspend fun listMessageSinkRoutes(target: TargetAddress? = null): List<MessageSinkRoute>

    public suspend fun sendMessage(request: MessageDeliveryRequest, routeId: String): MessageSendResult

    public suspend fun sendCommandResult(
        request: CommandResultSendRequest,
        routeId: String,
    ): MessageSendResult = sendCommandResult(request)

    public suspend fun recallMessage(request: MessageRecallRequest, routeId: String): MessageRecallResult =
        recallMessage(request)
}
