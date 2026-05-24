package top.colter.dynamic.core.repository

import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import org.jetbrains.exposed.v1.jdbc.update
import top.colter.dynamic.core.data.PublisherCursor
import top.colter.dynamic.core.table.PublisherCursorTable
import java.util.LinkedHashSet

public object PublisherCursorRepository {
    private const val MAX_RECENT_DYNAMIC_IDS: Int = 50

    public fun findByPublisherId(publisherId: Int): PublisherCursor? {
        return transaction {
            PublisherCursorTable
                .selectAll()
                .where { PublisherCursorTable.publisherId eq publisherId }
                .firstOrNull()
                ?.toPublisherCursor()
        }
    }

    public fun hasSeen(publisherId: Int, dynamicId: String): Boolean {
        val state = findByPublisherId(publisherId) ?: return false
        return state.lastSeenDynamicId == dynamicId || state.recentDynamicIds.contains(dynamicId)
    }

    public fun markSeen(publisherId: Int, dynamicId: String, timestamp: Long): PublisherCursor {
        val previous = findByPublisherId(publisherId)
        val recentDynamicIds = updateRecentDynamicIds(previous, dynamicId)
        val updated = PublisherCursor(
            publisherId = publisherId,
            lastSeenDynamicId = dynamicId,
            lastSeenAt = timestamp,
            recentDynamicIds = recentDynamicIds,
        )

        transaction {
            if (previous == null) {
                PublisherCursorTable.insert {
                    it[PublisherCursorTable.publisherId] = updated.publisherId
                    it[PublisherCursorTable.lastSeenDynamicId] = updated.lastSeenDynamicId
                    it[PublisherCursorTable.lastSeenAt] = updated.lastSeenAt
                    it[PublisherCursorTable.recentDynamicIds] = updated.recentDynamicIds.joinToString(",")
                }
            } else {
                PublisherCursorTable.update({ PublisherCursorTable.publisherId eq publisherId }) {
                    it[PublisherCursorTable.lastSeenDynamicId] = updated.lastSeenDynamicId
                    it[PublisherCursorTable.lastSeenAt] = updated.lastSeenAt
                    it[PublisherCursorTable.recentDynamicIds] = updated.recentDynamicIds.joinToString(",")
                }
            }
        }

        return updated
    }

    private fun updateRecentDynamicIds(previous: PublisherCursor?, dynamicId: String): List<String> {
        val dedupe = LinkedHashSet(previous?.recentDynamicIds ?: emptyList())
        dedupe.add(dynamicId)
        while (dedupe.size > MAX_RECENT_DYNAMIC_IDS) {
            dedupe.remove(dedupe.first())
        }
        return dedupe.toList()
    }
}

public fun ResultRow.toPublisherCursor(): PublisherCursor {
    return PublisherCursor(
        publisherId = this[PublisherCursorTable.publisherId],
        lastSeenDynamicId = this[PublisherCursorTable.lastSeenDynamicId],
        lastSeenAt = this[PublisherCursorTable.lastSeenAt],
        recentDynamicIds = this[PublisherCursorTable.recentDynamicIds]
            .split(",")
            .mapNotNull { it.trim().takeIf { item -> item.isNotEmpty() } },
    )
}
