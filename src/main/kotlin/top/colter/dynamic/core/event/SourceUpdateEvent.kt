package top.colter.dynamic.core.event

import top.colter.dynamic.core.data.SourceUpdate
import top.colter.dynamic.core.data.Subscriber
import top.colter.dynamic.core.data.TargetAddress

public enum class PublisherPersistenceMode {
    UPSERT,
    READ_ONLY,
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
