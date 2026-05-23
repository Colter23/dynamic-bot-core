package top.colter.dynamic.core.command

import top.colter.dynamic.core.data.CommandRole
import top.colter.dynamic.core.data.MessageChain
import top.colter.dynamic.core.event.CommandEvent

public data class CommandSpec(
    val path: List<String>,
    val aliases: List<List<String>> = emptyList(),
    val description: String = "",
    val usage: String = path.joinToString(" "),
    val requiredRole: CommandRole = CommandRole.USER,
    val ownerPluginId: String,
)

public data class CommandMatch(
    val spec: CommandSpec,
    val handler: CommandHandler,
    val matchedPath: List<String>,
    val args: List<String>,
)

public interface CommandHandler {
    public val spec: CommandSpec
    public suspend fun handle(event: CommandEvent): CommandExecutionResult
}

public data class CommandExecutionResult(
    val status: CommandExecutionStatus,
    val message: String,
    val chain: List<MessageChain>? = null,
    val afterReply: (suspend () -> Unit)? = null,
)

public enum class CommandExecutionStatus {
    SUCCESS,
    REJECTED,
    FAILED,
}
