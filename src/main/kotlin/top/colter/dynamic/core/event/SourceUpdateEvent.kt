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
 * 显式声明业务用途；deliveryTag 仅为调用方标签，不参与投递策略判断。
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
}

public data class SourceUpdatePublishRequest(
    val sourcePlugin: String,
    val update: SourceUpdate,
    val deliveryTarget: Subscriber? = null,
    val deliveryTargetAddress: TargetAddress? = null,
    val deliveryTag: String? = null,
    val correlationId: String? = null,
    val publisherPersistenceMode: PublisherPersistenceMode = PublisherPersistenceMode.UPSERT,
    val deliveryMode: SourceUpdateDeliveryMode = SourceUpdateDeliveryMode.SUBSCRIPTION,
    val replyToMessageId: String? = null,
)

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
