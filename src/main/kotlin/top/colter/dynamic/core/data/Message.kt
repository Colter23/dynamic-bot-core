package top.colter.dynamic.core.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
public data class Message(
    val id: Long,
    /** Message creation time, in epoch seconds. */
    val time: Long,
    val targets: List<MessageTarget>,
    val chain: List<MessageChain>,
)

@Serializable
public data class MessageTarget(
    val platformId: String,
    val type: SubscriberType,
    val targetId: String,
)

@Serializable
public data class MessageChain(
    val content: List<MessageContent>,
)

@Serializable
public sealed interface MessageContent {
    public val fallbackText: String

    @Serializable
    @SerialName("TEXT")
    public data class Text(
        override val fallbackText: String,
    ) : MessageContent

    @Serializable
    @SerialName("MENTION")
    public data class Mention(
        override val fallbackText: String,
        val targetId: String,
    ) : MessageContent

    @Serializable
    @SerialName("MENTION_ALL")
    public data class MentionAll(
        override val fallbackText: String,
    ) : MessageContent

    @Serializable
    @SerialName("IMAGE")
    public data class Image(
        override val fallbackText: String,
        val image: LazyImage,
        val altText: String? = fallbackText.takeIf { it.isNotBlank() },
    ) : MessageContent

    @Serializable
    @SerialName("VIDEO")
    public data class Video(
        override val fallbackText: String,
        val videoUri: String,
        val altText: String? = fallbackText.takeIf { it.isNotBlank() },
    ) : MessageContent

    @Serializable
    @SerialName("AUDIO")
    public data class Audio(
        override val fallbackText: String,
        val audioUri: String,
        val altText: String? = fallbackText.takeIf { it.isNotBlank() },
    ) : MessageContent

    @Serializable
    @SerialName("REPLY")
    public data class Reply(
        override val fallbackText: String,
        val messageId: String,
    ) : MessageContent

    @Serializable
    @SerialName("FORWARD")
    public data class Forward(
        override val fallbackText: String,
        val messages: List<Message>,
    ) : MessageContent
}
