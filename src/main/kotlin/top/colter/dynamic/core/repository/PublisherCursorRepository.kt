package top.colter.dynamic.core.repository

import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.dao.id.EntityID
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.deleteWhere
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import org.jetbrains.exposed.v1.jdbc.update
import top.colter.dynamic.core.data.PublisherCursor
import top.colter.dynamic.core.data.hasSeen
import top.colter.dynamic.core.table.PublisherCursorTable
import top.colter.dynamic.core.table.PublisherTable
import java.util.LinkedHashSet

private val publisherCursorJson: Json = Json
private val recentDynamicIdsSerializer = ListSerializer(String.serializer())

public object PublisherCursorRepository {
    private const val MAX_RECENT_DYNAMIC_IDS: Int = 50
    private const val BASELINE_DYNAMIC_ID_PREFIX: String = "__baseline__"

    public fun findByPublisherId(publisherId: Int): PublisherCursor? {
        return transaction {
            PublisherCursorTable
                .selectAll()
                .where { PublisherCursorTable.publisherId eq EntityID(publisherId, PublisherTable) }
                .firstOrNull()
                ?.toPublisherCursor()
        }
    }

    public fun hasSeen(publisherId: Int, dynamicId: String): Boolean {
        val state = findByPublisherId(publisherId) ?: return false
        return state.hasSeen(dynamicId)
    }

    public fun ensureBaseline(publisherId: Int, timestamp: Long): PublisherCursor {
        findByPublisherId(publisherId)?.let { return it }
        return markSeen(publisherId, "$BASELINE_DYNAMIC_ID_PREFIX$timestamp", timestamp)
    }

    public fun markSeen(publisherId: Int, dynamicId: String, timestamp: Long): PublisherCursor {
        require(PublisherRepository.findById(publisherId) != null) { "publisherId does not exist: $publisherId" }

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
                    it[PublisherCursorTable.publisherId] = EntityID(updated.publisherId, PublisherTable)
                    it[PublisherCursorTable.lastSeenDynamicId] = updated.lastSeenDynamicId
                    it[PublisherCursorTable.lastSeenAt] = updated.lastSeenAt
                    it[PublisherCursorTable.recentDynamicIds] = encodeRecentDynamicIds(updated.recentDynamicIds)
                }
            } else {
                PublisherCursorTable.update({ PublisherCursorTable.publisherId eq EntityID(publisherId, PublisherTable) }) {
                    it[PublisherCursorTable.lastSeenDynamicId] = updated.lastSeenDynamicId
                    it[PublisherCursorTable.lastSeenAt] = updated.lastSeenAt
                    it[PublisherCursorTable.recentDynamicIds] = encodeRecentDynamicIds(updated.recentDynamicIds)
                }
            }
        }

        return updated
    }

    public fun deleteByPublisherId(publisherId: Int): Boolean {
        return transaction {
            PublisherCursorTable.deleteWhere {
                PublisherCursorTable.publisherId eq EntityID(publisherId, PublisherTable)
            } > 0
        }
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

private fun encodeRecentDynamicIds(ids: List<String>): String {
    return publisherCursorJson.encodeToString(recentDynamicIdsSerializer, ids)
}

private fun decodeRecentDynamicIds(value: String): List<String> {
    if (value.isBlank()) return emptyList()
    return publisherCursorJson.decodeFromString(recentDynamicIdsSerializer, value)
}

public fun ResultRow.toPublisherCursor(): PublisherCursor {
    return PublisherCursor(
        publisherId = this[PublisherCursorTable.publisherId].value,
        lastSeenDynamicId = this[PublisherCursorTable.lastSeenDynamicId],
        lastSeenAt = this[PublisherCursorTable.lastSeenAt],
        recentDynamicIds = decodeRecentDynamicIds(this[PublisherCursorTable.recentDynamicIds]),
    )
}
