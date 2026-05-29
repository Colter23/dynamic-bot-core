package top.colter.dynamic.core.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

@Serializable
public data class SourceUpdate(
    val key: UpdateKey,
    val operation: UpdateOperation = UpdateOperation.CREATED,
    val publisher: PublisherSnapshot,
    val occurredAtEpochSeconds: Long,
    val observedAtEpochSeconds: Long? = null,
    val link: String? = null,
    val payload: SourcePayload,
    val metadata: Map<String, JsonElement> = emptyMap(),
) {
    public val platformId: PlatformId
        get() = key.platformId

    public val updateType: String
        get() = key.updateType
}

@Serializable
public enum class UpdateOperation {
    CREATED,
    UPDATED,
    DELETED,
    STATE_CHANGED,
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
    val extensions: Map<String, JsonElement> = emptyMap(),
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
    val change: LiveChange,
    val startedAtEpochSeconds: Long? = null,
    val endedAtEpochSeconds: Long? = null,
    val extensions: Map<String, JsonElement> = emptyMap(),
) : SourcePayload

@Serializable
@SerialName("UNKNOWN")
public data class UnknownPayload(
    val sourceType: String? = null,
    val data: JsonElement? = null,
) : SourcePayload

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
    val cover: MediaRef? = null,
    val area: String? = null,
    val startedAtEpochSeconds: Long? = null,
    val lastObservedAtEpochSeconds: Long,
)
