package top.colter.dynamic.core.command

import kotlin.test.Test
import kotlin.test.assertEquals
import top.colter.dynamic.core.data.CommandContext
import top.colter.dynamic.core.data.CommandRole
import top.colter.dynamic.core.data.TargetKind

class CommandPermissionResolverTest {
    @Test
    fun `resolve should default to user`() {
        val role = CommandPermissionResolver(emptyList()).resolve(commandContext(), listOf("status"))

        assertEquals(CommandRole.USER, role)
    }

    @Test
    fun `resolve should support custom default role`() {
        val role = CommandPermissionResolver(emptyList()).resolve(
            context = commandContext(),
            commandPath = listOf("help"),
            defaultRole = CommandRole.NONE,
        )

        assertEquals(CommandRole.NONE, role)
    }

    @Test
    fun `resolve should match command path and bot account`() {
        val resolver = CommandPermissionResolver(
            listOf(
                CommandPermissionRule(
                    commandPath = "subscribe",
                    botAccountId = "42",
                    senderId = "sender",
                    role = CommandRole.MANAGER,
                ),
            ),
        )

        assertEquals(
            CommandRole.MANAGER,
            resolver.resolve(commandContext(botAccountId = "42"), listOf("subscribe")),
        )
        assertEquals(
            CommandRole.USER,
            resolver.resolve(commandContext(botAccountId = "24"), listOf("subscribe")),
        )
        assertEquals(
            CommandRole.USER,
            resolver.resolve(commandContext(botAccountId = "42"), listOf("status")),
        )
    }

    @Test
    fun `resolve should support command path prefix wildcard`() {
        val resolver = CommandPermissionResolver(
            listOf(CommandPermissionRule(commandPath = "filter *", senderId = "sender", role = CommandRole.MANAGER)),
        )

        assertEquals(CommandRole.MANAGER, resolver.resolve(commandContext(), listOf("filter", "add", "content")))
        assertEquals(CommandRole.USER, resolver.resolve(commandContext(), listOf("subscribe")))
    }

    @Test
    fun `resolve should use highest matching role`() {
        val resolver = CommandPermissionResolver(
            listOf(
                CommandPermissionRule(senderId = "sender", role = CommandRole.MANAGER),
                CommandPermissionRule(commandPath = "status", senderId = "sender", role = CommandRole.ADMIN),
            ),
        )

        assertEquals(CommandRole.ADMIN, resolver.resolve(commandContext(), listOf("status")))
    }

    private fun commandContext(botAccountId: String? = null): CommandContext {
        return CommandContext.of(
            platform = "qq",
            kind = TargetKind.GROUP,
            externalId = "100",
            senderId = "sender",
            botAccountId = botAccountId,
        )
    }
}
