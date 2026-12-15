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
    val senderName: String? = null,
    val senderAvatar: MediaRef? = null,
) {
    init {
        require(senderId.isNotBlank()) { "入站消息发送者 ID 不能为空" }
    }

    public fun quotedReference(): IncomingMessageReference? = replyTo ?: segments.asSequence()
        .filterIsInstance<IncomingMessageSegment.Reply>()
        .firstOrNull { it.messageId.isNotBlank() }
        ?.let { IncomingMessageReference(it.messageId.trim(), rawPayload = it.rawPayload) }
}

@Serializable
public enum class IncomingMessageRecordPolicyType {
    NONE,
    TRACE,
    AUDIT,
}

@Serializable
public sealed interface IncomingMessageRecordPolicy {
    public val retentionSeconds: Long?

    @Serializable
    @SerialName("NONE")
    public data object None : IncomingMessageRecordPolicy {
        override val retentionSeconds: Long? = null
    }

    @Serializable
    @SerialName("TRACE")
    public data class Trace(
        override val retentionSeconds: Long = DEFAULT_RETENTION_SECONDS,
    ) : IncomingMessageRecordPolicy {
        init {
            require(retentionSeconds >= 1) { "入站追踪记录保留时间至少为 1 秒" }
        }
    }

    @Serializable
    @SerialName("AUDIT")
    public data object Audit : IncomingMessageRecordPolicy {
        override val retentionSeconds: Long? = null
    }

    public companion object {
        public const val DEFAULT_RETENTION_SECONDS: Long = 7L * 24 * 60 * 60
    }
}

public val IncomingMessageRecordPolicy.policyType: IncomingMessageRecordPolicyType
    get() = when (this) {
        IncomingMessageRecordPolicy.None -> IncomingMessageRecordPolicyType.NONE
        is IncomingMessageRecordPolicy.Trace -> IncomingMessageRecordPolicyType.TRACE
        IncomingMessageRecordPolicy.Audit -> IncomingMessageRecordPolicyType.AUDIT
    }

@Serializable
public enum class IncomingMessageAuditMode {
    NONE,
    TRACE,
    AUDIT,
}

@Serializable
public enum class IncomingProcessingStage {
    COMMAND_PARSE,
    COMMAND_EXECUTE,
    LINK_PARSE,
    PLUGIN_CONSUMER,
}

@Serializable
public enum class IncomingProcessingResult {
    IGNORED,
    MATCHED,
    SUCCEEDED,
    REJECTED,
    FAILED,
}

@Serializable
public data class IncomingMessageReference(
    val messageId: String,
    val senderId: String? = null,
    val rawPayload: String? = null,
) {
    public var platformReferenceId: String? = null
        private set

    public fun withPlatformReferenceId(referenceId: String?): IncomingMessageReference {
        platformReferenceId = referenceId?.trim()?.takeIf { it.isNotBlank() }
        return this
    }

    public var transportId: String? = null
        private set

    public fun withTransportId(transportId: String?): IncomingMessageReference {
        this.transportId = transportId?.trim()?.takeIf { it.isNotBlank() }
        return this
    }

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
    @SerialName("LINK")
    public data class Link(
        val url: String,
        val title: String? = null,
        override val rawPayload: String? = null,
    ) : IncomingMessageSegment {
        init {
            require(url.isNotBlank()) { "入站链接地址不能为空" }
        }
    }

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
