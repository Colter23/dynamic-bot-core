package top.colter.dynamic.core.data

private const val SECONDS_PER_MINUTE: Long = 60L

public fun SourceCursor.hasSeen(updateKey: String): Boolean {
    return lastSeenUpdateKey == updateKey || recentUpdateKeys.contains(updateKey)
}

public fun SourceCursor.replayLowerBoundAtEpochSeconds(
    replayWindowMinutes: Int,
    nowEpochSeconds: Long = System.currentTimeMillis() / 1000,
): Long? {
    if (replayWindowMinutes <= 0) return null

    val windowStartAt = nowEpochSeconds - replayWindowMinutes.coerceAtLeast(0).toLong() * SECONDS_PER_MINUTE
    return maxOf(lastSeenAtEpochSeconds, windowStartAt)
}
