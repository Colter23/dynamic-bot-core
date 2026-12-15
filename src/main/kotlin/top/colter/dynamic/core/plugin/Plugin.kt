package top.colter.dynamic.core.plugin

import kotlinx.coroutines.CoroutineScope
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import top.colter.dynamic.core.config.ConfigService
import top.colter.dynamic.core.config.PluginDataStore
import top.colter.dynamic.core.data.MediaRef
import top.colter.dynamic.core.data.Message
import top.colter.dynamic.core.data.MessageBatch
import top.colter.dynamic.core.data.MessageDelivery
import top.colter.dynamic.core.data.MessageDeliveryPolicy
import top.colter.dynamic.core.data.MessageImportance
import top.colter.dynamic.core.data.MessageRecordPolicy
import top.colter.dynamic.core.data.MessageVisibility
import top.colter.dynamic.core.data.OutboundMessageKind
import top.colter.dynamic.core.data.TargetKind
import top.colter.dynamic.core.data.PlatformId
import top.colter.dynamic.core.data.TargetAddress
import top.colter.dynamic.core.data.UpdateKey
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

@Serializable
public data class MessageDeliveryRequest(
    val delivery: MessageDelivery,
    val message: Message,
) {
    public val target: TargetAddress
        get() = delivery.target

    public val batches: List<MessageBatch>
        get() = message.batches

    public fun toSendRequest(): MessageSendRequest = MessageSendRequest(
        message = message,
        target = target,
        delivery = delivery,
    )
}

@Serializable
public data class OutboundMessagePublishRequest(
    val sourcePlugin: String,
    val messageId: String? = null,
    val sourceUpdateKey: UpdateKey? = null,
    val targets: List<TargetAddress>,
    val batches: List<MessageBatch>,
    val renderVariant: String,
    val kind: OutboundMessageKind = OutboundMessageKind.NORMAL,
    val importance: MessageImportance = MessageImportance.NORMAL,
    val visibility: MessageVisibility = MessageVisibility.DEFAULT,
    val recordPolicy: MessageRecordPolicy = MessageRecordPolicy.Durable,
    val replyToMessageId: String? = null,
    val correlationId: String? = null,
    val deliveryPolicy: MessageDeliveryPolicy? = null,
)

@Serializable
public data class MessageSendRequest(
    val message: Message,
    val target: TargetAddress,
    val delivery: MessageDelivery? = null,
) {
    public val batches: List<MessageBatch>
        get() = message.batches

    public val replyToMessageId: String?
        get() = message.replyToMessageId
}

public data class MessageRecallRequest(
    val target: TargetAddress,
    val sinkMessageId: String,
    val sinkRouteId: String? = null,
    val sinkAccountId: String? = null,
)

@Serializable
public sealed interface MessageSendResult {
    public val receipts: List<MessageSinkSendReceipt>

    @Serializable
    @SerialName("SENT")
    public data class Sent(
        override val receipts: List<MessageSinkSendReceipt> = emptyList(),
    ) : MessageSendResult {
        public val sinkMessageId: String?
            get() = receipts.firstOrNull()?.sinkMessageId

        public val sinkRouteId: String?
            get() = receipts.firstOrNull()?.sinkRouteId

        public val sinkAccountId: String?
            get() = receipts.firstOrNull()?.sinkAccountId

        public val sinkTransportId: String?
            get() = receipts.firstOrNull()?.sinkTransportId

        public val sinkMessageIds: List<String>
            get() = receipts.map { it.sinkMessageId }.distinct()
    }

    @Serializable
    @SerialName("PARTIALLY_SENT")
    public data class PartiallySent(
        override val receipts: List<MessageSinkSendReceipt>,
        val reason: String,
        /** 是否属于发送路线故障；单条消息的配额、权限或内容拒绝应为 false。 */
        val routeFailure: Boolean = true,
    ) : MessageSendResult

    @Serializable
    @SerialName("UNCERTAIN")
    public data class Uncertain(
        val reason: String,
        val sinkRouteId: String? = null,
        val sinkAccountId: String? = null,
        val sinkTransportId: String? = null,
    ) : MessageSendResult {
        override val receipts: List<MessageSinkSendReceipt> = emptyList()
    }

    @Serializable
    @SerialName("FAILED")
    public data class Failed(
        val reason: String,
        val retryable: Boolean = true,
        /** 与是否重试独立，控制账号冷却及路线相关缓存失效。 */
        val routeFailure: Boolean = true,
    ) : MessageSendResult {
        override val receipts: List<MessageSinkSendReceipt> = emptyList()
    }

