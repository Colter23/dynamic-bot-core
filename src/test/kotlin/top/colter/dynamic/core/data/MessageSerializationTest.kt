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
    fun messageBatchFormatRoundTripsAndLegacyCopyRetainsFormat() {
        val batch = MessageBatch(listOf(MessageContent.Text("hello")), format = "markdown")
        val decoded = coreJson.decodeFromString<MessageBatch>(coreJson.encodeToString(batch))

        assertEquals("markdown", decoded.format)
        assertEquals("markdown", decoded.copy(content = listOf(MessageContent.Text("updated"))).format)
        assertEquals(null, MessageBatch(listOf(MessageContent.Text("legacy"))).format)
        assertEquals(null, coreJson.decodeFromString<MessageBatch>("""{"content":[]}""").format)
        assertEquals(batch, MessageBatch::class.java.getMethod("copy", List::class.java).invoke(batch, batch.content))
        assertEquals(batch.copy(format = null), MessageBatch::class.java.getConstructor(List::class.java).newInstance(batch.content))
    }

    @Test
    fun formattedButtonsRetainActionsAndReadableFallback() {
        val text = MessageContent.Text.formatted(listOf(
            MessageTextRun("原文", action = MessageTextAction.OPEN_URL, url = "https://example.com"),
            MessageTextRun("\n"),
            MessageTextRun("帮助", action = MessageTextAction.SEND_COMMAND, actionData = "/db help", buttonStyle = MessageButtonStyle.PRIMARY),
        ))
        val batch = MessageBatch(listOf(text), "markdown")
        assertEquals("原文：https://example.com\n帮助：/db help", text.fallbackText)
        assertEquals(batch, coreJson.decodeFromString<MessageBatch>(coreJson.encodeToString(batch)))
    }

    @Test
    fun textFormattingShouldRoundTripWithLegacyPlainFallback() {
        val json = kotlinx.serialization.json.Json
        val old = json.decodeFromString<MessageContent.Text>("""{"fallbackText":"旧文本"}""")
        assertTrue(old.runs.isEmpty())
        val rich = MessageContent.Text.formatted(listOf(
            MessageTextRun("标题\n", MessageTextStyle.HEADING),
            MessageTextRun("原文", MessageTextStyle.LINK, "https://example.com/1"),
        ))
        assertEquals("标题\n原文：https://example.com/1", rich.fallbackText)
        assertEquals(rich, json.decodeFromString<MessageContent>(json.encodeToString<MessageContent>(rich)))
        assertEquals(rich, rich.copy())
        assertTrue(rich.copy(fallbackText = "替换").runs.isEmpty())
        assertEquals(old, MessageContent.Text::class.java.getConstructor(String::class.java).newInstance("旧文本"))
        assertEquals(old, MessageContent.Text::class.java.getMethod("copy", String::class.java).invoke(rich, "旧文本"))
    }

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
