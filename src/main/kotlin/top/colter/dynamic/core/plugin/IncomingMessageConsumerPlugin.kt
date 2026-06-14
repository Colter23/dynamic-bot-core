package top.colter.dynamic.core.plugin

import top.colter.dynamic.core.data.IncomingMessage
import top.colter.dynamic.core.data.PlatformId
import top.colter.dynamic.core.data.TargetKind

public data class IncomingMessageFilter(
    val platformIds: Set<PlatformId> = emptySet(),
    val targetKinds: Set<TargetKind> = emptySet(),
    val requireRawPayload: Boolean = false,
) {
    public fun matches(message: IncomingMessage): Boolean {
        if (platformIds.isNotEmpty() && message.platformId !in platformIds) return false
        if (targetKinds.isNotEmpty() && message.target.kind !in targetKinds) return false
        if (requireRawPayload && message.rawPayload.isBlank()) return false
        return true
    }
}

public interface IncomingMessageConsumerPlugin : Plugin {
    public val incomingMessageFilter: IncomingMessageFilter
        get() = IncomingMessageFilter()

    public suspend fun onIncomingMessage(message: IncomingMessage)
}

public fun interface IncomingMessagePublisher {
    public suspend fun publish(message: IncomingMessage)
}

public object NoopIncomingMessagePublisher : IncomingMessagePublisher {
    override suspend fun publish(message: IncomingMessage) {
    }
}
