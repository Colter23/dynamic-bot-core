package top.colter.dynamic.core.plugin

import top.colter.dynamic.core.data.MessageBatch
import top.colter.dynamic.core.data.MessageContent
import top.colter.dynamic.core.data.MessageImportance
import top.colter.dynamic.core.data.MessageRecordPolicy
import top.colter.dynamic.core.data.MessageVisibility
import top.colter.dynamic.core.data.OutboundMessageKind
import top.colter.dynamic.core.data.TargetAddress

public interface PluginMessagePublisher {
    public suspend fun sendText(
        target: TargetAddress,
        text: String,
        renderVariant: String? = null,
        options: PluginMessagePublishOptions = PluginMessagePublishOptions(),
    ): PluginMessagePublishResult = sendText(listOf(target), text, renderVariant, options)

    public suspend fun sendText(
        targets: List<TargetAddress>,
        text: String,
        renderVariant: String? = null,
        options: PluginMessagePublishOptions = PluginMessagePublishOptions(),
    ): PluginMessagePublishResult {
        val normalizedText = text.trim()
        require(normalizedText.isNotBlank()) { "插件文本消息不能为空" }
        return sendBatches(
            targets = targets,
            batches = listOf(MessageBatch(listOf(MessageContent.Text(normalizedText)))),
            renderVariant = renderVariant,
            options = options,
        )
    }

    public suspend fun sendBatches(
        target: TargetAddress,
        batches: List<MessageBatch>,
        renderVariant: String? = null,
        options: PluginMessagePublishOptions = PluginMessagePublishOptions(),
    ): PluginMessagePublishResult = sendBatches(listOf(target), batches, renderVariant, options)

    public suspend fun sendBatches(
        targets: List<TargetAddress>,
        batches: List<MessageBatch>,
        renderVariant: String? = null,
        options: PluginMessagePublishOptions = PluginMessagePublishOptions(),
    ): PluginMessagePublishResult
}

public data class PluginMessagePublishOptions(
    val retry: Boolean? = null,
    val expiresInSeconds: Long? = null,
    val kind: OutboundMessageKind = OutboundMessageKind.INTERACTION_REPLY,
    val importance: MessageImportance = MessageImportance.NORMAL,
    val visibility: MessageVisibility = MessageVisibility.DEFAULT,
    val recordPolicy: MessageRecordPolicy = MessageRecordPolicy.Transient(),
    val replyToMessageId: String? = null,
    val correlationId: String? = null,
) {
    init {
        require(expiresInSeconds == null || expiresInSeconds >= 1) {
            "插件消息过期时间至少为 1 秒"
        }
    }
}

public data class PluginMessagePublishRequest(
    val sourcePlugin: String,
    val targets: List<TargetAddress>,
    val batches: List<MessageBatch>,
    val renderVariant: String,
    val options: PluginMessagePublishOptions = PluginMessagePublishOptions(),
) {
    public fun toOutboundRequest(): OutboundMessagePublishRequest = OutboundMessagePublishRequest(
        sourcePlugin = sourcePlugin,
        targets = targets,
        batches = batches,
        renderVariant = renderVariant,
        kind = options.kind,
        importance = options.importance,
        visibility = options.visibility,
        recordPolicy = options.recordPolicy,
        replyToMessageId = options.replyToMessageId,
        correlationId = options.correlationId,
    )
}

public data class PluginMessagePublishResult(
    val accepted: Boolean,
    val messageId: String? = null,
    val targetCount: Int = 0,
    val newDeliveryCount: Int = 0,
    val existingDeliveryCount: Int = 0,
    val message: String = "",
) {
    public companion object {
        public fun accepted(
            messageId: String,
            targetCount: Int,
            newDeliveryCount: Int,
            existingDeliveryCount: Int,
        ): PluginMessagePublishResult = PluginMessagePublishResult(
            accepted = true,
            messageId = messageId,
            targetCount = targetCount,
            newDeliveryCount = newDeliveryCount,
            existingDeliveryCount = existingDeliveryCount,
        )

        public fun rejected(
            messageId: String,
            targetCount: Int,
            newDeliveryCount: Int,
            existingDeliveryCount: Int,
            message: String,
        ): PluginMessagePublishResult = PluginMessagePublishResult(
            accepted = false,
            messageId = messageId,
            targetCount = targetCount,
            newDeliveryCount = newDeliveryCount,
            existingDeliveryCount = existingDeliveryCount,
            message = message,
        )

        public fun failed(message: String): PluginMessagePublishResult = PluginMessagePublishResult(
            accepted = false,
            message = message,
        )
    }
}

public fun interface PluginMessagePublishSink {
    public suspend fun publish(request: PluginMessagePublishRequest): PluginMessagePublishResult
}

public object NoopPluginMessagePublisher : PluginMessagePublisher {
    override suspend fun sendBatches(
        targets: List<TargetAddress>,
        batches: List<MessageBatch>,
        renderVariant: String?,
        options: PluginMessagePublishOptions,
    ): PluginMessagePublishResult = PluginMessagePublishResult.failed("插件消息发布器未配置")
}

public object NoopPluginMessagePublishSink : PluginMessagePublishSink {
    override suspend fun publish(request: PluginMessagePublishRequest): PluginMessagePublishResult =
        PluginMessagePublishResult.failed("插件消息发布器未配置")
}
