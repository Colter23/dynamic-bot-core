package top.colter.dynamic.core

import kotlinx.serialization.json.JsonObject
import top.colter.dynamic.core.data.DynamicContent
import top.colter.dynamic.core.data.DynamicPayload
import top.colter.dynamic.core.data.EntityState
import top.colter.dynamic.core.data.MediaKind
import top.colter.dynamic.core.data.MediaRef
import top.colter.dynamic.core.data.Publisher
import top.colter.dynamic.core.data.PublisherInfo
import top.colter.dynamic.core.data.PublisherKey
import top.colter.dynamic.core.data.PublisherKind
import top.colter.dynamic.core.data.SourceEventType
import top.colter.dynamic.core.data.SourcePayload
import top.colter.dynamic.core.data.SourceUpdate
import top.colter.dynamic.core.data.TextBlock
import top.colter.dynamic.core.data.UpdateKey

fun testMedia(
    uri: String,
    kind: MediaKind = MediaKind.OTHER,
    alt: String? = null,
): MediaRef = MediaRef(uri = uri, kind = kind, alt = alt)

fun testPublisherKey(
    platformId: String = "bilibili",
    externalId: String = "123",
    kind: PublisherKind = PublisherKind.USER,
): PublisherKey = PublisherKey.of(platformId = platformId, kind = kind, externalId = externalId)

fun testPublisherInfo(
    key: PublisherKey = testPublisherKey(),
    name: String = "demo",
    avatarBadgeKey: String? = null,
    avatar: MediaRef = testMedia("https://example.com/${key.externalId}.png", MediaKind.AVATAR),
    banner: MediaRef? = null,
    pendant: MediaRef? = null,
    state: EntityState = EntityState.ACTIVE,
): PublisherInfo = PublisherInfo(
    key = key,
    name = name,
    avatarBadgeKey = avatarBadgeKey,
    state = state,
    avatar = avatar,
    banner = banner,
    pendant = pendant,
)

fun testPublisher(
    id: Int = 1,
    key: PublisherKey = testPublisherKey(),
    name: String = "demo",
    avatarBadgeKey: String? = null,
    avatar: MediaRef = testMedia("https://example.com/${key.externalId}.png", MediaKind.AVATAR),
    banner: MediaRef? = null,
    pendant: MediaRef? = null,
    state: EntityState = EntityState.ACTIVE,
): Publisher = Publisher(
    id = id,
    key = key,
    name = name,
    avatarBadgeKey = avatarBadgeKey,
    state = state,
    avatar = avatar,
    banner = banner,
    pendant = pendant,
    createTime = 1L,
    createUser = 1,
)

fun testDynamicUpdate(
    publisher: PublisherInfo = testPublisherInfo(),
    eventType: SourceEventType = SourceEventType.DYNAMIC_CREATED,
    externalId: String = "dynamic-1",
    payload: SourcePayload = DynamicPayload(blocks = listOf(TextBlock(DynamicContent.text("hello")))),
    sourceExtra: JsonObject? = null,
): SourceUpdate = SourceUpdate(
    key = UpdateKey.of(
        publisherKey = publisher.key,
        eventType = eventType,
        externalId = externalId,
    ),
    publisher = publisher,
    occurredAtEpochSeconds = 1L,
    link = "https://example.com/$externalId",
    payload = payload,
    sourceExtra = sourceExtra,
)
