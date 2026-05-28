package top.colter.dynamic.core.table

import org.jetbrains.exposed.v1.core.Column
import org.jetbrains.exposed.v1.core.dao.id.EntityID
import org.jetbrains.exposed.v1.core.dao.id.IntIdTable
import top.colter.dynamic.core.data.SubscriptionAtAllType

public object SubscriptionAtAllTypeTable : IntIdTable("subscription_at_all_type") {
    public val subscriptionId: Column<EntityID<Int>> = reference("subscription_id", SubscriptionTable)
    public val atAllType: Column<SubscriptionAtAllType> = enumerationByName<SubscriptionAtAllType>("type", 20)

    init {
        uniqueIndex(subscriptionId, atAllType)
        index(isUnique = false, subscriptionId)
    }
}
