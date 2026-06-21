package top.colter.dynamic.core.plugin

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlinx.coroutines.runBlocking
import top.colter.dynamic.core.data.MessageContent
import top.colter.dynamic.core.data.MessageRecordPolicy
import top.colter.dynamic.core.data.OutboundMessageKind
import top.colter.dynamic.core.data.TargetAddress
import top.colter.dynamic.core.data.TargetKind

class PluginMessagePublisherTest {
    @Test
    fun `publish options should validate expiration seconds`() {
        assertEquals(1, PluginMessagePublishOptions(expiresInSeconds = 1).expiresInSeconds)

        assertFailsWith<IllegalArgumentException> {
            PluginMessagePublishOptions(expiresInSeconds = 0)
        }
    }

    @Test
    fun `publish options should default to transient interaction reply`() {
        val options = PluginMessagePublishOptions()

        assertEquals(null, options.retry)
        assertEquals(OutboundMessageKind.INTERACTION_REPLY, options.kind)
        assertEquals(MessageRecordPolicy.Transient(), options.recordPolicy)
    }

    @Test
    fun `send text should trim and reject blank content`() = runBlocking {
        val publisher = RecordingPluginMessagePublisher()

        publisher.sendText(
            target = TargetAddress.of("qq", TargetKind.GROUP, "10001"),
            text = " hello ",
        )

        val text = assertIs<MessageContent.Text>(publisher.batches.single().content.single())
        assertEquals("hello", text.fallbackText)

        assertFailsWith<IllegalArgumentException> {
            publisher.sendText(
                target = TargetAddress.of("qq", TargetKind.GROUP, "10001"),
                text = "   ",
            )
        }
    }

    private class RecordingPluginMessagePublisher : PluginMessagePublisher {
        lateinit var batches: List<top.colter.dynamic.core.data.MessageBatch>

        override suspend fun sendBatches(
            targets: List<TargetAddress>,
            batches: List<top.colter.dynamic.core.data.MessageBatch>,
            renderVariant: String?,
            options: PluginMessagePublishOptions,
        ): PluginMessagePublishResult {
            this.batches = batches
            return PluginMessagePublishResult.accepted(
                messageId = "message",
                targetCount = targets.size,
                newDeliveryCount = targets.size,
                existingDeliveryCount = 0,
            )
        }
    }
}
