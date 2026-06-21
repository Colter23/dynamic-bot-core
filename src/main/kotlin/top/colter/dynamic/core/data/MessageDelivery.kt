package top.colter.dynamic.core.data

import kotlinx.serialization.Serializable

@Serializable
public data class MessageDelivery(
    val id: Int,
    val messageId: String,
    val sourceUpdateKey: UpdateKey? = null,
    val renderVariant: String? = null,
    val messageKind: OutboundMessageKind = OutboundMessageKind.NORMAL,
    val messageImportance: MessageImportance = MessageImportance.NORMAL,
    val messageVisibility: MessageVisibility = MessageVisibility.DEFAULT,
    val messageRecordPolicyType: MessageRecordPolicyType = MessageRecordPolicyType.DURABLE,
    val transientExpiresAtEpochSeconds: Long? = null,
    val target: TargetAddress,
    val targetName: String? = null,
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

@Serializable
public enum class DeliveryStatus {
    PENDING,
    SENDING,
    SENT,
    SEND_UNKNOWN,
    PARTIALLY_SENT,
    FAILED,
}
