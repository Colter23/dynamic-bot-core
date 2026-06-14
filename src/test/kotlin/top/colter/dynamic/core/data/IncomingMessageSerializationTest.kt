package top.colter.dynamic.core.data

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString

class IncomingMessageSerializationTest {
    @Test
    fun `incoming message should serialize segments and preserve unknown raw payload`() {
        val message = IncomingMessage(
            platformId = PlatformId.of("qq"),
            target = TargetAddress.of("qq", TargetKind.GROUP, "10001", accountId = "42"),
            senderId = "10086",
            botAccountId = "42",
            messageId = "123",
            replyTo = IncomingMessageReference(
                messageId = "100",
                senderId = "42",
                rawPayload = """{"type":"reply","data":{"id":"100"}}""",
            ),
            timestamp = 1_710_000_000,
            text = "@42 hello",
            mentions = setOf("42"),
            rawFormat = "onebot-v11-json",
            rawPayload = """{"message_id":123}""",
            segments = listOf(
                IncomingMessageSegment.Mention(
                    targetId = "42",
                    rawPayload = """{"type":"at","data":{"qq":"42"}}""",
                ),
                IncomingMessageSegment.Text(" hello"),
                IncomingMessageSegment.Unknown(
                    segmentType = "json",
                    rawPayload = """{"type":"json","data":{"data":"{}"}}""",
                ),
            ),
        )

        val json = coreJson.encodeToString(message)
        val decoded = coreJson.decodeFromString<IncomingMessage>(json)

        assertTrue("\"type\":\"UNKNOWN\"" in json)
        assertEquals(message.rawPayload, decoded.rawPayload)
        assertEquals("100", decoded.replyTo?.messageId)
        assertEquals("42", decoded.replyTo?.senderId)
        assertEquals(setOf("42"), decoded.mentions)
        val unknown = assertIs<IncomingMessageSegment.Unknown>(decoded.segments.last())
        assertEquals("json", unknown.segmentType)
        assertEquals("""{"type":"json","data":{"data":"{}"}}""", unknown.rawPayload)
    }
}
