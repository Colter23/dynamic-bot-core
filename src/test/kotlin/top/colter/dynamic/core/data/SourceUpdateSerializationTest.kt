package top.colter.dynamic.core.data

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import top.colter.dynamic.core.table.coreTableJson
import top.colter.dynamic.core.testDynamicUpdate
import top.colter.dynamic.core.testMedia

class SourceUpdateSerializationTest {
    @Test
    fun shouldSerializeDynamicPollAndEmbeddedOriginReference() {
        val origin = testDynamicUpdate(
            externalId = "origin-1",
            payload = DynamicPayload(content = DynamicContent.text("origin")),
        )
        val update = testDynamicUpdate(
            payload = DynamicPayload(
                attachments = listOf(
                    PollAttachment(
                        id = "vote-1",
                        title = "vote",
                        options = listOf(PollOption(id = "a", text = "A", votes = 10)),
                        status = PollStatus.OPEN,
                    ),
                ),
                references = listOf(
                    SourceUpdateReference(
                        kind = DynamicReferenceKind.ORIGIN,
                        key = origin.key,
                        embedded = origin,
                    ),
                ),
            ),
            sourceExtra = buildJsonObject { put("rawType", "DYNAMIC_TYPE_POLL") },
        )

        val json = coreTableJson.encodeToString(update)
        val decoded = coreTableJson.decodeFromString<SourceUpdate>(json)

        assertTrue("\"eventType\":\"dynamic.created\"" in json)
        assertTrue("\"type\":\"POLL\"" in json)
        assertTrue("\"sourceExtra\":{\"rawType\":\"DYNAMIC_TYPE_POLL\"}" in json)
        val payload = assertIs<DynamicPayload>(decoded.payload)
        assertIs<PollAttachment>(payload.attachments.single())
        assertEquals("origin-1", payload.references.single().embedded?.key?.externalId)
    }

    @Test
    fun shouldSerializeLiveStartAndEndByEventType() {
        val started = liveUpdate(SourceEventType.LIVE_STARTED, LiveStatus.OPEN)
        val ended = liveUpdate(SourceEventType.LIVE_ENDED, LiveStatus.CLOSE)

        val startedJson = coreTableJson.encodeToString(started)
        val endedJson = coreTableJson.encodeToString(ended)

        assertTrue("\"eventType\":\"live.started\"" in startedJson)
        assertTrue("\"eventType\":\"live.ended\"" in endedJson)
        assertEquals(SourceEventType.LIVE_STARTED, coreTableJson.decodeFromString<SourceUpdate>(startedJson).eventType)
        assertEquals(SourceEventType.LIVE_ENDED, coreTableJson.decodeFromString<SourceUpdate>(endedJson).eventType)
    }

    @Test
    fun subscriptionPolicyShouldSerializeEventTypeValues() {
        val policy = SubscriptionPolicy(
            updateSelectors = listOf(UpdateSelector(eventTypes = setOf(SourceEventType.DYNAMIC_CREATED))),
            mentionRules = listOf(
                MentionRule(
                    selector = UpdateSelector(eventTypes = setOf(SourceEventType.LIVE_STARTED)),
                    mode = MentionMode.MENTION_ALL,
                ),
            ),
        )

        val json = coreTableJson.encodeToString(policy)

        assertTrue("\"eventTypes\":[\"dynamic.created\"]" in json)
        assertTrue("\"eventTypes\":[\"live.started\"]" in json)
        assertEquals(policy, coreTableJson.decodeFromString<SubscriptionPolicy>(json))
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
