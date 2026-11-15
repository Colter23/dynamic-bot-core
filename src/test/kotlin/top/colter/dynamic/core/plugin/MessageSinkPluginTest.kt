package top.colter.dynamic.core.plugin

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.coroutines.test.runTest
import top.colter.dynamic.core.data.MediaKind
import top.colter.dynamic.core.data.MediaRef
import top.colter.dynamic.core.data.PlatformId
import top.colter.dynamic.core.data.TargetAddress
import top.colter.dynamic.core.data.TargetKind

class MessageSinkPluginTest {
    @Test
    fun messageRejectionsShouldPreserveIndependentRouteFailureFlag() {
        val json = Json { classDiscriminator = "type" }
        val legacy = json.decodeFromString<MessageSendResult>("""{"type":"FAILED","reason":"离线"}""")
        assertTrue((legacy as MessageSendResult.Failed).routeFailure)
        val partialLegacy = json.decodeFromString<MessageSendResult>("""{"type":"PARTIALLY_SENT","receipts":[],"reason":"断线"}""")
        assertTrue((partialLegacy as MessageSendResult.PartiallySent).routeFailure)
        val rejection = MessageSendResult.failed("回复条数超限", retryable = false, routeFailure = false)
        val partial = MessageSendResult.partiallySent(listOf(MessageSendResult.receipt("1")), "回复条数超限", routeFailure = false)
        for (result in listOf(rejection, partial)) {
            assertEquals(result, json.decodeFromString<MessageSendResult>(json.encodeToString(result)))
        }
        assertFalse((rejection as MessageSendResult.Failed).retryable)
        assertEquals(
            MessageSendResult.PartiallySent(emptyList(), "回复条数超限", routeFailure = false),
            MessageSendResult.failed("回复条数超限", retryable = false, partialSent = true, routeFailure = false),
        )
    }

    @Test
    fun resolveMessageTargetShouldUseListedCandidate() = runTest {
        val address = TargetAddress.of("qq", TargetKind.GROUP, "100")
        val avatar = MediaRef("https://example.com/group.png", MediaKind.AVATAR)
        val candidate = MessageTargetCandidate(address = address, name = "测试群", avatar = avatar)
        val plugin = object : MessageSinkPlugin {
            override val transportId: String = "onebot"
            override val supportedTargetPlatforms: Set<PlatformId> = setOf(PlatformId.of("qq"))
            override val supportedTargetKinds: Set<TargetKind> = setOf(TargetKind.GROUP)

            override suspend fun listMessageTargets(kind: TargetKind?): List<MessageTargetCandidate> {
                return listOf(candidate).filter { kind == null || it.address.kind == kind }
            }
        }

        assertEquals(candidate, plugin.resolveMessageTarget(address))
        assertEquals(candidate, plugin.resolveMessageTarget(address.copy(accountId = "bot-1")))
        assertNull(plugin.resolveMessageTarget(TargetAddress.of("qq", TargetKind.USER, "100")))
        assertNull(plugin.resolveMessageTarget(TargetAddress.of("discord", TargetKind.GROUP, "100")))
    }

    @Test
    fun accountRoutedSinkShouldExposeRoutes() = runTest {
        val plugin = object : AccountRoutedMessageSinkPlugin {
            override val transportId: String = "onebot"
            override val supportedTargetPlatforms: Set<PlatformId> = setOf(PlatformId.of("qq"))

            override suspend fun listMessageSinkRoutes(target: TargetAddress?): List<MessageSinkRoute> = listOf(
                MessageSinkRoute(
                    routeId = "onebot:qq:42",
                    transportId = "onebot",
                    targetPlatformId = PlatformId.of("qq"),
                    accountId = "42",
                    accountName = "主机器人",
                ),
            )

            override suspend fun sendMessage(
                request: MessageSendRequest,
                routeId: String,
            ): MessageSendResult = MessageSendResult.sent("100", sinkRouteId = routeId, sinkAccountId = "42")
        }

        val route = plugin.listMessageSinkRoutes().single()
        assertEquals(MessageSinkRouteState.READY, route.state)
        assertEquals("onebot:qq:42", route.routeId)

        val result = MessageSendResult.sent("100", sinkRouteId = "onebot:qq:42", sinkAccountId = "42")
        val sent = result as MessageSendResult.Sent
        assertEquals("100", sent.sinkMessageId)
        assertEquals("onebot:qq:42", sent.sinkRouteId)
        assertEquals("42", sent.sinkAccountId)
        assertEquals(
            MessageSendResult.PartiallySent(emptyList(), "partial"),
            MessageSendResult.failed("partial", retryable = false, partialSent = true),
        )

        val uncertain = MessageSendResult.uncertain(
            reason = "发送状态未知",
            sinkRouteId = "onebot:qq:42",
            sinkAccountId = "42",
        ) as MessageSendResult.Uncertain
        assertEquals("发送状态未知", uncertain.reason)
        assertEquals("onebot:qq:42", uncertain.sinkRouteId)
        assertEquals("42", uncertain.sinkAccountId)
    }

    @Test
    fun routingPolicyShouldRejectInvalidCooldown() {
        assertFailsWith<IllegalArgumentException> {
            MessageSinkRoutingPolicy(failureCooldownSeconds = 0)
        }
    }
}
