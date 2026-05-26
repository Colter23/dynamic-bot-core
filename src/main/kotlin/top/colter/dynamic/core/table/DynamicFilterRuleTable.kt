package top.colter.dynamic.core.table

import kotlin.time.Instant
import org.jetbrains.exposed.v1.core.Column
import org.jetbrains.exposed.v1.core.dao.id.EntityID
import org.jetbrains.exposed.v1.core.dao.id.IntIdTable
import org.jetbrains.exposed.v1.datetime.timestamp
import top.colter.dynamic.core.data.DynamicFilterMatcher
import top.colter.dynamic.core.data.DynamicFilterRuleType
import top.colter.dynamic.core.tools.nowInstant

public object DynamicFilterRuleTable : IntIdTable("dynamic_filter_rule") {
    public val subscriptionId: Column<EntityID<Int>> = reference("subscription_id", SubscriptionTable)
    public val ruleType: Column<DynamicFilterRuleType> = enumerationByName<DynamicFilterRuleType>("rule_type", 20)
    public val matcher: Column<DynamicFilterMatcher> = enumerationByName<DynamicFilterMatcher>("matcher", 20)
    public val value: Column<String> = varchar(name = "value", length = 1000)
    public val enabled: Column<Boolean> = bool(name = "enabled").default(true)
    public val createdAt: Column<Instant> = timestamp(name = "created_at").clientDefault { nowInstant() }

    init {
        uniqueIndex(subscriptionId, ruleType, matcher, value)
        index(isUnique = false, subscriptionId)
        index(isUnique = false, enabled)
    }
}
