package top.colter.dynamic.core.data

public data class MessageDelivery(
    val id: Int,
    val messageId: String,
    val sourceUpdateKey: UpdateKey? = null,
    val renderVariant: String? = null,
    val target: TargetAddress,
    val status: DeliveryStatus,
    val attempts: Int,
    val sinkMessageId: String? = null,
    val sinkRouteId: String? = null,
    val sinkAccountId: String? = null,
    val lastError: String? = null,
    val nextAttemptAtEpochSeconds: Long? = null,
    val lockedUntilEpochSeconds: Long? = null,
    val createdAtEpochSeconds: Long,
    val updatedAtEpochSeconds: Long,
)

public enum class DeliveryStatus {
    PENDING,
    SENDING,
    SENT,
    FAILED,
}
