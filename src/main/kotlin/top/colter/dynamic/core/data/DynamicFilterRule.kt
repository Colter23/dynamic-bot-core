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
public enum class TextMatchMode {
    CONTAINS,
    REGEX,
}

@Serializable
public sealed interface FilterCondition {
    @Serializable
    @SerialName("HAS_ELEMENT")
    public data class HasElement(
        val kind: DynamicBlockKind,
    ) : FilterCondition

    @Serializable
    @SerialName("TEXT_MATCH")
    public data class TextMatch(
        val text: String,
        val mode: TextMatchMode = TextMatchMode.CONTAINS,
        val ignoreCase: Boolean = mode == TextMatchMode.CONTAINS,
    ) : FilterCondition
}
