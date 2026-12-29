package top.colter.dynamic.core.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.put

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

    public val templateType: String? get() = sourceExtra.templateType
    public val templateFields: Map<String, String> get() = sourceExtra.templateFields

    public fun withTemplate(
        templateType: String? = this.templateType,
        templateFields: Map<String, String> = this.templateFields,
    ): SourceUpdate = copy(sourceExtra = sourceExtra.withTemplateMeta(templateType, templateFields))
}

// 动态和解析结果共用保留键，避免改变旧插件使用的构造器和 copy 签名。
private const val TEMPLATE_META_KEY = "__template"
private const val TEMPLATE_TYPE_KEY = "type"
private const val TEMPLATE_FIELDS_KEY = "fields"

internal val JsonObject?.templateType: String?
    get() = (this?.get(TEMPLATE_META_KEY) as? JsonObject)
        ?.get(TEMPLATE_TYPE_KEY)
        ?.let { it as? JsonPrimitive }
        ?.contentOrNull
        ?.trim()
        ?.takeIf { it.isNotBlank() }

internal val JsonObject?.templateFields: Map<String, String>
    get() = (this?.get(TEMPLATE_META_KEY) as? JsonObject)
        ?.get(TEMPLATE_FIELDS_KEY)
        ?.let { it as? JsonObject }
        ?.entries
        ?.mapNotNull { (k, v) ->
            (v as? JsonPrimitive)?.contentOrNull?.let { k to it }
        }
        ?.toMap()
        .orEmpty()

internal fun JsonObject?.withTemplateMeta(templateType: String?, templateFields: Map<String, String>): JsonObject? {
    val normalizedType = templateType?.trim()?.takeIf { it.isNotBlank() }
    val baseEntries = this?.entries
        ?.filter { it.key != TEMPLATE_META_KEY }
        ?.associate { it.key to it.value }
        .orEmpty()
    val metaObject = if (normalizedType == null && templateFields.isEmpty()) {
        null
    } else {
        buildJsonObject {
            normalizedType?.let { put(TEMPLATE_TYPE_KEY, it) }
            if (templateFields.isNotEmpty()) {
                put(
                    TEMPLATE_FIELDS_KEY,
                    buildJsonObject {
                        templateFields.forEach { (k, v) -> put(k, v) }
                    },
                )
            }
        }
    }
    return if (baseEntries.isEmpty() && metaObject == null) {
        null
    } else {
        buildJsonObject {
            baseEntries.forEach { (k, v) -> put(k, v) }
            metaObject?.let { put(TEMPLATE_META_KEY, it) }
        }
    }
}

@Serializable
public sealed interface SourcePayload

@Serializable
@SerialName("DYNAMIC")
public data class DynamicPayload(
    val labels: List<DynamicLabel> = emptyList(),
    val title: String? = null,
    val blocks: List<DynamicBlock> = emptyList(),
    val metrics: List<DynamicMetric> = emptyList(),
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
    val statusText: String? = null,
    val previousStatus: LiveStatus? = null,
    val startedAtEpochSeconds: Long? = null,
    val endedAtEpochSeconds: Long? = null,
    val metrics: List<DynamicMetric> = emptyList(),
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
