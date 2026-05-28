package top.colter.dynamic.core.data

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

/**
 * A normalized feed post/update.
 *
 * The core model keeps platform semantics in labels, metrics, attachments and
 * references. Rendering choices live outside this class.
 */
@Serializable
public data class Dynamic(
    override val platform: PlatformDescriptor,
    val dynamicId: String,
    override val publisher: PublisherSnapshot,
    override val time: Long,
    override val link: String,
    override val observedAtEpochSeconds: Long? = null,

    val labels: List<DynamicLabel> = emptyList(),
    val title: String? = null,
    val content: DynamicContent? = null,
    val attachments: List<DynamicAttachment> = emptyList(),
    val metrics: List<DynamicMetric> = emptyList(),
    val references: List<DynamicReference> = emptyList(),
    val extensions: Map<String, JsonElement> = emptyMap(),
) : SourceUpdate {
    override val updateId: String
        get() = dynamicId

    override val updateType: String
        get() = "dynamic"
}

@Serializable
public data class DynamicLabel(
    val text: String,
    val kind: DynamicLabelKind = DynamicLabelKind.NOTICE,
    val sourceKey: String? = null,
)

@Serializable
public enum class DynamicLabelKind {
    NOTICE,
    BADGE,
    WARNING,
    TAG,
}

@Serializable
public data class DynamicMetric(
    val key: String,
    val raw: Long? = null,
    val display: String? = null,
)

@Serializable
public data class DynamicReference(
    val kind: DynamicReferenceKind,
    val update: Dynamic? = null,
    val updateType: String? = update?.updateType,
    val platformId: String? = update?.platform?.id,
    val publisherExternalId: String? = update?.publisher?.externalId,
    val updateId: String? = update?.dynamicId,
    val link: String? = update?.link,
)

@Serializable
public enum class DynamicReferenceKind {
    REPOST,
    QUOTE,
    ORIGIN,
}
