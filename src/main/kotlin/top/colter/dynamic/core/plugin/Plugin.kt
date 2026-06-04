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
import top.colter.dynamic.core.task.TaskScheduler

public data class MessageTargetCandidate(
    val address: TargetAddress,
    val name: String,
    val avatar: MediaRef? = null,
)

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
    val sinkAccountId: String? = null,
)

public sealed interface MessageSendResult {
    public data class Sent(
        val sinkMessageId: String? = null,
        val sinkAccountId: String? = null,
    ) : MessageSendResult

    public data class Failed(
        val reason: String,
        val retryable: Boolean = true,
        val partialSent: Boolean = false,
    ) : MessageSendResult

    public companion object {
        public fun sent(sinkMessageId: String? = null, sinkAccountId: String? = null): MessageSendResult =
            Sent(sinkMessageId, sinkAccountId)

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
)

public interface PublisherSourcePlugin : Plugin {
    public val platformId: PlatformId

    public suspend fun onSubscriptionChanged(event: SubscriptionChangedEvent) {}
}

public interface MessageSinkPlugin : Plugin {
    public val platformId: PlatformId

    public val supportedTargetKinds: Set<TargetKind>
        get() = emptySet()

    public suspend fun sendMessage(request: MessageDeliveryRequest): MessageSendResult = MessageSendResult.sent()

    public suspend fun sendCommandResult(request: CommandResultSendRequest): MessageSendResult = MessageSendResult.sent()

    public suspend fun recallMessage(request: MessageRecallRequest): MessageRecallResult = MessageRecallResult.unsupported()

    public suspend fun listMessageTargets(kind: TargetKind? = null): List<MessageTargetCandidate> = emptyList()

    public suspend fun resolveMessageTarget(address: TargetAddress): MessageTargetCandidate? {
        if (address.platformId != platformId) return null
        if (supportedTargetKinds.isNotEmpty() && address.kind !in supportedTargetKinds) return null
        return listMessageTargets(address.kind).firstOrNull { candidate ->
            candidate.address == address
        }
    }
}

public data class MessageSinkAccount(
    val accountId: String,
    val name: String = accountId,
    val enabled: Boolean = true,
    val state: MessageSinkAccountState = MessageSinkAccountState.READY,
    val role: MessageSinkAccountRole = MessageSinkAccountRole.PRIMARY,
) {
    init {
        require(accountId.isNotBlank()) { "message sink account id must not be blank" }
    }
}

public enum class MessageSinkAccountState {
    READY,
    UNAVAILABLE,
}

public enum class MessageSinkAccountRole {
    PRIMARY,
    BACKUP,
}

public enum class MessageSinkRoutingStrategy {
    ROUND_ROBIN,
    PRIMARY_BACKUP,
}

public data class MessageSinkRoutingPolicy(
    val strategy: MessageSinkRoutingStrategy = MessageSinkRoutingStrategy.ROUND_ROBIN,
    val failureCooldownSeconds: Int = 60,
) {
    init {
        require(failureCooldownSeconds >= 1) { "message sink failure cooldown must not be less than 1 second" }
    }
}

public interface AccountRoutedMessageSinkPlugin : MessageSinkPlugin {
    public fun routingPolicy(): MessageSinkRoutingPolicy = MessageSinkRoutingPolicy()

    public suspend fun listMessageSinkAccounts(target: TargetAddress? = null): List<MessageSinkAccount>

    public suspend fun sendMessage(request: MessageDeliveryRequest, accountId: String): MessageSendResult

    public suspend fun sendCommandResult(
        request: CommandResultSendRequest,
        accountId: String,
    ): MessageSendResult = sendCommandResult(request)

    public suspend fun recallMessage(request: MessageRecallRequest, accountId: String): MessageRecallResult =
        recallMessage(request)
}
