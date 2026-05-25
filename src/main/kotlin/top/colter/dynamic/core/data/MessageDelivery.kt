package top.colter.dynamic.core.data

public data class MessageDelivery(
    val id: Int,
    val messageId: Long,
    val target: MessageTarget,
    val status: DeliveryStatus,
    val attempts: Int,
    val lastError: String? = null,
    val createdAtEpochSeconds: Long,
    val updatedAtEpochSeconds: Long,
)

public enum class DeliveryStatus {
    PENDING,
    SENT,
    FAILED,
}