    public companion object {
        public fun receipt(
            sinkMessageId: String,
            sinkRouteId: String? = null,
            sinkAccountId: String? = null,
            sinkTransportId: String? = null,
            target: TargetAddress? = null,
            recallable: Boolean = true,
        ): MessageSinkSendReceipt = MessageSinkSendReceipt(
            sinkMessageId = sinkMessageId,
            sinkRouteId = sinkRouteId,
            sinkAccountId = sinkAccountId,
            sinkTransportId = sinkTransportId,
            target = target,
            recallable = recallable,
        )

        public fun receiptWithPlatformReference(
            sinkMessageId: String,
            platformReferenceId: String?,
            sinkRouteId: String? = null,
            sinkAccountId: String? = null,
            sinkTransportId: String? = null,
            target: TargetAddress? = null,
            recallable: Boolean = true,
        ): MessageSinkSendReceipt = MessageSinkSendReceipt(
            sinkMessageId = sinkMessageId,
            sinkRouteId = sinkRouteId,
            sinkAccountId = sinkAccountId,
            sinkTransportId = sinkTransportId,
            target = target,
            recallable = recallable,
        ).withPlatformReference(platformReferenceId)

        public fun sent(
            sinkMessageId: String? = null,
            sinkRouteId: String? = null,
            sinkAccountId: String? = null,
            sinkTransportId: String? = null,
            sinkMessageIds: List<String> = emptyList(),
        ): MessageSendResult {
            val ids = sinkMessageIds.mapNotNull { it.trim().takeIf(String::isNotBlank) }
                .ifEmpty { listOfNotNull(sinkMessageId?.trim()?.takeIf(String::isNotBlank)) }
            return Sent(
                receipts = ids.distinct().map { id ->
                    MessageSinkSendReceipt(
                        sinkMessageId = id,
                        sinkRouteId = sinkRouteId,
                        sinkAccountId = sinkAccountId,
                        sinkTransportId = sinkTransportId,
                    )
                },
            )
        }

        public fun sent(receipts: List<MessageSinkSendReceipt>): MessageSendResult = Sent(receipts)

        public fun partiallySent(
            receipts: List<MessageSinkSendReceipt>,
            reason: String,
            routeFailure: Boolean = true,
        ): MessageSendResult = PartiallySent(receipts, reason, routeFailure)

        public fun uncertain(
            reason: String,
            sinkRouteId: String? = null,
            sinkAccountId: String? = null,
            sinkTransportId: String? = null,
        ): MessageSendResult = Uncertain(
            reason = reason,
            sinkRouteId = sinkRouteId,
            sinkAccountId = sinkAccountId,
            sinkTransportId = sinkTransportId,
        )

        public fun failed(
            reason: String,
            retryable: Boolean = true,
            partialSent: Boolean = false,
            routeFailure: Boolean = true,
        ): MessageSendResult = if (partialSent) {
            PartiallySent(emptyList(), reason, routeFailure)
        } else {
            Failed(reason, retryable, routeFailure)
        }
    }
}

@Serializable
public data class MessageSinkSendReceipt(
    val sinkMessageId: String,
    val sinkRouteId: String? = null,
    val sinkAccountId: String? = null,
    val sinkTransportId: String? = null,
    val target: TargetAddress? = null,
    val recallable: Boolean = true,
) {
    public var platformReferenceId: String? = null
        private set

    public fun withPlatformReference(referenceId: String?): MessageSinkSendReceipt {
        platformReferenceId = referenceId?.trim()?.takeIf { it.isNotBlank() }
        return this
    }

    init {
        require(sinkMessageId.isNotBlank()) { "平台消息 ID 不能为空" }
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

    /**
     * 本出口的媒体交付模型，决定主程序要不要替它把媒体引用改写成"下游能拿到"的形式。
     *
     * - [MessageSinkMediaDeliveryModel.RELAY]（默认）：插件把引用交给下游（客户端/平台）去取，
     *   主程序需要按 profile 与出口建议改写成签名链接或客户端可读路径。
     * - [MessageSinkMediaDeliveryModel.SELF_MANAGED]：插件自己读取本地媒体并交付给平台
     *   （如 QQ 官方机器人走分片上传），主程序应原样交出引用，任何改写都是多余甚至有害的。
     *
     * 默认值保证既有插件行为不变；两个取值已覆盖"由谁搬运字节"的全部情况。
     */
    public val mediaDeliveryModel: MessageSinkMediaDeliveryModel
        get() = MessageSinkMediaDeliveryModel.RELAY

    public val supportedMessageFeatures: Set<MessageSinkFeature>
        get() = emptySet()

    public val supportedTargetPlatforms: Set<PlatformId>

    public val supportedTargetKinds: Set<TargetKind>
        get() = emptySet()

    public suspend fun sendMessage(request: MessageSendRequest): MessageSendResult = MessageSendResult.sent()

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

/**
 * 出口的媒体交付模型：字节由谁搬运到平台。
 *
 * 这个区分决定了主程序是否应该改写媒体引用——它是"能力"（插件固有属性），
 * 而不是"策略"（profile 配置），因此声明在插件上而不是路由上。
 */
public enum class MessageSinkMediaDeliveryModel {
    /** 转发型：插件把媒体引用交给下游（客户端/平台）去取，主程序需按下游可达性改写。 */
    RELAY,

    /** 自处理型：插件自己读取本地媒体并交付给平台，主程序原样交出引用即可。 */
    SELF_MANAGED,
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

    public suspend fun sendMessage(request: MessageSendRequest, routeId: String): MessageSendResult

    public suspend fun recallMessage(request: MessageRecallRequest, routeId: String): MessageRecallResult =
        recallMessage(request)
}
