package top.colter.dynamic.core.data

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import top.colter.dynamic.core.plugin.IncomingMessagePublishRequest

class IncomingMessageSerializationTest {
    @Test
    fun `incoming message should serialize segments and preserve unknown raw payload`() {
        val message = IncomingMessage(
            platformId = PlatformId.of("qq"),
            target = TargetAddress.of("qq", TargetKind.GROUP, "10001", accountId = "42"),
            senderId = "10086",
            senderName = "群内昵称",
            senderAvatar = MediaRef("https://example.com/avatar.png", MediaKind.AVATAR),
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
                IncomingMessageSegment.Link(
                    url = "https://b23.tv/demo",
                    title = "测试视频",
                    rawPayload = """{"type":"json","data":{"url":"https://b23.tv/demo"}}""",
                ),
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
        assertEquals(message.senderName, decoded.senderName)
        assertEquals(message.senderAvatar, decoded.senderAvatar)
        assertEquals("100", decoded.replyTo?.messageId)
        assertEquals("42", decoded.replyTo?.senderId)
        assertEquals(setOf("42"), decoded.mentions)
        val link = assertIs<IncomingMessageSegment.Link>(decoded.segments[2])
        assertEquals("https://b23.tv/demo", link.url)
        assertEquals("测试视频", link.title)
        val unknown = assertIs<IncomingMessageSegment.Unknown>(decoded.segments.last())
        assertEquals("json", unknown.segmentType)
        assertEquals("""{"type":"json","data":{"data":"{}"}}""", unknown.rawPayload)
    }

    @Test
    fun `incoming record policy should serialize trace retention`() {
        val policy: IncomingMessageRecordPolicy = IncomingMessageRecordPolicy.Trace()

        val json = coreJson.encodeToString(policy)
        val decoded = coreJson.decodeFromString<IncomingMessageRecordPolicy>(json)

        assertTrue("\"type\":\"TRACE\"" in json)
        val trace = assertIs<IncomingMessageRecordPolicy.Trace>(decoded)
        assertEquals(7L * 24 * 60 * 60, trace.retentionSeconds)
        assertEquals(IncomingMessageRecordPolicyType.TRACE, trace.policyType)
    }

    @Test
    fun `incoming publish request should serialize audit metadata`() {
        val request = IncomingMessagePublishRequest(
            message = IncomingMessage(
                platformId = PlatformId.of("onebot"),
                target = TargetAddress.of("onebot", TargetKind.GROUP, "10001"),
                senderId = "20001",
                messageId = "message-1",
                text = "/db help",
            ),
            traceId = "trace-1",
            replyToMessageId = "message-1",
            receivedAtEpochSeconds = 1_710_000_001,
            dedupeKey = "onebot:10001:message-1",
            sourceEventId = "event-1",
            recordPolicyHint = IncomingMessageRecordPolicy.Audit,
        )

        val json = coreJson.encodeToString(request)
        val decoded = coreJson.decodeFromString<IncomingMessagePublishRequest>(json)

        assertTrue("\"recordPolicyHint\":{\"type\":\"AUDIT\"}" in json)
        assertEquals("trace-1", decoded.traceId)
        assertEquals("message-1", decoded.replyToMessageId)
        assertEquals(1_710_000_001, decoded.receivedAtEpochSeconds)
        assertEquals("onebot:10001:message-1", decoded.dedupeKey)
        assertEquals("event-1", decoded.sourceEventId)
        assertEquals(IncomingMessageRecordPolicy.Audit, decoded.recordPolicyHint)
    }
}
