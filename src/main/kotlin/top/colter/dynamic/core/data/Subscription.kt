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
    val subscribers: List<Subscriber>,
)

@Serializable
public data class SubscriptionPolicy(
    val updateSelectors: List<UpdateSelector> = listOf(UpdateSelector.default()),
    val mentionRules: List<MentionRule> = emptyList(),
    val templateId: String? = null,
    val filtersEnabled: Boolean = true,
) {
    public companion object {
        public fun default(): SubscriptionPolicy = SubscriptionPolicy()
    }
}

@Serializable
public data class UpdateSelector(
    val eventTypes: Set<SourceEventType> = emptySet(),
    val attachmentKinds: Set<DynamicAttachmentKind> = emptySet(),
) {
    public fun matches(update: SourceUpdate): Boolean {
        if (eventTypes.isNotEmpty() && update.eventType !in eventTypes) return false
        if (attachmentKinds.isNotEmpty()) {
            val payload = update.payload as? DynamicPayload ?: return false
            if (payload.attachments.none { it.kind in attachmentKinds }) return false
        }
        return true
    }

    public companion object {
        public fun default(): UpdateSelector = UpdateSelector(eventTypes = setOf(SourceEventType.DYNAMIC_CREATED))
        public fun any(): UpdateSelector = UpdateSelector()
    }
}

@Serializable
public data class MentionRule(
    val selector: UpdateSelector,
    val mode: MentionMode,
)

@Serializable
public enum class MentionMode {
    NONE,
    MENTION_ALL,
}
