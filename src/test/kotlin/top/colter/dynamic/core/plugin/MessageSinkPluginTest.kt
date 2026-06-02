package top.colter.dynamic.core.plugin

import kotlin.test.Test
import kotlin.test.assertEquals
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
}
