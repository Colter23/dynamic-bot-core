package top.colter.dynamic.core.command

import top.colter.dynamic.core.data.CommandContext
import top.colter.dynamic.core.data.CommandRole
import top.colter.dynamic.core.data.CommandStatus
import top.colter.dynamic.core.data.MessageBatch
import top.colter.dynamic.core.data.MessageContent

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

public data class CommandPublishRequest(
    val sourcePlugin: String,
    val context: CommandContext,
    val rawText: String,
    val traceId: String,
)

public fun interface CommandPublisher {
    public suspend fun publish(request: CommandPublishRequest)
}

public interface CommandHandler {
    public val spec: CommandSpec
    public suspend fun handle(invocation: CommandInvocation): CommandExecutionResult
}

public data class CommandExecutionResult(
    val status: CommandStatus,
    val reply: List<MessageBatch>,
    val errorMessage: String? = null,
    val afterReply: (suspend () -> Unit)? = null,
) {
    public companion object {
        public fun text(
            status: CommandStatus,
            message: String,
            errorMessage: String? = message.takeIf { status == CommandStatus.FAILED },
            afterReply: (suspend () -> Unit)? = null,
        ): CommandExecutionResult = CommandExecutionResult(
            status = status,
            reply = listOf(MessageBatch(listOf(MessageContent.Text(message)))),
            errorMessage = errorMessage,
            afterReply = afterReply,
        )

        public fun success(
            message: String,
            afterReply: (suspend () -> Unit)? = null,
        ): CommandExecutionResult = text(CommandStatus.SUCCESS, message, errorMessage = null, afterReply = afterReply)

        public fun rejected(message: String): CommandExecutionResult = text(CommandStatus.REJECTED, message, errorMessage = null)

        public fun failed(message: String): CommandExecutionResult = text(CommandStatus.FAILED, message)
    }
}
