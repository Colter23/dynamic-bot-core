package top.colter.dynamic.core.data

import kotlinx.serialization.Serializable

public interface SourceUpdate {
    public val platform: PlatformDescriptor
    public val publisher: PublisherSnapshot
    /** The platform event time, in epoch seconds. */
    public val time: Long
    /** When this update was observed by a frontend plugin, in epoch seconds. */
    public val observedAtEpochSeconds: Long?
    public val link: String
    public val updateId: String
    public val updateType: String

    public val platformId: String
        get() = platform.id

    public val key: SourceUpdateKey
        get() = SourceUpdateKey(
            platformId = platform.id,
            updateType = updateType,
            externalId = updateId,
            publisherExternalId = publisher.externalId.takeIf { it.isNotBlank() },
        )
}

@Serializable
public data class SourceUpdateKey(
    val platformId: String,
    val updateType: String,
    val externalId: String,
    val publisherExternalId: String? = null,
)

@Serializable
public data class LiveStatusUpdate(
    override val platform: PlatformDescriptor,
    override val publisher: PublisherSnapshot,
    val roomId: String,
    override val time: Long,
    val title: String,
    val area: String? = null,
    @ImgType(ImageType.COVER)
    val cover: LazyImage? = null,
    override val link: String,
    val status: LiveStatus,
    val previousStatus: LiveStatus? = null,
    val change: LiveChange,
    val startedAt: Long? = null,
    val endedAt: Long? = null,
    override val observedAtEpochSeconds: Long? = null,
) : SourceUpdate {
    override val updateId: String
        get() = listOf(platform.id, publisher.externalId, "live", roomId, change.name, time.toString())
            .joinToString(":")

    override val updateType: String
        get() = change.updateType
}

@Serializable
public enum class LiveStatus {
    CLOSE,
    OPEN,
    ROUND,
}

@Serializable
public enum class LiveChange(public val updateType: String) {
    STARTED("live_started"),
    ENDED("live_ended"),
}

public data class PublisherLiveStatus(
    val publisherId: Int,
    val roomId: String,
    val status: LiveStatus,
    val title: String,
    val cover: LazyImage? = null,
    val area: String? = null,
    val startedAtEpochSeconds: Long? = null,
    val lastObservedAtEpochSeconds: Long,
)
