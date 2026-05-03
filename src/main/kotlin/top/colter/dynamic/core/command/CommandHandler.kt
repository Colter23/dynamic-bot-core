package top.colter.dynamic.core.command

import top.colter.dynamic.core.event.CommandEvent

public interface CommandHandler {
    public val command: String
    public suspend fun handle(event: CommandEvent): CommandExecutionResult
}

public data class CommandExecutionResult(
    val status: CommandExecutionStatus,
    val message: String,
)

public enum class CommandExecutionStatus {
    SUCCESS,
    REJECTED,
    FAILED,
}
