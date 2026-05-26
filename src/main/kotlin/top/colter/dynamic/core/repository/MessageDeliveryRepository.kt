package top.colter.dynamic.core.repository

import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.insertIgnore
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import org.jetbrains.exposed.v1.jdbc.update
import top.colter.dynamic.core.data.DeliveryStatus
import top.colter.dynamic.core.data.Message
import top.colter.dynamic.core.data.MessageDelivery
import top.colter.dynamic.core.data.MessageTarget
import top.colter.dynamic.core.table.MessageDeliveryTable
import top.colter.dynamic.core.tools.nowInstant

public object MessageDeliveryRepository {
    public fun createPending(message: Message): List<MessageDelivery> {
        return transaction {
            message.targets.forEach { target ->
                MessageDeliveryTable.insertIgnore {
                    val now = nowInstant()
                    it[messageId] = message.id
                    it[platformId] = target.platformId
                    it[targetType] = target.type
                    it[targetId] = target.targetId
                    it[status] = DeliveryStatus.PENDING
                    it[attempts] = 0
                    it[lastError] = null
                    it[createdAt] = now
                    it[updatedAt] = now
                }
            }
            findByMessageIdInCurrentTransaction(message.id)
        }
    }

    public fun markSent(messageId: Long, target: MessageTarget): Boolean {
        return updateStatus(messageId, target, DeliveryStatus.SENT, null)
    }

    public fun markFailed(messageId: Long, target: MessageTarget, error: String?): Boolean {
        return updateStatus(messageId, target, DeliveryStatus.FAILED, error?.take(500))
    }

    public fun countByStatus(status: DeliveryStatus): Long {
        return transaction {
            MessageDeliveryTable.selectAll().where { MessageDeliveryTable.status eq status }.count()
        }
    }

    public fun findByMessageId(messageId: Long): List<MessageDelivery> {
        return transaction { findByMessageIdInCurrentTransaction(messageId) }
    }

    private fun updateStatus(
        messageId: Long,
        target: MessageTarget,
        status: DeliveryStatus,
        error: String?,
    ): Boolean {
        return transaction {
            val filter = {
                (MessageDeliveryTable.messageId eq messageId) and
                    (MessageDeliveryTable.platformId eq target.platformId) and
                    (MessageDeliveryTable.targetType eq target.type) and
                    (MessageDeliveryTable.targetId eq target.targetId)
            }
            val currentAttempts = MessageDeliveryTable
                .selectAll()
                .where(filter)
                .firstOrNull()
                ?.get(MessageDeliveryTable.attempts)
                ?: return@transaction false

            MessageDeliveryTable.update(filter) {
                it[MessageDeliveryTable.status] = status
                it[attempts] = currentAttempts + 1
                it[lastError] = error
                it[updatedAt] = nowInstant()
            } > 0
        }
    }

    private fun findByMessageIdInCurrentTransaction(messageId: Long): List<MessageDelivery> {
        return MessageDeliveryTable
            .selectAll()
            .where { MessageDeliveryTable.messageId eq messageId }
            .map { it.toMessageDelivery() }
    }
}

public fun ResultRow.toMessageDelivery(): MessageDelivery = MessageDelivery(
    id = this[MessageDeliveryTable.id].value,
    messageId = this[MessageDeliveryTable.messageId],
    target = MessageTarget(
        platformId = this[MessageDeliveryTable.platformId],
        type = this[MessageDeliveryTable.targetType],
        targetId = this[MessageDeliveryTable.targetId],
    ),
    status = this[MessageDeliveryTable.status],
    attempts = this[MessageDeliveryTable.attempts],
    lastError = this[MessageDeliveryTable.lastError],
    createdAtEpochSeconds = this[MessageDeliveryTable.createdAt].epochSeconds,
    updatedAtEpochSeconds = this[MessageDeliveryTable.updatedAt].epochSeconds,
)
