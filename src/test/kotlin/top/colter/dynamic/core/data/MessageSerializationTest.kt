package top.colter.dynamic.core.data

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import top.colter.dynamic.core.plugin.OutboundMessagePublishRequest

class MessageSerializationTest {
    @Test
    fun shouldSerializeMergedForwardContent() {
        val message = Message(
            id = "message-1",
            time = 1_710_000_000,
            targets = listOf(TargetAddress.of("qq", TargetKind.GROUP, "10001")),
            batches = listOf(
                MessageBatch(
                    listOf(
                        MessageContent.Text("摘要"),
                        MessageContent.Forward(
                            fallbackText = "[合并转发] 原始内容",
                            title = "原始内容",
                            summary = "共 1 条内容",
                            sourceName = "Demo UP",
                            sourceAvatar = MediaRef("https://example.com/avatar.png", MediaKind.AVATAR),
                            nodes = listOf(
                                ForwardNode(
                                    senderId = "123",
                                    senderName = "Demo UP",
                                    senderAvatar = MediaRef("https://example.com/avatar.png", MediaKind.AVATAR),
                                    time = 1_710_000_000,
                                    batches = listOf(MessageBatch(listOf(MessageContent.Text("完整正文")))),
                                ),
                            ),
                        ),
                    ),
                ),
            ),
        )

        val json = coreJson.encodeToString(message)
        val decoded = coreJson.decodeFromString<Message>(json)

        assertTrue("\"type\":\"FORWARD\"" in json)
        val forward = assertIs<MessageContent.Forward>(decoded.batches.single().content[1])
        assertEquals("原始内容", forward.title)
        assertEquals("Demo UP", forward.nodes.single().senderName)
        assertEquals("完整正文", forward.nodes.single().batches.single().content.single().fallbackText)
    }

    @Test
    fun shouldSerializeOutboundPolicyAndDefaultWhenAbsent() {
        val message = Message(
            id = "message-policy",
            time = 1_710_000_000,
            sourcePlugin = "main",
            kind = OutboundMessageKind.PROGRESS,
            importance = MessageImportance.LOW,
            visibility = MessageVisibility.INTERNAL,
            recordPolicy = MessageRecordPolicy.Transient(),
            replyToMessageId = "incoming-1",
            correlationId = "trace-1",
            deliveryPolicy = MessageDeliveryPolicy(retry = false, expiresAtEpochSeconds = 1_710_000_060),
            targets = listOf(TargetAddress.of("qq", TargetKind.GROUP, "10001")),
            batches = listOf(MessageBatch(listOf(MessageContent.Text("hello")))),
        )

        val json = coreJson.encodeToString(message)
        val decoded = coreJson.decodeFromString<Message>(json)

        assertTrue("\"deliveryPolicy\"" in json)
        assertTrue("\"recordPolicy\":{\"type\":\"TRANSIENT\"" in json)
        assertTrue("\"policyType\"" !in json)
        assertEquals("main", decoded.sourcePlugin)
        assertEquals(OutboundMessageKind.PROGRESS, decoded.kind)
        assertEquals(MessageImportance.LOW, decoded.importance)
        assertEquals(MessageVisibility.INTERNAL, decoded.visibility)
        assertEquals(MessageRecordPolicy.Transient(), decoded.recordPolicy)
        assertEquals(MessageRecordPolicyType.TRANSIENT, decoded.recordPolicy.policyType)
        assertEquals("incoming-1", decoded.replyToMessageId)
        assertEquals("trace-1", decoded.correlationId)
        assertEquals(false, decoded.deliveryPolicy.retry)
        assertEquals(1_710_000_060, decoded.deliveryPolicy.expiresAtEpochSeconds)

        val legacyJson = """
            {
              "id":"legacy-message",
              "time":1710000000,
              "sourceUpdateKey":null,
              "renderVariant":null,
              "targets":[{"platformId":"qq","kind":"GROUP","externalId":"10001","scopeId":null,"threadId":null,"accountId":null}],
              "batches":[{"content":[{"type":"TEXT","fallbackText":"hello"}]}]
            }
        """.trimIndent()
        val legacyDecoded = coreJson.decodeFromString<Message>(legacyJson)

        assertEquals(null, legacyDecoded.sourcePlugin)
        assertEquals(OutboundMessageKind.NORMAL, legacyDecoded.kind)
        assertEquals(MessageImportance.NORMAL, legacyDecoded.importance)
        assertEquals(MessageVisibility.DEFAULT, legacyDecoded.visibility)
        assertEquals(MessageRecordPolicy.Durable, legacyDecoded.recordPolicy)
        assertEquals(null, legacyDecoded.replyToMessageId)
        assertEquals(null, legacyDecoded.correlationId)
        assertEquals(MessageDeliveryPolicy(), legacyDecoded.deliveryPolicy)
    }

    @Test
    fun shouldSerializeOutboundPublishRequestMetadata() {
        val updateKey = UpdateKey.of(
            PublisherKey.of("bilibili", PublisherKind.USER, "42"),
            SourceEventType.DYNAMIC_CREATED,
            "dynamic-1",
        )
        val request = OutboundMessagePublishRequest(
            sourcePlugin = "bilibili-plugin",
            messageId = "custom-message-id",
            sourceUpdateKey = updateKey,
            targets = listOf(TargetAddress.of("qq", TargetKind.GROUP, "10001")),
            batches = listOf(MessageBatch(listOf(MessageContent.Text("hello")))),
            renderVariant = "default",
        )

        val json = coreJson.encodeToString(request)
        val decoded = coreJson.decodeFromString<OutboundMessagePublishRequest>(json)

        assertTrue("\"messageId\":\"custom-message-id\"" in json)
        assertTrue("\"sourceUpdateKey\"" in json)
        assertEquals("custom-message-id", decoded.messageId)
        assertEquals(updateKey, decoded.sourceUpdateKey)
    }

    @Test
    fun shouldRejectNestedMergedForwardContent() {
        val nested = MessageContent.Forward(
            fallbackText = "nested",
            nodes = listOf(
                ForwardNode(
                    senderId = "1",
                    senderName = "sender",
                    time = 1,
                    batches = listOf(MessageBatch(listOf(MessageContent.Text("inner")))),
                ),
            ),
        )

        assertFailsWith<IllegalArgumentException> {
            ForwardNode(
                senderId = "1",
                senderName = "sender",
                time = 1,
                batches = listOf(MessageBatch(listOf(nested))),
            )
        }
    }
}
