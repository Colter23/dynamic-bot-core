package top.colter.dynamic.core.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
public data class Message(
    val id: String,
    val time: Long,
    val sourceUpdateKey: UpdateKey? = null,
    val renderVariant: String? = null,
    val targets: List<TargetAddress>,
    val batches: List<MessageBatch>,
)

@Serializable
public data class MessageBatch(
    val content: List<MessageContent>,
)

@Serializable
public data class ForwardNode(
    val senderId: String,
    val senderName: String,
    val senderAvatar: MediaRef? = null,
    val time: Long,
    val batches: List<MessageBatch>,
) {
    init {
        require(senderId.isNotBlank()) { "forward node sender id must not be blank" }
        require(senderName.isNotBlank()) { "forward node sender name must not be blank" }
        require(batches.isNotEmpty()) { "forward node batches must not be empty" }
        require(!batches.containsForwardContent()) { "forward node must not contain nested forward content" }
    }
}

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
        val target: TargetAddress,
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
        val image: MediaRef,
        val altText: String? = fallbackText.takeIf { it.isNotBlank() },
    ) : MessageContent

    @Serializable
    @SerialName("VIDEO")
    public data class Video(
        override val fallbackText: String,
        val video: MediaRef,
        val altText: String? = fallbackText.takeIf { it.isNotBlank() },
    ) : MessageContent

    @Serializable
    @SerialName("AUDIO")
    public data class Audio(
        override val fallbackText: String,
        val audio: MediaRef,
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
        val title: String = "",
        val summary: String = "",
        val sourceName: String = "",
        val sourceAvatar: MediaRef? = null,
        val nodes: List<ForwardNode>,
    ) : MessageContent {
        init {
            require(nodes.isNotEmpty()) { "forward nodes must not be empty" }
        }
    }
}

private fun List<MessageBatch>.containsForwardContent(): Boolean =
    any { batch -> batch.content.any { content -> content is MessageContent.Forward } }
