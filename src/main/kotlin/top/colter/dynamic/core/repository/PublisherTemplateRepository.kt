package top.colter.dynamic.core.repository

import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.dao.id.EntityID
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.deleteWhere
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import org.jetbrains.exposed.v1.jdbc.update
import top.colter.dynamic.core.table.PublisherTable
import top.colter.dynamic.core.table.TemplateRuleTable

public data class TemplateRule(
    val id: Int,
    val publisherId: Int?,
    val platformId: String?,
    val dynamicType: String?,
    val templateName: String,
    val priority: Int,
)

public data class PublisherTemplateBinding(
    val publisherId: Int,
    val templateName: String,
)

public object PublisherTemplateRepository {
    public fun setPublisherTemplate(publisherId: Int, templateName: String): Boolean {
        require(templateName.isNotBlank()) { "templateName must not be blank" }
        require(PublisherRepository.findById(publisherId) != null) { "publisherId does not exist: $publisherId" }

        return transaction {
            val existed = TemplateRuleTable
                .selectAll()
                .where { TemplateRuleTable.publisherId eq EntityID(publisherId, PublisherTable) }
                .map { it.toTemplateRule() }
                .firstOrNull { it.platformId == null && it.dynamicType == null }

            if (existed == null) {
                TemplateRuleTable.insert {
                    it[TemplateRuleTable.publisherId] = EntityID(publisherId, PublisherTable)
                    it[platformId] = null
                    it[dynamicType] = null
                    it[TemplateRuleTable.templateName] = templateName
                    it[priority] = 100
                }
                true
            } else {
                if (existed.templateName != templateName) {
                    TemplateRuleTable.update({ TemplateRuleTable.id eq existed.id }) {
                        it[TemplateRuleTable.templateName] = templateName
                    }
                }
                existed.templateName != templateName
            }
        }
    }

    public fun setPlatformTemplate(platformId: String, dynamicType: String?, templateName: String): Boolean {
        require(platformId.isNotBlank()) { "platformId must not be blank" }
        require(templateName.isNotBlank()) { "templateName must not be blank" }

        return transaction {
            val existed = TemplateRuleTable
                .selectAll()
                .map { it.toTemplateRule() }
                .firstOrNull { it.publisherId == null && it.platformId == platformId && it.dynamicType == dynamicType }

            if (existed == null) {
                TemplateRuleTable.insert {
                    it[publisherId] = null
                    it[TemplateRuleTable.platformId] = platformId
                    it[TemplateRuleTable.dynamicType] = dynamicType
                    it[TemplateRuleTable.templateName] = templateName
                    it[priority] = 10
                }
                true
            } else {
                if (existed.templateName != templateName) {
                    TemplateRuleTable.update({ TemplateRuleTable.id eq existed.id }) {
                        it[TemplateRuleTable.templateName] = templateName
                    }
                }
                existed.templateName != templateName
            }
        }
    }

    public fun findTemplateName(
        publisherId: Int,
        platformId: String,
        dynamicType: String?,
    ): String? {
        return transaction {
            TemplateRuleTable
                .selectAll()
                .map { it.toTemplateRule() }
                .filter { rule ->
                    (rule.publisherId == null || rule.publisherId == publisherId) &&
                        (rule.platformId == null || rule.platformId == platformId) &&
                        (rule.dynamicType == null || rule.dynamicType == dynamicType)
                }
                .maxWithOrNull(
                    compareBy<TemplateRule> { it.priority }
                        .thenBy { if (it.publisherId == publisherId) 1 else 0 }
                        .thenBy { if (it.dynamicType == dynamicType && it.dynamicType != null) 1 else 0 }
                )
                ?.templateName
        }
    }

    public fun removePublisherTemplate(publisherId: Int): Boolean {
        return transaction {
            val rules = TemplateRuleTable
                .selectAll()
                .where { TemplateRuleTable.publisherId eq EntityID(publisherId, PublisherTable) }
                .map { it.toTemplateRule() }
                .filter { it.platformId == null && it.dynamicType == null }

            rules.fold(false) { removed, rule ->
                (TemplateRuleTable.deleteWhere { TemplateRuleTable.id eq rule.id } > 0) || removed
            }
        }
    }

    public fun findPublisherBindings(): List<PublisherTemplateBinding> {
        return transaction {
            TemplateRuleTable
                .selectAll()
                .map { it.toTemplateRule() }
                .filter { it.publisherId != null && it.platformId == null && it.dynamicType == null }
                .map { PublisherTemplateBinding(it.publisherId!!, it.templateName) }
        }
    }

    public fun findAll(): List<TemplateRule> {
        return transaction {
            TemplateRuleTable.selectAll().map { it.toTemplateRule() }
        }
    }
}

public fun ResultRow.toTemplateRule(): TemplateRule = TemplateRule(
    id = this[TemplateRuleTable.id].value,
    publisherId = this[TemplateRuleTable.publisherId]?.value,
    platformId = this[TemplateRuleTable.platformId],
    dynamicType = this[TemplateRuleTable.dynamicType],
    templateName = this[TemplateRuleTable.templateName],
    priority = this[TemplateRuleTable.priority],
)
