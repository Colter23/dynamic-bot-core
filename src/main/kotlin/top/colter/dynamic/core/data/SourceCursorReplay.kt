package top.colter.dynamic.core.data

private const val SECONDS_PER_HOUR: Long = 60L * 60L

public fun SourceCursor.hasSeen(updateKey: String): Boolean {
    return lastSeenUpdateKey == updateKey || recentUpdateKeys.contains(updateKey)
}

public fun SourceCursor.replayLowerBoundAtEpochSeconds(
    replayWindowHours: Int,
    nowEpochSeconds: Long = System.currentTimeMillis() / 1000,
): Long? {
    if (replayWindowHours <= 0) return null

    val windowStartAt = nowEpochSeconds - replayWindowHours.coerceAtLeast(0).toLong() * SECONDS_PER_HOUR
    return maxOf(lastSeenAtEpochSeconds, windowStartAt)
}

