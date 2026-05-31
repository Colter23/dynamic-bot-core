package top.colter.dynamic.core.data

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SourceCursorReplayTest {
    @Test
    fun replayLowerBoundShouldRespectWindowAndLastSeen() {
        val cursor = SourceCursor(
            publisherId = 1,
            sourceKey = "dynamic",
            eventType = SourceEventType.DYNAMIC_CREATED,
            lastSeenUpdateKey = "d3",
            lastSeenAtEpochSeconds = 1_000_000,
            recentUpdateKeys = listOf("d1", "d2"),
        )

        assertNull(cursor.replayLowerBoundAtEpochSeconds(0, nowEpochSeconds = 1_010_000L))
        assertEquals(1_009_880L, cursor.replayLowerBoundAtEpochSeconds(2, nowEpochSeconds = 1_010_000L))
    }

    @Test
    fun hasSeenShouldCheckLastSeenAndRecentKeys() {
        val cursor = SourceCursor(
            publisherId = 1,
            sourceKey = "dynamic",
            eventType = SourceEventType.DYNAMIC_CREATED,
            lastSeenUpdateKey = "d3",
            lastSeenAtEpochSeconds = 1_000_000,
            recentUpdateKeys = listOf("d1", "d2"),
        )

        assertTrue(cursor.hasSeen("d3"))
        assertTrue(cursor.hasSeen("d1"))
        assertFalse(cursor.hasSeen("d4"))
    }
}
