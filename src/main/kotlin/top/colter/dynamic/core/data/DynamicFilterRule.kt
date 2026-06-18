package top.colter.dynamic.core.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
public data class DynamicFilterRule(
    val id: Int,
    val subscriptionId: Int,
    val action: DynamicFilterAction = DynamicFilterAction.BLOCK,
    val condition: FilterCondition,
    val createdAtEpochSeconds: Long,
)

@Serializable
public enum class DynamicFilterAction {
    BLOCK,
    ALLOW,
}

@Serializable
public sealed interface FilterCondition {
    @Serializable
    @SerialName("HAS_ELEMENT")
    public data class HasElement(
        val kind: DynamicBlockKind,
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
}
