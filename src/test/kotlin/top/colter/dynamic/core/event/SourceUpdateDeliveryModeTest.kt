package top.colter.dynamic.core.event

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SourceUpdateDeliveryModeTest {
    @Test
    fun `should resolve known delivery tags`() {
        assertEquals(
            SourceUpdateDeliveryMode.LINK_PREVIEW,
            SourceUpdateDeliveryTags.modeOf(SourceUpdateDeliveryTags.LINK_PREVIEW),
        )
        assertEquals(
            SourceUpdateDeliveryMode.MANUAL_QUERY,
            SourceUpdateDeliveryTags.modeOf(SourceUpdateDeliveryTags.MANUAL_QUERY),
        )
    }

    @Test
    fun `should treat unknown tag as subscription delivery`() {
        assertEquals(SourceUpdateDeliveryMode.SUBSCRIPTION, SourceUpdateDeliveryTags.modeOf("custom"))
        assertFalse(SourceUpdateDeliveryMode.SUBSCRIPTION.isOnDemandPreview)
        assertTrue(SourceUpdateDeliveryMode.LINK_PREVIEW.isOnDemandPreview)
        assertTrue(SourceUpdateDeliveryMode.MANUAL_QUERY.isOnDemandPreview)
    }
}
