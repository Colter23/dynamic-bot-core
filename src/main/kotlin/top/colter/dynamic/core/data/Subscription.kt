package top.colter.dynamic.core.data

import kotlinx.serialization.Serializable

public data class Subscription(
    val id: Int,
    val subscriberId: Int,
    val publisherId: Int,
    val state: EntityState = EntityState.ACTIVE,
    val createdAtEpochSeconds: Long,
    val createdBy: Int = 0,
    val updatedAtEpochSeconds: Long,
    val policy: SubscriptionPolicy = SubscriptionPolicy.default(),
)

public data class SubscriptionSubscriber(
    val subscription: Subscription,
    val subscriber: Subscriber,
)

public data class PublisherSubscribers(
    val publisher: Publisher,
    val subscriptions: List<SubscriptionSubscriber>,
) {
    public val subscribers: List<Subscriber>
        get() = subscriptions.map { it.subscriber }
}

@Serializable
public data class SubscriptionPolicy(
    val enabledEvents: Set<SubscriptionEventKind> = setOf(SubscriptionEventKind.DYNAMIC),
    val mentionAllEvents: Set<SubscriptionEventKind> = emptySet(),
) {
    public fun accepts(update: SourceUpdate): Boolean {
        val kind = SubscriptionEventKind.from(update.eventType) ?: return false
        return kind in enabledEvents
    }

    public fun shouldMentionAll(update: SourceUpdate): Boolean {
        val kind = SubscriptionEventKind.from(update.eventType) ?: return false
        return kind in mentionAllEvents
    }

    public companion object {
        public fun default(): SubscriptionPolicy = SubscriptionPolicy()
    }
}

@Serializable
public enum class SubscriptionEventKind {
    DYNAMIC,
    LIVE_STARTED,
    LIVE_ENDED,
    ;

    public companion object {
        public fun from(eventType: SourceEventType): SubscriptionEventKind? {
            return when (eventType) {
                SourceEventType.DYNAMIC_CREATED -> DYNAMIC
                SourceEventType.LIVE_STARTED -> LIVE_STARTED
                SourceEventType.LIVE_ENDED -> LIVE_ENDED
                else -> null
            }
        }
    }
}
