package top.colter.dynamic.core.repository

import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.core.statements.UpdateBuilder
import org.jetbrains.exposed.v1.jdbc.insertIgnore
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import org.jetbrains.exposed.v1.jdbc.update
import top.colter.dynamic.core.data.DeliveryStatus
import top.colter.dynamic.core.data.Message
import top.colter.dynamic.core.data.MessageDelivery
import top.colter.dynamic.core.data.PlatformId
import top.colter.dynamic.core.data.TargetAddress
import top.colter.dynamic.core.table.MessageDeliveryTable
import top.colter.dynamic.core.tools.nowInstant

public object MessageDeliveryRepository {
    public fun createPending(message: Message): List<MessageDelivery> {
        return transaction {
            message.targets.forEach { target ->
                MessageDeliveryTable.insertIgnore {
                    val now = nowInstant()
                    it[messageId] = message.id
                    it[sourceUpdateKey] = message.sourceUpdateKey
                    it[renderVariant] = message.renderVariant
                    it.writeTarget(target)
                    it[status] = DeliveryStatus.PENDING
                    it[attempts] = 0
                    it[sinkMessageId] = null
                    it[lastError] = null
                    it[createdAt] = now
                    it[updatedAt] = now
                }
            }
            findByMessageIdInCurrentTransaction(message.id)
        }
    }

    public fun markSent(messageId: String, target: TargetAddress, sinkMessageId: String? = null): Boolean {
        return updateStatus(messageId, target, DeliveryStatus.SENT, null, sinkMessageId)
    }

    public fun markFailed(messageId: String, target: TargetAddress, error: String?): Boolean {
        return updateStatus(messageId, target, DeliveryStatus.FAILED, error?.take(500), null)
    }

    public fun countByStatus(status: DeliveryStatus): Long {
        return transaction {
            MessageDeliveryTable.selectAll().where { MessageDeliveryTable.status eq status }.count()
        }
    }

    public fun findByMessageId(messageId: String): List<MessageDelivery> {
        return transaction { findByMessageIdInCurrentTransaction(messageId) }
    }

    private fun updateStatus(
        messageId: String,
        target: TargetAddress,
        status: DeliveryStatus,
        error: String?,
        sinkMessageId: String?,
    ): Boolean {
        return transaction {
            val filter = targetFilter(messageId, target)
            val currentAttempts = MessageDeliveryTable
                .selectAll()
                .where(filter)
                .firstOrNull()
                ?.get(MessageDeliveryTable.attempts)
                ?: return@transaction false

            MessageDeliveryTable.update({ filter }) {
                it[MessageDeliveryTable.status] = status
                it[attempts] = currentAttempts + 1
                it[MessageDeliveryTable.sinkMessageId] = sinkMessageId
                it[lastError] = error
                it[updatedAt] = nowInstant()
            } > 0
        }
    }

    private fun targetFilter(messageId: String, target: TargetAddress): org.jetbrains.exposed.v1.core.Op<Boolean> {
        return (MessageDeliveryTable.messageId eq messageId) and
            (MessageDeliveryTable.platformId eq target.platformId.value) and
            (MessageDeliveryTable.targetKind eq target.kind) and
            (MessageDeliveryTable.targetId eq target.externalId) and
            (MessageDeliveryTable.scopeId eq target.scopeId) and
            (MessageDeliveryTable.threadId eq target.threadId) and
            (MessageDeliveryTable.accountId eq target.accountId)
    }

    private fun findByMessageIdInCurrentTransaction(messageId: String): List<MessageDelivery> {
        return MessageDeliveryTable
            .selectAll()
            .where { MessageDeliveryTable.messageId eq messageId }
            .map { it.toMessageDelivery() }
    }
}

private fun UpdateBuilder<*>.writeTarget(target: TargetAddress) {
    this[MessageDeliveryTable.platformId] = target.platformId.value
    this[MessageDeliveryTable.targetKind] = target.kind
    this[MessageDeliveryTable.targetId] = target.externalId
    this[MessageDeliveryTable.scopeId] = target.scopeId
    this[MessageDeliveryTable.threadId] = target.threadId
    this[MessageDeliveryTable.accountId] = target.accountId
    this[MessageDeliveryTable.targetMetadata] = encodeMetadata(target.metadata)
}

public fun ResultRow.toMessageDelivery(): MessageDelivery = MessageDelivery(
    id = this[MessageDeliveryTable.id].value,
    messageId = this[MessageDeliveryTable.messageId],
    sourceUpdateKey = this[MessageDeliveryTable.sourceUpdateKey],
    renderVariant = this[MessageDeliveryTable.renderVariant],
    target = TargetAddress(
        platformId = PlatformId.of(this[MessageDeliveryTable.platformId]),
        kind = this[MessageDeliveryTable.targetKind],
        externalId = this[MessageDeliveryTable.targetId],
        scopeId = this[MessageDeliveryTable.scopeId],
        threadId = this[MessageDeliveryTable.threadId],
        accountId = this[MessageDeliveryTable.accountId],
        metadata = decodeMetadata(this[MessageDeliveryTable.targetMetadata]),
    ),
    status = this[MessageDeliveryTable.status],
    attempts = this[MessageDeliveryTable.attempts],
    sinkMessageId = this[MessageDeliveryTable.sinkMessageId],
    lastError = this[MessageDeliveryTable.lastError],
    createdAtEpochSeconds = this[MessageDeliveryTable.createdAt].epochSeconds,
    updatedAtEpochSeconds = this[MessageDeliveryTable.updatedAt].epochSeconds,
)
