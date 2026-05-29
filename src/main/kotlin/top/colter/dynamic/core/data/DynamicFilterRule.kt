package top.colter.dynamic.core.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
public data class DynamicFilterRule(
    val id: Int,
    val subscriptionId: Int,
    val action: FilterAction,
    val condition: FilterCondition,
    val priority: Int = 0,
    val enabled: Boolean = true,
    val createdAtEpochSeconds: Long,
)

@Serializable
public enum class FilterAction {
    BLOCK,
    ALLOW,
}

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

    @Serializable
    @SerialName("ANY_OF")
    public data class AnyOf(
        val conditions: List<FilterCondition>,
    ) : FilterCondition

    @Serializable
    @SerialName("ALL_OF")
    public data class AllOf(
        val conditions: List<FilterCondition>,
    ) : FilterCondition

    @Serializable
    @SerialName("NOT")
    public data class Not(
        val condition: FilterCondition,
    ) : FilterCondition
}
