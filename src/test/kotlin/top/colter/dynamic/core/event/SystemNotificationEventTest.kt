package top.colter.dynamic.core.event

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.encodeToString
import kotlinx.serialization.decodeFromString
import top.colter.dynamic.core.data.coreJson

class SystemNotificationEventTest {
    @Test
    fun `notification request should serialize with severity and details`() {
        val request = SystemNotificationPublishRequest(
            type = "demo.event",
            severity = SystemNotificationSeverity.ERROR,
            title = "Demo",
            content = "Something happened",
            dedupeKey = "demo",
            details = mapOf("pluginId" to "demo-plugin"),
        )

        val encoded = coreJson.encodeToString(request)
        val decoded = coreJson.decodeFromString<SystemNotificationPublishRequest>(encoded)

        assertEquals(request, decoded)
    }

    @Test
    fun `noop publisher should ignore notification`() = runBlocking {
        val result = NoopSystemNotificationPublisher.publish(
            SystemNotificationPublishRequest(
                type = "demo.event",
                severity = SystemNotificationSeverity.WARN,
                title = "Demo",
                content = "Something happened",
            ),
        )

        assertFalse(result.accepted)
    }
}
