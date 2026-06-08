package top.colter.dynamic.core.data

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import top.colter.dynamic.core.data.coreJson
import top.colter.dynamic.core.plugin.PluginDescriptor
import top.colter.dynamic.core.plugin.PlatformDrawAssetDescriptor
import top.colter.dynamic.core.plugin.PlatformDrawAssetKind
import top.colter.dynamic.core.testDynamicUpdate
import top.colter.dynamic.core.testMedia
import top.colter.dynamic.core.testPublisherInfo

class SourceUpdateSerializationTest {
    @Test
    fun shouldSerializeDynamicPollAndEmbeddedOriginReference() {
        val origin = testDynamicUpdate(
            externalId = "origin-1",
            payload = DynamicPayload(blocks = listOf(TextBlock(DynamicContent.text("origin")))),
        )
        val update = testDynamicUpdate(
            payload = DynamicPayload(
                blocks = listOf(
                    PollBlock(
                        id = "vote-1",
                        title = "vote",
                        options = listOf(PollOption(id = "a", text = "A", votes = 10)),
                        status = PollStatus.OPEN,
                    ),
                    RepostBlock(
                        referenceKind = DynamicReferenceKind.ORIGIN,
                        key = origin.key,
                        embedded = origin,
                    ),
                ),
            ),
            sourceExtra = buildJsonObject { put("rawType", "DYNAMIC_TYPE_POLL") },
        )

        val json = coreJson.encodeToString(update)
        val decoded = coreJson.decodeFromString<SourceUpdate>(json)

        assertTrue("\"eventType\":\"dynamic.created\"" in json)
        assertTrue("\"type\":\"POLL\"" in json)
        assertTrue("\"sourceExtra\":{\"rawType\":\"DYNAMIC_TYPE_POLL\"}" in json)
        val payload = assertIs<DynamicPayload>(decoded.payload)
        assertIs<PollBlock>(payload.blocks[0])
        assertEquals("origin-1", assertIs<RepostBlock>(payload.blocks[1]).embedded?.key?.externalId)
    }

    @Test
    fun shouldSerializeImageAndMediaCardBlocks() {
        val update = testDynamicUpdate(
            payload = DynamicPayload(
                blocks = listOf(
                    TextBlock(
                        DynamicContent(
                            listOf(
                                DynamicContentNodeText("hello "),
                                DynamicContentNodeLink(
                                    text = "BV1",
                                    icon = DynamicContentIcon(
                                        platformId = PlatformId.of("bilibili"),
                                        assetKey = "content.icon.video",
                                        alt = "视频",
                                    ),
                                    url = "https://www.bilibili.com/video/BV1",
                                ),
                            ),
                        ),
                    ),
                    ImageGridBlock(
                        images = listOf(ImageItem(testMedia("https://example.com/pic.png", MediaKind.IMAGE))),
                    ),
                    MediaCardBlock(
                        style = MediaCardStyle.SMALL,
                        card = DynamicMediaCard(
                            kind = DynamicMediaCardKind.VIDEO,
                            sourceKind = "bilibili.major.video",
                            id = "BV1",
                            title = "video",
                            cover = testMedia("https://example.com/cover.png", MediaKind.COVER),
                            durationSeconds = 60,
                            link = "https://www.bilibili.com/video/BV1",
                        ),
                    ),
                ),
            ),
        )

        val decoded = coreJson.decodeFromString<SourceUpdate>(coreJson.encodeToString(update))
        val payload = assertIs<DynamicPayload>(decoded.payload)

        assertIs<TextBlock>(payload.blocks[0])
        val linkNode = assertIs<DynamicContentNodeLink>(assertIs<TextBlock>(payload.blocks[0]).content.nodes[1])
        assertEquals("content.icon.video", linkNode.icon?.assetKey)
        assertEquals("bilibili", linkNode.icon?.platformId?.value)
        assertIs<ImageGridBlock>(payload.blocks[1])
        val card = assertIs<MediaCardBlock>(payload.blocks[2])
        assertEquals(MediaCardStyle.SMALL, card.style)
        assertEquals(DynamicBlockKind.VIDEO, card.blockKind)
    }

    @Test
    fun shouldSerializePublisherAvatarBadgeKey() {
        val update = testDynamicUpdate(
            publisher = testPublisherInfo(avatarBadgeKey = "avatarBadge.official.individual"),
        )

        val json = coreJson.encodeToString(update)
        val decoded = coreJson.decodeFromString<SourceUpdate>(json)

        assertTrue("\"avatarBadgeKey\":\"avatarBadge.official.individual\"" in json)
        assertEquals("avatarBadge.official.individual", decoded.publisher.avatarBadgeKey)
    }

    @Test
    fun pluginDescriptorShouldCarryDrawAssets() {
        val descriptor = PluginDescriptor(
            id = "bilibili-publisher",
            name = "Bilibili",
            version = "1.0.0",
            mainClass = "example.Plugin",
            drawAssets = listOf(
                PlatformDrawAssetDescriptor(
                    platformId = "bilibili",
                    key = "default.header",
                    kind = PlatformDrawAssetKind.DEFAULT_HEADER,
                    resourcePath = "draw/bilibili/header.png",
                    mimeType = "image/png",
                ),
            ),
        )

        assertEquals("default.header", descriptor.drawAssets.single().key)
        assertEquals(PlatformDrawAssetKind.DEFAULT_HEADER, descriptor.drawAssets.single().kind)
    }

    @Test
    fun shouldSerializeLiveStartAndEndByEventType() {
        val started = liveUpdate(SourceEventType.LIVE_STARTED, LiveStatus.OPEN)
        val ended = liveUpdate(SourceEventType.LIVE_ENDED, LiveStatus.CLOSE)

        val startedJson = coreJson.encodeToString(started)
        val endedJson = coreJson.encodeToString(ended)

        assertTrue("\"eventType\":\"live.started\"" in startedJson)
        assertTrue("\"eventType\":\"live.ended\"" in endedJson)
        assertEquals(SourceEventType.LIVE_STARTED, coreJson.decodeFromString<SourceUpdate>(startedJson).eventType)
        assertEquals(SourceEventType.LIVE_ENDED, coreJson.decodeFromString<SourceUpdate>(endedJson).eventType)
    }

    @Test
    fun subscriptionPolicyShouldSerializeEventTypeValues() {
        val policy = SubscriptionPolicy(
            enabledEvents = setOf(SubscriptionEventKind.DYNAMIC, SubscriptionEventKind.LIVE_STARTED),
            mentionAllEvents = setOf(SubscriptionEventKind.LIVE_STARTED),
        )

        val json = coreJson.encodeToString(policy)

        assertTrue("\"enabledEvents\":[\"DYNAMIC\",\"LIVE_STARTED\"]" in json)
        assertTrue("\"mentionAllEvents\":[\"LIVE_STARTED\"]" in json)
        assertEquals(policy, coreJson.decodeFromString<SubscriptionPolicy>(json))
    }

    private fun liveUpdate(eventType: SourceEventType, status: LiveStatus): SourceUpdate {
        return testDynamicUpdate(
            eventType = eventType,
            externalId = "room-1-${eventType.value}",
            payload = LivePayload(
                roomId = "1",
                title = "live",
                cover = testMedia("https://example.com/live.png", MediaKind.COVER),
                status = status,
            ),
        )
    }
}
