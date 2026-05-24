package top.colter.dynamic.core.data

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PublisherCursorReplayTest {

    @Test
    fun replayLowerBoundShouldRespectWindowAndLastSeen() {
        val cursor = PublisherCursor(
            publisherId = 1,
            lastSeenDynamicId = "d3",
            lastSeenAt = 1_000_000,
            recentDynamicIds = listOf("d1", "d2"),
        )

        assertNull(cursor.replayLowerBoundAtEpochSeconds(0, nowEpochSeconds = 1_010_000L))
        assertEquals(1_002_800L, cursor.replayLowerBoundAtEpochSeconds(2, nowEpochSeconds = 1_010_000L))
    }

    @Test
    fun hasSeenShouldCheckLastSeenAndRecentIds() {
        val cursor = PublisherCursor(
            publisherId = 1,
            lastSeenDynamicId = "d3",
            lastSeenAt = 1_000_000,
            recentDynamicIds = listOf("d1", "d2"),
        )

        assertTrue(cursor.hasSeen("d3"))
        assertTrue(cursor.hasSeen("d1"))
        assertFalse(cursor.hasSeen("d4"))
    }
}
