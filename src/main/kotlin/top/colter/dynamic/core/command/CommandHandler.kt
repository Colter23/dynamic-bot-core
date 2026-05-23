package top.colter.dynamic.core.command

import top.colter.dynamic.core.data.CommandContext
import top.colter.dynamic.core.data.CommandRole
import top.colter.dynamic.core.data.MessageChain

public data class CommandSpec(
    val path: List<String>,
    val aliases: List<List<String>> = emptyList(),
    val description: String = "",
    val usage: String = path.joinToString(" "),
    val requiredRole: CommandRole = CommandRole.USER,
)

public data class CommandMatch(
    val spec: CommandSpec,
    val handler: CommandHandler,
    val matchedPath: List<String>,
    val args: List<String>,
)

public data class CommandInvocation(
    val sourcePlugin: String,
    val context: CommandContext,
    val rawText: String,
    val traceId: String,
    val tokens: List<String>,
    val matchedPath: List<String>,
    val args: List<String>,
    val role: CommandRole,
)

public interface CommandHandler {
    public val spec: CommandSpec
    public suspend fun handle(invocation: CommandInvocation): CommandExecutionResult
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
