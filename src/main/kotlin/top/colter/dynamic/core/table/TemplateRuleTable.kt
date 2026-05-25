package top.colter.dynamic.core.table

import org.jetbrains.exposed.v1.core.Column
import org.jetbrains.exposed.v1.core.dao.id.EntityID
import org.jetbrains.exposed.v1.core.dao.id.IntIdTable

public object TemplateRuleTable : IntIdTable("template_rule") {
    public val publisherId: Column<EntityID<Int>?> = optReference("publisher_id", PublisherTable)
    public val platformId: Column<String?> = varchar(name = "platform_id", length = 50).nullable()
    public val dynamicType: Column<String?> = varchar(name = "dynamic_type", length = 50).nullable()
    public val templateName: Column<String> = varchar(name = "template_name", length = 100)
    public val priority: Column<Int> = integer(name = "priority").default(0)

    init {
        index(isUnique = false, publisherId)
        index(isUnique = false, platformId, dynamicType)
    }
}
