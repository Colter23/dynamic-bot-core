package top.colter.dynamic.core.data

import kotlinx.serialization.Serializable

@Serializable
public data class DynamicFilterRule(
    val id: Int,
    val subscriptionId: Int,
    val ruleType: DynamicFilterRuleType,
    val matcher: DynamicFilterMatcher,
    val value: String,
    val enabled: Boolean = true,
    val createdAtEpochSeconds: Long,
)

@Serializable
public enum class DynamicFilterRuleType {
    ELEMENT,
    CONTENT,
}

@Serializable
public enum class DynamicFilterMatcher {
    HAS_ELEMENT,
    KEYWORD,
    REGEX,
}

@Serializable
public enum class DynamicElementType {
    TEXT,
    IMAGE,
    VIDEO,
    AUDIO,
    CARD,
    POLL,
    TAG,
    FILE,
    ORIGIN,
}
