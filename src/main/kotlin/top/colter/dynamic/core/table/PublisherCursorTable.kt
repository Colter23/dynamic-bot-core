package top.colter.dynamic.core.table

import org.jetbrains.exposed.v1.core.Column
import org.jetbrains.exposed.v1.core.dao.id.IntIdTable

public object PublisherCursorTable : IntIdTable("publisher_cursor") {
    public val publisherId: Column<Int> = integer(name = "publisher_id")
    public val lastSeenDynamicId: Column<String> = varchar(name = "last_seen_dynamic_id", length = 100)
    public val lastSeenAt: Column<Long> = long(name = "last_seen_at")
    public val recentDynamicIds: Column<String> = text(name = "recent_dynamic_ids").default("")

    init {
        uniqueIndex(publisherId)
    }
}
