package top.colter.dynamic.core.data

public data class DynamicFilterRule(
    val id: Int,
    val subscriptionId: Int,
    val ruleType: DynamicFilterRuleType,
    val matcher: DynamicFilterMatcher,
    val value: String,
    val enabled: Boolean = true,
    val createdAtEpochSeconds: Long,
)

public enum class DynamicFilterRuleType {
    ELEMENT,
    CONTENT,
}

public enum class DynamicFilterMatcher {
    HAS_ELEMENT,
    KEYWORD,
    REGEX,
}

public enum class DynamicElementType {
    TEXT,
    IMAGE,
    VIDEO,
    CARD,
    ORIGIN,
}
