package top.colter.dynamic.core.plugin

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlinx.coroutines.test.runTest
import top.colter.dynamic.core.data.MediaKind
import top.colter.dynamic.core.data.MediaRef
import top.colter.dynamic.core.data.PlatformId
import top.colter.dynamic.core.data.TargetAddress
import top.colter.dynamic.core.data.TargetKind

class MessageSinkPluginTest {
    @Test
    fun resolveMessageTargetShouldUseListedCandidate() = runTest {
        val address = TargetAddress.of("onebot", TargetKind.GROUP, "100")
        val avatar = MediaRef("https://example.com/group.png", MediaKind.AVATAR)
        val candidate = MessageTargetCandidate(address = address, name = "测试群", avatar = avatar)
        val plugin = object : MessageSinkPlugin {
            override val platformId: PlatformId = PlatformId.of("onebot")
            override val supportedTargetKinds: Set<TargetKind> = setOf(TargetKind.GROUP)

            override suspend fun listMessageTargets(kind: TargetKind?): List<MessageTargetCandidate> {
                return listOf(candidate).filter { kind == null || it.address.kind == kind }
            }
        }

        assertEquals(candidate, plugin.resolveMessageTarget(address))
        assertNull(plugin.resolveMessageTarget(TargetAddress.of("onebot", TargetKind.USER, "100")))
        assertNull(plugin.resolveMessageTarget(TargetAddress.of("discord", TargetKind.GROUP, "100")))
    }

    @Test
    fun accountRoutedSinkDefaultsShouldExposeRoutingTypes() = runTest {
        val plugin = object : AccountRoutedMessageSinkPlugin {
            override val platformId: PlatformId = PlatformId.of("onebot")

            override suspend fun listMessageSinkAccounts(
                target: TargetAddress?,
            ): List<MessageSinkAccount> = listOf(MessageSinkAccount("42", "主机器人"))

            override suspend fun sendMessage(
                request: MessageDeliveryRequest,
                accountId: String,
            ): MessageSendResult = MessageSendResult.sent("100", sinkAccountId = accountId)
        }

        assertEquals(MessageSinkRoutingStrategy.ROUND_ROBIN, plugin.routingPolicy().strategy)
        assertEquals(MessageSinkAccountRole.PRIMARY, plugin.listMessageSinkAccounts().single().role)
        assertEquals(MessageSinkAccountState.READY, plugin.listMessageSinkAccounts().single().state)

        val result = MessageSendResult.sent("100", sinkAccountId = "42")
        assertEquals(MessageSendResult.Sent("100", "42"), result)
        assertEquals(
            MessageSendResult.Failed("partial", retryable = false, partialSent = true),
            MessageSendResult.failed("partial", retryable = false, partialSent = true),
        )
    }

    @Test
    fun routingPolicyShouldRejectInvalidCooldown() {
        assertFailsWith<IllegalArgumentException> {
            MessageSinkRoutingPolicy(failureCooldownSeconds = 0)
        }
    }
}
