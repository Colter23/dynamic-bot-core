package top.colter.dynamic.core.data

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString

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
