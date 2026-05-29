package top.colter.dynamic.core.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject

@Serializable
public data class SourceUpdate(
    val key: UpdateKey,
    val publisher: PublisherInfo,
    val occurredAtEpochSeconds: Long,
    val observedAtEpochSeconds: Long? = null,
    val link: String? = null,
    val payload: SourcePayload,
    val sourceExtra: JsonObject? = null,
) {
    public val platformId: PlatformId
        get() = key.platformId

    public val eventType: SourceEventType
        get() = key.eventType
}

@Serializable
public sealed interface SourcePayload

@Serializable
@SerialName("DYNAMIC")
public data class DynamicPayload(
    val labels: List<DynamicLabel> = emptyList(),
    val title: String? = null,
    val content: DynamicContent? = null,
    val attachments: List<DynamicAttachment> = emptyList(),
    val metrics: List<DynamicMetric> = emptyList(),
    val references: List<SourceUpdateReference> = emptyList(),
) : SourcePayload

@Serializable
@SerialName("LIVE")
public data class LivePayload(
    val roomId: String,
    val title: String,
    val area: String? = null,
    @MediaType(MediaKind.COVER)
    val cover: MediaRef? = null,
    val status: LiveStatus,
    val previousStatus: LiveStatus? = null,
    val startedAtEpochSeconds: Long? = null,
    val endedAtEpochSeconds: Long? = null,
) : SourcePayload

@Serializable
public enum class LiveStatus {
    CLOSE,
    OPEN,
    ROUND,
}

public data class PublisherLiveStatus(
    val publisherId: Int,
    val roomId: String,
    val status: LiveStatus,
    val title: String,
    val cover: MediaRef? = null,
    val area: String? = null,
    val startedAtEpochSeconds: Long? = null,
    val lastObservedAtEpochSeconds: Long,
)
