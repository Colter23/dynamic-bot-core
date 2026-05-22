package top.colter.dynamic.core.table

import org.jetbrains.exposed.v1.core.Column
import org.jetbrains.exposed.v1.core.dao.id.IntIdTable

public object PublisherTemplateTable : IntIdTable("publisher_template") {
    public val pid: Column<String> = varchar(name = "pid", length = 50)
    public val templateName: Column<String> = varchar(name = "template_name", length = 100)

    init {
        uniqueIndex(pid)
    }
}
