package top.colter.dynamic.core.data

import kotlinx.serialization.Serializable

public interface SourceUpdate {
    public val platform: PlatformDescriptor
    public val publisher: Publisher
    public val time: Long
    public val link: String
    public val updateId: String
    public val updateType: String
}

@Serializable
public data class LiveStatusUpdate(
    override val platform: PlatformDescriptor,
    override val publisher: Publisher,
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
) : SourceUpdate {
    override val updateId: String
        get() = listOf(platform.id, publisher.id.toString(), "live", roomId, change.name, time.toString())
            .joinToString(":")

    override val updateType: String
        get() = change.updateType
}

public enum class LiveStatus {
    CLOSE,
    OPEN,
    ROUND,
}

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
