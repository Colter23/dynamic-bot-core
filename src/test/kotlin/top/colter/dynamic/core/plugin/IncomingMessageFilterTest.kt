package top.colter.dynamic.core.plugin

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import top.colter.dynamic.core.data.CommandContext
import top.colter.dynamic.core.data.IncomingMessageAuditMode
import top.colter.dynamic.core.data.IncomingMessage
import top.colter.dynamic.core.data.PlatformId
import top.colter.dynamic.core.data.TargetAddress
import top.colter.dynamic.core.data.TargetKind

class IncomingMessageFilterTest {
    @Test
    fun `default filter should receive plain and non text only`() {
        val filter = IncomingMessageFilter()

        assertEquals(IncomingMessageAuditMode.NONE, filter.auditMode)
        assertEquals(IncomingBotDispatchPolicy.CANONICAL, filter.botDispatchPolicy)
        assertFalse(filter.matches(context(IncomingMessageIntent.Command)))
        assertFalse(filter.matches(context(IncomingMessageIntent.LinkText)))
        assertTrue(filter.matches(context(IncomingMessageIntent.PlainText)))
        assertTrue(filter.matches(context(IncomingMessageIntent.NonText)))
    }

    @Test
    fun `filter should explicitly opt in command and link messages`() {
        val filter = IncomingMessageFilter(
            receiveCommandMessages = true,
            receiveLinkMessages = true,
        )

        assertTrue(filter.matches(context(IncomingMessageIntent.Command)))
        assertTrue(filter.matches(context(IncomingMessageIntent.LinkText)))
    }

    @Test
    fun `filter should expose explicit incoming audit mode`() {
        val filter = IncomingMessageFilter(auditMode = IncomingMessageAuditMode.TRACE)

        assertEquals(IncomingMessageAuditMode.TRACE, filter.auditMode)
    }

    private fun context(intent: IncomingMessageIntent): IncomingMessageDispatchContext {
        val message = IncomingMessage(
            platformId = PlatformId.of("qq"),
            target = TargetAddress.of("qq", TargetKind.GROUP, "10001"),
            senderId = "20001",
            text = "hello",
        )
        return IncomingMessageDispatchContext(
            message = message,
            sourcePlugin = "test",
            traceId = "trace",
            replyToMessageId = "reply",
            commandContext = CommandContext(
                target = message.target,
                senderId = message.senderId,
            ),
            rawText = message.text,
            intent = intent,
        )
    }
}
