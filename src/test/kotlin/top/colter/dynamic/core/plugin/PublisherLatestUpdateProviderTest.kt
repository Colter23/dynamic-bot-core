package top.colter.dynamic.core.plugin

import kotlin.test.Test
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import top.colter.dynamic.core.data.DynamicPayload
import top.colter.dynamic.core.data.LivePayload
import top.colter.dynamic.core.data.LiveStatus
import top.colter.dynamic.core.data.SourceEventType
import top.colter.dynamic.core.testDynamicUpdate

class PublisherLatestUpdateProviderTest {
    @Test
    fun `latest update result should accept dynamic payload`() {
        val result = PublisherLatestUpdateResult.Found(
            testDynamicUpdate(payload = DynamicPayload()),
        )

        assertIs<DynamicPayload>(result.update.payload)
    }

    @Test
    fun `latest update result should reject live payload`() {
        assertFailsWith<IllegalArgumentException> {
            PublisherLatestUpdateResult.Found(
                testDynamicUpdate(
                    eventType = SourceEventType.LIVE_STARTED,
                    payload = LivePayload(
                        roomId = "1",
                        title = "live",
                        status = LiveStatus.OPEN,
                    ),
                ),
            )
        }
    }
}
