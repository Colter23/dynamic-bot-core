package top.colter.dynamic.core.data

public data class Subscription(
    val id: Int,
    val subscriberId: Int,
    val publisherId: Int,
    val createdAtEpochSeconds: Long,
)
