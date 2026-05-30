package top.colter.dynamic.core.plugin

import top.colter.dynamic.core.data.Publisher
import top.colter.dynamic.core.data.PublisherLiveStatus
import top.colter.dynamic.core.data.PublisherSubscribers
import top.colter.dynamic.core.data.SourceCursor
import top.colter.dynamic.core.data.SourceEventType
import top.colter.dynamic.core.data.Subscriber

public interface SourceStateStore {
    public fun findCursor(
        publisherId: Int,
        sourceKey: String,
        eventType: SourceEventType,
    ): SourceCursor?

    public fun ensureCursorBaseline(
        publisherId: Int,
        sourceKey: String,
        eventType: SourceEventType,
        timestamp: Long,
    ): SourceCursor

    public fun markCursorSeen(
        publisherId: Int,
        sourceKey: String,
        eventType: SourceEventType,
        updateKey: String,
        timestamp: Long,
    ): SourceCursor

    public fun findLatestLiveStatus(publisherId: Int): PublisherLiveStatus?

    public fun saveLiveStatus(state: PublisherLiveStatus): PublisherLiveStatus
}

public interface SubscriptionQueryService {
    public fun findActivePublisherWithSubscribersById(publisherId: Int): PublisherSubscribers?

    public fun findActivePublishersWithSubscribersBySourcePlatform(platformId: String): Map<Publisher, List<Subscriber>>
}
