package top.colter.dynamic.core.repository

import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.deleteWhere
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import org.jetbrains.exposed.v1.jdbc.update
import top.colter.dynamic.core.table.PublisherTemplateTable

public data class PublisherTemplateBinding(
    val publisherId: String,
    val templateName: String,
)

public object PublisherTemplateRepository {
    public fun setTemplate(publisherId: String, templateName: String): Boolean {
        require(publisherId.isNotBlank()) { "publisherId must not be blank" }
        require(templateName.isNotBlank()) { "templateName must not be blank" }

        return transaction {
            val existed = PublisherTemplateTable
                .selectAll()
                .where { PublisherTemplateTable.pid eq publisherId }
                .firstOrNull()

            if (existed == null) {
                PublisherTemplateTable.insert {
                    it[pid] = publisherId
                    it[PublisherTemplateTable.templateName] = templateName
                }
                true
            } else {
                val oldTemplateName = existed[PublisherTemplateTable.templateName]
                if (oldTemplateName != templateName) {
                    PublisherTemplateTable.update({ PublisherTemplateTable.pid eq publisherId }) {
                        it[PublisherTemplateTable.templateName] = templateName
                    }
                }
                oldTemplateName != templateName
            }
        }
    }

    public fun findTemplateNameByPublisherId(publisherId: String): String? {
        if (publisherId.isBlank()) return null
        return transaction {
            PublisherTemplateTable
                .selectAll()
                .where { PublisherTemplateTable.pid eq publisherId }
                .firstOrNull()
                ?.get(PublisherTemplateTable.templateName)
        }
    }

    public fun removeTemplate(publisherId: String): Boolean {
        if (publisherId.isBlank()) return false
        return transaction {
            PublisherTemplateTable.deleteWhere { pid eq publisherId } > 0
        }
    }

    public fun findAll(): List<PublisherTemplateBinding> {
        return transaction {
            PublisherTemplateTable
                .selectAll()
                .map {
                    PublisherTemplateBinding(
                        publisherId = it[PublisherTemplateTable.pid],
                        templateName = it[PublisherTemplateTable.templateName],
                    )
                }
        }
    }
}
