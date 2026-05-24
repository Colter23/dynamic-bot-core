package top.colter.dynamic.core.data

public data class PublisherCursor(
    val publisherId: Int,
    val lastSeenDynamicId: String,
    val lastSeenAt: Long,
    val recentDynamicIds: List<String> = emptyList(),
)
