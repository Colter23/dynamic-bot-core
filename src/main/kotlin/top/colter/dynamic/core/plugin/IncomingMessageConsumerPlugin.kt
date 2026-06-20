package top.colter.dynamic.core.plugin

import kotlinx.serialization.Serializable
import top.colter.dynamic.core.data.CommandContext
import top.colter.dynamic.core.data.IncomingMessageAuditMode
import top.colter.dynamic.core.data.IncomingMessage
import top.colter.dynamic.core.data.IncomingMessageRecordPolicy
import top.colter.dynamic.core.data.PlatformId
import top.colter.dynamic.core.data.TargetKind

public sealed interface IncomingMessageIntent {
    public data object Command : IncomingMessageIntent
    public data object LinkText : IncomingMessageIntent
    public data object PlainText : IncomingMessageIntent
    public data object NonText : IncomingMessageIntent
}

public enum class IncomingBotDispatchPolicy {
    CANONICAL,
    ALL_RECEIVERS,
    MENTIONED_ONLY,
}

public data class IncomingMessageFilter(
    val platformIds: Set<PlatformId> = emptySet(),
    val targetKinds: Set<TargetKind> = emptySet(),
    val requireRawPayload: Boolean = false,
    val receiveCommandMessages: Boolean = false,
    val receiveLinkMessages: Boolean = false,
    val auditMode: IncomingMessageAuditMode = IncomingMessageAuditMode.NONE,
    val botDispatchPolicy: IncomingBotDispatchPolicy = IncomingBotDispatchPolicy.CANONICAL,
) {
    public fun matches(message: IncomingMessage): Boolean {
        if (platformIds.isNotEmpty() && message.platformId !in platformIds) return false
        if (targetKinds.isNotEmpty() && message.target.kind !in targetKinds) return false
        if (requireRawPayload && message.rawPayload.isBlank()) return false
        return true
    }

    public fun matches(context: IncomingMessageDispatchContext): Boolean {
        if (!matches(context.message)) return false
        return when (context.intent) {
            IncomingMessageIntent.Command -> receiveCommandMessages
            IncomingMessageIntent.LinkText -> receiveLinkMessages
            IncomingMessageIntent.PlainText,
            IncomingMessageIntent.NonText -> true
        }
    }
}

public data class IncomingMessageDispatchContext(
    val message: IncomingMessage,
    val sourcePlugin: String = "",
    val traceId: String = "",
    val replyToMessageId: String = "",
    val commandContext: CommandContext,
    val rawText: String = "",
    val intent: IncomingMessageIntent = IncomingMessageIntent.NonText,
)

public interface IncomingMessageConsumerPlugin : Plugin {
    public val incomingMessageFilter: IncomingMessageFilter
        get() = IncomingMessageFilter()

    public suspend fun onIncomingMessage(context: IncomingMessageDispatchContext)
}

@Serializable
public data class IncomingMessagePublishRequest(
    val message: IncomingMessage,
    val traceId: String = "",
    val replyToMessageId: String? = null,
    val receivedAtEpochSeconds: Long? = null,
    val dedupeKey: String? = null,
    val sourceEventId: String? = null,
    val recordPolicyHint: IncomingMessageRecordPolicy = IncomingMessageRecordPolicy.None,
)

public fun interface IncomingMessagePublisher {
    public suspend fun publish(request: IncomingMessagePublishRequest)

    public suspend fun publish(message: IncomingMessage) {
        publish(IncomingMessagePublishRequest(message = message))
    }
}

public object NoopIncomingMessagePublisher : IncomingMessagePublisher {
    override suspend fun publish(request: IncomingMessagePublishRequest) {
    }

    override suspend fun publish(message: IncomingMessage) {
    }
}
