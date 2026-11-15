package top.colter.dynamic.core.event

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SourceUpdateDeliveryModeTest {
    @Test
    fun `delivery tag does not choose business policy`() {
        val request = SourceUpdatePublishRequest("test", top.colter.dynamic.core.testDynamicUpdate(),
            deliveryTag = SourceUpdateDeliveryTags.LINK_PREVIEW)
        assertEquals(SourceUpdateDeliveryMode.SUBSCRIPTION, request.deliveryMode)
        assertEquals(SourceUpdateDeliveryMode.MANUAL_QUERY, request.copy(deliveryMode = SourceUpdateDeliveryMode.MANUAL_QUERY).deliveryMode)
    }

    @Test
    fun `should treat unknown tag as subscription delivery`() {
        assertFalse(SourceUpdateDeliveryMode.SUBSCRIPTION.isOnDemandPreview)
        assertTrue(SourceUpdateDeliveryMode.LINK_PREVIEW.isOnDemandPreview)
        assertTrue(SourceUpdateDeliveryMode.MANUAL_QUERY.isOnDemandPreview)
    }
}
