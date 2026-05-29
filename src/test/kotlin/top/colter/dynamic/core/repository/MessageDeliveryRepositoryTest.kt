package top.colter.dynamic.core.repository

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import top.colter.dynamic.core.data.DeliveryStatus
import top.colter.dynamic.core.data.Message
import top.colter.dynamic.core.data.MessageBatch
import top.colter.dynamic.core.data.MessageContent
import top.colter.dynamic.core.data.TargetKind
import top.colter.dynamic.core.initTestDatabase
import top.colter.dynamic.core.testTargetAddress

class MessageDeliveryRepositoryTest {
    @Test
    fun shouldCreatePendingDeliveriesAndUpdateStatusPerStableTarget() {
        initTestDatabase("dynamic-bot-core-delivery-db")

        val group = testTargetAddress("onebot", TargetKind.GROUP, "10001")
        val user = testTargetAddress("onebot", TargetKind.USER, "20001")
        val message = Message(
            id = "message-123",
            time = 1L,
            targets = listOf(group, user),
            batches = listOf(MessageBatch(listOf(MessageContent.Text("hello")))),
        )

        val deliveries = MessageDeliveryRepository.createPending(message)
        val repeated = MessageDeliveryRepository.createPending(message)
        assertEquals(2, deliveries.size)
        assertEquals(2, repeated.size)
        assertEquals(2, MessageDeliveryRepository.countByStatus(DeliveryStatus.PENDING))

        assertTrue(MessageDeliveryRepository.markSent(message.id, group))
        assertTrue(MessageDeliveryRepository.markFailed(message.id, user, "network"))

        assertEquals(1, MessageDeliveryRepository.countByStatus(DeliveryStatus.SENT))
        assertEquals(1, MessageDeliveryRepository.countByStatus(DeliveryStatus.FAILED))
        assertEquals(listOf(1, 1), MessageDeliveryRepository.findByMessageId(message.id).map { it.attempts }.sorted())
    }
}
