package top.colter.dynamic.core.command

import top.colter.dynamic.core.data.CommandRole
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class CommandRegistryTest {

    @AfterTest
    fun cleanup() {
        CommandRegistry.clear()
    }

    @Test
    fun `match should prefer longest path`() {
        CommandRegistry.register(FakeCommandHandler(CommandSpec(path = listOf("subscribe"))), "main")
        CommandRegistry.register(
            FakeCommandHandler(
                CommandSpec(
                    path = listOf("subscribe", "check"),
                )
            ),
            "main",
        )

        val match = CommandRegistry.match(listOf("subscribe", "check", "bilibili", "123"))

        assertNotNull(match)
        assertEquals(listOf("subscribe", "check"), match.matchedPath)
        assertEquals(listOf("bilibili", "123"), match.args)
    }

    @Test
    fun `visibleCommandsFor should filter admin commands`() {
        CommandRegistry.register(
            FakeCommandHandler(
                CommandSpec(
                    path = listOf("help"),
                )
            ),
            "main",
        )
        CommandRegistry.register(
            FakeCommandHandler(
                CommandSpec(
                    path = listOf("status"),
                    requiredRole = CommandRole.ADMIN,
                )
            ),
            "main",
        )

        val userCommands = CommandRegistry.visibleCommandsFor(CommandRole.USER).map { it.path.joinToString(" ") }
        val adminCommands = CommandRegistry.visibleCommandsFor(CommandRole.ADMIN).map { it.path.joinToString(" ") }

        assertEquals(listOf("help"), userCommands)
        assertEquals(listOf("help", "status"), adminCommands)
    }

    @Test
    fun `unregisterByOwner should remove contributed commands`() {
        CommandRegistry.register(FakeCommandHandler(CommandSpec(path = listOf("help"))), "main")
        CommandRegistry.register(FakeCommandHandler(CommandSpec(path = listOf("sync"))), "plugin-a")

        val removed = CommandRegistry.unregisterByOwner("plugin-a")

        assertEquals(1, removed)
        assertNull(CommandRegistry.match(listOf("sync")))
        assertNotNull(CommandRegistry.match(listOf("help")))
    }

    private class FakeCommandHandler(
        override val spec: CommandSpec,
    ) : CommandHandler {
        override suspend fun handle(invocation: CommandInvocation): CommandExecutionResult {
            return CommandExecutionResult(CommandExecutionStatus.SUCCESS, "ok")
        }
    }
}
