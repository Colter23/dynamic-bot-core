package top.colter.dynamic.core.data

private const val SECONDS_PER_HOUR: Long = 60L * 60L

public fun PublisherCursor.hasSeen(dynamicId: String): Boolean {
    return lastSeenDynamicId == dynamicId || recentDynamicIds.contains(dynamicId)
}

public fun PublisherCursor.replayLowerBoundAtEpochSeconds(
    replayWindowHours: Int,
    nowEpochSeconds: Long = System.currentTimeMillis() / 1000,
): Long? {
    if (replayWindowHours <= 0) return null

    val windowStartAt = nowEpochSeconds - replayWindowHours.coerceAtLeast(0).toLong() * SECONDS_PER_HOUR
    return maxOf(lastSeenAt, windowStartAt)
}

