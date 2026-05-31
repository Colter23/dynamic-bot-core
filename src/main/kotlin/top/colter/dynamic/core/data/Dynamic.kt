package top.colter.dynamic.core.data

import kotlinx.serialization.Serializable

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
public enum class DynamicReferenceKind {
    REPOST,
    QUOTE,
    ORIGIN,
}
