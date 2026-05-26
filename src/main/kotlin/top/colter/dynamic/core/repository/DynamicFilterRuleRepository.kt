package top.colter.dynamic.core.repository

import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.dao.id.EntityID
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.core.inList
import org.jetbrains.exposed.v1.jdbc.deleteWhere
import org.jetbrains.exposed.v1.jdbc.insertAndGetId
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import top.colter.dynamic.core.data.DynamicElementType
import top.colter.dynamic.core.data.DynamicFilterMatcher
import top.colter.dynamic.core.data.DynamicFilterRule
import top.colter.dynamic.core.data.DynamicFilterRuleType
import top.colter.dynamic.core.table.DynamicFilterRuleTable
import top.colter.dynamic.core.table.SubscriptionTable
import top.colter.dynamic.core.tools.nowInstant

public object DynamicFilterRuleRepository {
    public fun addElementRule(
        subscriptionId: Int,
        element: DynamicElementType,
    ): UpsertResult<DynamicFilterRule> {
        return addRule(
            subscriptionId = subscriptionId,
            ruleType = DynamicFilterRuleType.ELEMENT,
            matcher = DynamicFilterMatcher.HAS_ELEMENT,
            value = element.name,
        )
    }

    public fun addContentRule(
        subscriptionId: Int,
        matcher: DynamicFilterMatcher,
        value: String,
    ): UpsertResult<DynamicFilterRule> {
        val normalizedValue = value.trim()
        require(matcher == DynamicFilterMatcher.KEYWORD || matcher == DynamicFilterMatcher.REGEX) {
            "content filter matcher must be KEYWORD or REGEX"
        }
        if (matcher == DynamicFilterMatcher.REGEX) {
            Regex(normalizedValue)
        }
        return addRule(
            subscriptionId = subscriptionId,
            ruleType = DynamicFilterRuleType.CONTENT,
            matcher = matcher,
            value = normalizedValue,
        )
    }

    public fun findBySubscriptionId(subscriptionId: Int): List<DynamicFilterRule> {
        return transaction {
            DynamicFilterRuleTable
                .selectAll()
                .where { DynamicFilterRuleTable.subscriptionId eq EntityID(subscriptionId, SubscriptionTable) }
                .map { it.toDynamicFilterRule() }
        }
    }

    public fun findBySubscriptionIds(subscriptionIds: Collection<Int>): Map<Int, List<DynamicFilterRule>> {
        if (subscriptionIds.isEmpty()) return emptyMap()
        val ids = subscriptionIds.distinct()
        return transaction {
            DynamicFilterRuleTable
                .selectAll()
                .where { DynamicFilterRuleTable.subscriptionId inList ids.map { EntityID(it, SubscriptionTable) } }
                .map { it.toDynamicFilterRule() }
                .groupBy { it.subscriptionId }
        }
    }

    public fun findById(id: Int): DynamicFilterRule? {
        return transaction {
            DynamicFilterRuleTable
                .selectAll()
                .where { DynamicFilterRuleTable.id eq id }
                .firstOrNull()
                ?.toDynamicFilterRule()
        }
    }

    public fun removeById(id: Int): Boolean {
        return transaction {
            DynamicFilterRuleTable.deleteWhere { DynamicFilterRuleTable.id eq id } > 0
        }
    }

    public fun clearBySubscriptionId(subscriptionId: Int): Int {
        return transaction {
            DynamicFilterRuleTable.deleteWhere {
                DynamicFilterRuleTable.subscriptionId eq EntityID(subscriptionId, SubscriptionTable)
            }
        }
    }

    public fun findAll(): List<DynamicFilterRule> {
        return transaction {
            DynamicFilterRuleTable.selectAll().map { it.toDynamicFilterRule() }
        }
    }

    private fun addRule(
        subscriptionId: Int,
        ruleType: DynamicFilterRuleType,
        matcher: DynamicFilterMatcher,
        value: String,
    ): UpsertResult<DynamicFilterRule> {
        val normalizedValue = value.trim()
        require(normalizedValue.isNotBlank()) { "filter value must not be blank" }
        require(SubscriptionRepository.findById(subscriptionId) != null) { "subscriptionId does not exist: $subscriptionId" }

        return transaction {
            val existed = DynamicFilterRuleTable
                .selectAll()
                .where {
                    (DynamicFilterRuleTable.subscriptionId eq EntityID(subscriptionId, SubscriptionTable)) and
                        (DynamicFilterRuleTable.ruleType eq ruleType) and
                        (DynamicFilterRuleTable.matcher eq matcher) and
                        (DynamicFilterRuleTable.value eq normalizedValue)
                }
                .firstOrNull()
                ?.toDynamicFilterRule()

            if (existed != null) {
                UpsertResult(value = existed, created = false, updated = false)
            } else {
                val now = nowInstant()
                val id = DynamicFilterRuleTable.insertAndGetId {
                    it[DynamicFilterRuleTable.subscriptionId] = EntityID(subscriptionId, SubscriptionTable)
                    it[DynamicFilterRuleTable.ruleType] = ruleType
                    it[DynamicFilterRuleTable.matcher] = matcher
                    it[DynamicFilterRuleTable.value] = normalizedValue
                    it[enabled] = true
                    it[createdAt] = now
                }.value
                UpsertResult(
                    value = DynamicFilterRule(
                        id = id,
                        subscriptionId = subscriptionId,
                        ruleType = ruleType,
                        matcher = matcher,
                        value = normalizedValue,
                        enabled = true,
                        createdAtEpochSeconds = now.epochSeconds,
                    ),
                    created = true,
                    updated = false,
                )
            }
        }
    }
}

public fun ResultRow.toDynamicFilterRule(): DynamicFilterRule = DynamicFilterRule(
    id = this[DynamicFilterRuleTable.id].value,
    subscriptionId = this[DynamicFilterRuleTable.subscriptionId].value,
    ruleType = this[DynamicFilterRuleTable.ruleType],
    matcher = this[DynamicFilterRuleTable.matcher],
    value = this[DynamicFilterRuleTable.value],
    enabled = this[DynamicFilterRuleTable.enabled],
    createdAtEpochSeconds = this[DynamicFilterRuleTable.createdAt].epochSeconds,
)
