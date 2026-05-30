package top.colter.dynamic.core.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
public data class DynamicFilterRule(
    val id: Int,
    val subscriptionId: Int,
    val condition: FilterCondition,
    val createdAtEpochSeconds: Long,
)

@Serializable
public sealed interface FilterCondition {
    @Serializable
    @SerialName("HAS_ATTACHMENT_KIND")
    public data class HasAttachmentKind(
        val kind: DynamicAttachmentKind,
    ) : FilterCondition

    @Serializable
    @SerialName("TEXT_CONTAINS")
    public data class TextContains(
        val value: String,
        val ignoreCase: Boolean = true,
    ) : FilterCondition

    @Serializable
    @SerialName("TEXT_REGEX")
    public data class TextRegex(
        val pattern: String,
    ) : FilterCondition

    @Serializable
    @SerialName("HAS_REFERENCE")
    public data class HasReference(
        val kind: DynamicReferenceKind? = null,
    ) : FilterCondition
}
