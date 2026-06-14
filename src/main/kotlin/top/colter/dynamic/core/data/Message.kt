package top.colter.dynamic.core.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
public data class Message(
    val id: String,
    val time: Long,
    val sourceUpdateKey: UpdateKey? = null,
    val renderVariant: String? = null,
    val deliveryPolicy: MessageDeliveryPolicy = MessageDeliveryPolicy(),
    val targets: List<TargetAddress>,
    val batches: List<MessageBatch>,
)

@Serializable
public data class MessageDeliveryPolicy(
    val retry: Boolean = true,
    val expiresAtEpochSeconds: Long? = null,
) {
    init {
        require(expiresAtEpochSeconds == null || expiresAtEpochSeconds >= 0) {
            "消息过期时间不能为负数"
        }
    }

    public fun isExpired(nowEpochSeconds: Long): Boolean =
        expiresAtEpochSeconds?.let { it <= nowEpochSeconds } == true
}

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
        require(senderId.isNotBlank()) { "合并转发节点发送者 ID 不能为空" }
        require(senderName.isNotBlank()) { "合并转发节点发送者名称不能为空" }
        require(batches.isNotEmpty()) { "合并转发节点消息内容不能为空" }
        require(!batches.containsForwardContent()) { "合并转发节点不能包含嵌套的合并转发内容" }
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
            require(nodes.isNotEmpty()) { "合并转发节点不能为空" }
        }
    }
}

private fun List<MessageBatch>.containsForwardContent(): Boolean =
    any { batch -> batch.content.any { content -> content is MessageContent.Forward } }
