package top.colter.dynamic.core.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
public data class IncomingMessage(
    val platformId: PlatformId,
    val target: TargetAddress,
    val senderId: String,
    val botAccountId: String? = null,
    val messageId: String = "",
    val replyTo: IncomingMessageReference? = null,
    val timestamp: Long = 0,
    val text: String = "",
    val segments: List<IncomingMessageSegment> = emptyList(),
    val rawFormat: String = "",
    val rawPayload: String = "",
    val mentions: Set<String> = emptySet(),
) {
    init {
        require(senderId.isNotBlank()) { "入站消息发送者 ID 不能为空" }
    }
}

@Serializable
public data class IncomingMessageReference(
    val messageId: String,
    val senderId: String? = null,
    val rawPayload: String? = null,
) {
    init {
        require(messageId.isNotBlank()) { "入站消息回复 ID 不能为空" }
    }
}

@Serializable
public sealed interface IncomingMessageSegment {
    public val rawPayload: String?

    @Serializable
    @SerialName("TEXT")
    public data class Text(
        val text: String,
        override val rawPayload: String? = null,
    ) : IncomingMessageSegment

    @Serializable
    @SerialName("MENTION")
    public data class Mention(
        val targetId: String,
        val all: Boolean = false,
        override val rawPayload: String? = null,
    ) : IncomingMessageSegment

    @Serializable
    @SerialName("IMAGE")
    public data class Image(
        val file: String = "",
        val url: String? = null,
        override val rawPayload: String? = null,
    ) : IncomingMessageSegment

    @Serializable
    @SerialName("VIDEO")
    public data class Video(
        val file: String = "",
        val url: String? = null,
        override val rawPayload: String? = null,
    ) : IncomingMessageSegment

    @Serializable
    @SerialName("AUDIO")
    public data class Audio(
        val file: String = "",
        val url: String? = null,
        override val rawPayload: String? = null,
    ) : IncomingMessageSegment

    @Serializable
    @SerialName("REPLY")
    public data class Reply(
        val messageId: String,
        override val rawPayload: String? = null,
    ) : IncomingMessageSegment

    @Serializable
    @SerialName("UNKNOWN")
    public data class Unknown(
        val segmentType: String,
        override val rawPayload: String? = null,
    ) : IncomingMessageSegment
}
