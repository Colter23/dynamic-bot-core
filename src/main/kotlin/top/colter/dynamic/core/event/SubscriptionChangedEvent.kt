package top.colter.dynamic.core.event

import top.colter.dynamic.core.data.Publisher
import top.colter.dynamic.core.data.Subscriber
import top.colter.dynamic.core.data.Subscription

public enum class SubscriptionChangeType {
    SUBSCRIBED,
    UPDATED,
    UNSUBSCRIBED,
}

public data class SubscriptionChangedEvent(
    val changeType: SubscriptionChangeType,
    val subscription: Subscription,
    val publisher: Publisher,
    val subscriber: Subscriber,
    val changedAtEpochSeconds: Long,
)
