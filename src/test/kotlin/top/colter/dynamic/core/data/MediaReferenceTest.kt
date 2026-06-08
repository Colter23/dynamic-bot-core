package top.colter.dynamic.core.data

import kotlin.test.Test
import kotlin.test.assertEquals
import top.colter.dynamic.core.testDynamicUpdate
import top.colter.dynamic.core.testMedia
import top.colter.dynamic.core.testPublisherInfo

class MediaReferenceTest {
    @Test
    fun mediaReferencesShouldTraverseExplicitSourceUpdateFields() {
        val origin = testDynamicUpdate(
            externalId = "origin-1",
            payload = DynamicPayload(
                blocks = listOf(
                    TextBlock(
                        DynamicContent(
                            listOf(
                                DynamicContentNodeEmoji(
                                    text = "[origin]",
                                    image = testMedia("https://example.com/origin-emoji.png", MediaKind.EMOJI),
                                ),
                            ),
                        ),
                    ),
                    ImageGridBlock(
                        images = listOf(
                            ImageItem(testMedia("https://example.com/origin-image.png", MediaKind.IMAGE)),
                        ),
                    ),
                ),
            ),
        )
        val update = testDynamicUpdate(
            publisher = testPublisherInfo(
                avatar = testMedia("https://example.com/avatar.png", MediaKind.AVATAR),
                banner = testMedia("https://example.com/banner.png", MediaKind.COVER),
                pendant = testMedia("https://example.com/pendant.png", MediaKind.AVATAR),
            ),
            payload = DynamicPayload(
                blocks = listOf(
                    TextBlock(
                        DynamicContent(
                            listOf(
                                DynamicContentNodeEmoji(
                                    text = "[doge]",
                                    image = testMedia("https://example.com/emoji.png", MediaKind.EMOJI),
                                ),
                                DynamicContentNodeLink(
                                    text = "link",
                                    icon = DynamicContentIcon(
                                        platformId = PlatformId.of("bilibili"),
                                        assetKey = "content.icon.link",
                                    ),
                                ),
                            ),
                        ),
                    ),
                    ImageGridBlock(
                        images = listOf(
                            ImageItem(testMedia("https://example.com/image.png", MediaKind.IMAGE)),
                        ),
                    ),
                    MediaCardBlock(
                        style = MediaCardStyle.LARGE,
                        card = DynamicMediaCard(
                            kind = DynamicMediaCardKind.VIDEO,
                            id = "BV1",
                            title = "video",
                            cover = testMedia("https://example.com/video-cover.png", MediaKind.COVER),
                            mediaUri = "https://example.com/video.mp4",
                        ),
                    ),
                    MediaCardBlock(
                        style = MediaCardStyle.LARGE,
                        card = DynamicMediaCard(
                            kind = DynamicMediaCardKind.ARTICLE,
                            sourceKind = "article",
                            title = "card",
                            cover = testMedia("https://example.com/card-cover.png", MediaKind.COVER),
                        ),
                    ),
                    PollBlock(
                        title = "poll",
                        options = listOf(PollOption(text = "A")),
                    ),
                    RepostBlock(
                        referenceKind = DynamicReferenceKind.ORIGIN,
                        key = origin.key,
                        embedded = origin,
                    ),
                ),
            ),
        )

        val references = update.mediaReferences().associate { it.media.uri to it.kind }

        assertEquals(MediaKind.AVATAR, references["https://example.com/avatar.png"])
        assertEquals(MediaKind.COVER, references["https://example.com/banner.png"])
        assertEquals(MediaKind.AVATAR, references["https://example.com/pendant.png"])
        assertEquals(MediaKind.EMOJI, references["https://example.com/emoji.png"])
        assertEquals(MediaKind.IMAGE, references["https://example.com/image.png"])
        assertEquals(MediaKind.COVER, references["https://example.com/video-cover.png"])
        assertEquals(MediaKind.VIDEO, references["https://example.com/video.mp4"])
        assertEquals(MediaKind.COVER, references["https://example.com/card-cover.png"])
        assertEquals(MediaKind.AVATAR, references["https://example.com/123.png"])
        assertEquals(MediaKind.EMOJI, references["https://example.com/origin-emoji.png"])
        assertEquals(MediaKind.IMAGE, references["https://example.com/origin-image.png"])
        assertEquals(11, references.size)
    }

    @Test
    fun mediaReferencesShouldTraverseLiveCover() {
        val update = testDynamicUpdate(
            eventType = SourceEventType.LIVE_STARTED,
            externalId = "room-1",
            payload = LivePayload(
                roomId = "1",
                title = "live",
                cover = testMedia("https://example.com/live.png", MediaKind.COVER),
                status = LiveStatus.OPEN,
            ),
        )

        assertEquals(
            MediaReference(testMedia("https://example.com/live.png", MediaKind.COVER), MediaKind.COVER),
            update.mediaReferences().last(),
        )
    }
}
