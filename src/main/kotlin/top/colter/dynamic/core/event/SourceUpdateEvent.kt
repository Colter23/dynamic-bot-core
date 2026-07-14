package top.colter.dynamic.core.event

import top.colter.dynamic.core.data.SourceUpdate
import top.colter.dynamic.core.data.Subscriber
import top.colter.dynamic.core.data.TargetAddress

public enum class PublisherPersistenceMode {
    UPSERT,
    READ_ONLY,
}

/**
 * 来源更新的投递用途。
 *
 * 该类型由 [SourceUpdatePublishRequest.deliveryTag] 推导，保留原有请求构造方式，
 * 使按需预览能够与订阅推送明确区分。
 */
public enum class SourceUpdateDeliveryMode {
    SUBSCRIPTION,
    LINK_PREVIEW,
    MANUAL_QUERY,
    ;

    public val isOnDemandPreview: Boolean
        get() = this != SUBSCRIPTION
}

public object SourceUpdateDeliveryTags {
    public const val LINK_PREVIEW: String = "link-parse"
    public const val MANUAL_QUERY: String = "manual-query"

    public fun modeOf(tag: String?): SourceUpdateDeliveryMode {
        return when (tag?.trim()) {
            LINK_PREVIEW -> SourceUpdateDeliveryMode.LINK_PREVIEW
            MANUAL_QUERY -> SourceUpdateDeliveryMode.MANUAL_QUERY
            else -> SourceUpdateDeliveryMode.SUBSCRIPTION
        }
    }
}

public data class SourceUpdatePublishRequest(
    val sourcePlugin: String,
    val update: SourceUpdate,
    val deliveryTarget: Subscriber? = null,
    val deliveryTargetAddress: TargetAddress? = null,
    val deliveryTag: String? = null,
    val correlationId: String? = null,
    val publisherPersistenceMode: PublisherPersistenceMode = PublisherPersistenceMode.UPSERT,
)

public val SourceUpdatePublishRequest.deliveryMode: SourceUpdateDeliveryMode
    get() = SourceUpdateDeliveryTags.modeOf(deliveryTag)

public enum class SourceUpdatePublishStatus {
    ENQUEUED,
    DUPLICATE,
    IGNORED,
    FAILED,
}

public data class SourceUpdatePublishResult(
    val status: SourceUpdatePublishStatus,
    val message: String = "",
    val deliveryCount: Int = 0,
) {
    public val accepted: Boolean
        get() = status != SourceUpdatePublishStatus.FAILED

    public companion object {
        public fun enqueued(deliveryCount: Int, message: String = "来源更新已入队"): SourceUpdatePublishResult =
            SourceUpdatePublishResult(SourceUpdatePublishStatus.ENQUEUED, message, deliveryCount)

        public fun duplicate(message: String = "来源更新已存在"): SourceUpdatePublishResult =
            SourceUpdatePublishResult(SourceUpdatePublishStatus.DUPLICATE, message)

        public fun ignored(message: String = "来源更新已忽略"): SourceUpdatePublishResult =
            SourceUpdatePublishResult(SourceUpdatePublishStatus.IGNORED, message)

        public fun failed(message: String): SourceUpdatePublishResult =
            SourceUpdatePublishResult(SourceUpdatePublishStatus.FAILED, message)
    }
}

public fun interface SourceUpdatePublisher {
    public suspend fun publish(request: SourceUpdatePublishRequest): SourceUpdatePublishResult
}
