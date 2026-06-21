package top.colter.dynamic.core.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
public data class Message(
    val id: String,
    val time: Long,
    val sourceUpdateKey: UpdateKey? = null,
    val sourcePlugin: String? = null,
    val renderVariant: String? = null,
    val kind: OutboundMessageKind = OutboundMessageKind.NORMAL,
    val importance: MessageImportance = MessageImportance.NORMAL,
    val visibility: MessageVisibility = MessageVisibility.DEFAULT,
    val recordPolicy: MessageRecordPolicy = MessageRecordPolicy.Durable,
    val replyToMessageId: String? = null,
    val correlationId: String? = null,
    val deliveryPolicy: MessageDeliveryPolicy = MessageDeliveryPolicy(),
    val targets: List<TargetAddress>,
    val batches: List<MessageBatch>,
)

@Serializable
public enum class OutboundMessageKind {
    NORMAL,
    SOURCE_UPDATE,
    LINK_RESULT,
    COMMAND_RESULT,
    INTERACTION_REPLY,
    PROGRESS,
    SYSTEM_NOTIFICATION,
    MANUAL,
}

@Serializable
public enum class MessageImportance {
    LOW,
    NORMAL,
    HIGH,
}

@Serializable
public enum class MessageVisibility {
    DEFAULT,
    INTERNAL,
    HIDDEN,
}

@Serializable
public enum class MessageRecordPolicyType {
    DURABLE,
    TRANSIENT,
    EPHEMERAL,
}

@Serializable
public sealed interface MessageRecordPolicy {
    public val retry: Boolean
    public val retentionSeconds: Long?

    @Serializable
    @SerialName("DURABLE")
    public data object Durable : MessageRecordPolicy {
        override val retry: Boolean = true
        override val retentionSeconds: Long? = null
    }

    @Serializable
    @SerialName("TRANSIENT")
    public data class Transient(
        override val retentionSeconds: Long = DEFAULT_RETENTION_SECONDS,
    ) : MessageRecordPolicy {
        init {
            require(retentionSeconds >= 1) { "临时消息保留时间至少为 1 秒" }
        }

        override val retry: Boolean = false
    }

    @Serializable
    @SerialName("EPHEMERAL")
    public data object Ephemeral : MessageRecordPolicy {
        override val retry: Boolean = false
        override val retentionSeconds: Long? = null
    }

    public companion object {
        public const val DEFAULT_RETENTION_SECONDS: Long = 3_600
    }
}

public val MessageRecordPolicy.policyType: MessageRecordPolicyType
    get() = when (this) {
        MessageRecordPolicy.Durable -> MessageRecordPolicyType.DURABLE
        is MessageRecordPolicy.Transient -> MessageRecordPolicyType.TRANSIENT
        MessageRecordPolicy.Ephemeral -> MessageRecordPolicyType.EPHEMERAL
    }

@Serializable
public data class MessageDeliveryPolicy(
    val retry: Boolean = true,
    val expiresAtEpochSeconds: Long? = null,
    val requireActiveTarget: Boolean = true,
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
