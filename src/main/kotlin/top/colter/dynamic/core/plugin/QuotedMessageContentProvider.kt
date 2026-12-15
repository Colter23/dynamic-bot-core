package top.colter.dynamic.core.plugin

import top.colter.dynamic.core.data.IncomingMessage
import top.colter.dynamic.core.data.IncomingMessageReference
import top.colter.dynamic.core.data.IncomingMessageSegment
import top.colter.dynamic.core.data.PlatformId
import top.colter.dynamic.core.data.TargetAddress

/** Supplies quoted message content on demand for an explicit user action. */
public interface QuotedMessageContentProvider : Plugin {
    public val platformId: PlatformId
    public val transportId: String

    public fun supports(message: IncomingMessage): Boolean = message.platformId == platformId

    public suspend fun loadQuotedMessage(
        target: TargetAddress,
        botAccountId: String?,
        reference: IncomingMessageReference,
    ): QuotedMessageContent?
}

public data class QuotedMessageContent(
    val senderId: String? = null,
    val text: String = "",
    val segments: List<IncomingMessageSegment> = emptyList(),
)

public data class QuotedMessageRequest(
    val message: IncomingMessage,
    val reference: IncomingMessageReference,
)
