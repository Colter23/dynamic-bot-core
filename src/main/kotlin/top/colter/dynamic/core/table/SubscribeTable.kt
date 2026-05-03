package top.colter.dynamic.core.table

import org.jetbrains.exposed.v1.core.Column
import org.jetbrains.exposed.v1.core.dao.id.IntIdTable


public object SubscribeTable: IntIdTable("subscribe") {
    public val sid: Column<String> = varchar(name = "sid", length = 50)
    public val pid: Column<String> = varchar(name = "pid", length = 50)

    init { uniqueIndex(sid, pid) }
}
