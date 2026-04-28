package top.colter.dynamic.core.table

import org.jetbrains.exposed.dao.id.IntIdTable
import org.jetbrains.exposed.sql.Column


public object SubscribeTable: IntIdTable("subscribe") {
    public val sid: Column<String> = varchar(name = "sid", length = 50)
    public val pid: Column<String> = varchar(name = "pid", length = 50)

    init { uniqueIndex(sid, pid) }
}