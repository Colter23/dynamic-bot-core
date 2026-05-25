package top.colter.dynamic.core.repository

import top.colter.dynamic.core.data.DeliveryStatus
import top.colter.dynamic.core.data.Message
import top.colter.dynamic.core.data.MessageChain
import top.colter.dynamic.core.data.MessageContent
import top.colter.dynamic.core.data.MessageTarget
import top.colter.dynamic.core.data.SubscriberType
import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class MessageDeliveryRepositoryTest {
    @Test
    fun shouldCreatePendingDeliveriesAndUpdateStatusPerTarget() {
        val tempDir = createTempDirectory("dynamic-bot-core-delivery-db").toFile()
        PersistenceManager.init(tempDir.resolve("test.db").path)

        val group = MessageTarget("onebot", SubscriberType.GROUP, "10001")
        val user = MessageTarget("onebot", SubscriberType.USER, "20001")
        val message = Message(
            id = 123L,
            time = 1L,
            targets = listOf(group, user),
            chain = listOf(MessageChain(listOf(MessageContent.Text("hello")))),
        )

        val deliveries = MessageDeliveryRepository.createPending(message)
        assertEquals(2, deliveries.size)
        assertEquals(2, MessageDeliveryRepository.countByStatus(DeliveryStatus.PENDING))

        assertTrue(MessageDeliveryRepository.markSent(message.id, group))
        assertTrue(MessageDeliveryRepository.markFailed(message.id, user, "network"))

        assertEquals(1, MessageDeliveryRepository.countByStatus(DeliveryStatus.SENT))
        assertEquals(1, MessageDeliveryRepository.countByStatus(DeliveryStatus.FAILED))
        assertEquals(listOf(1, 1), MessageDeliveryRepository.findByMessageId(message.id).map { it.attempts }.sorted())
    }
}
