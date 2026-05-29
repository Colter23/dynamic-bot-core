package top.colter.dynamic.core.data

public data class SourceCursor(
    val publisherId: Int,
    val sourceKey: String,
    val eventType: SourceEventType,
    val lastSeenUpdateKey: String,
    val lastSeenAtEpochSeconds: Long,
    val recentUpdateKeys: List<String> = emptyList(),
)
