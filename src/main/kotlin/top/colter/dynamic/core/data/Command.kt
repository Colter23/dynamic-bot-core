package top.colter.dynamic.core.data

public enum class ChatType {
    GROUP,
    PRIVATE,
}

public enum class CommandRole {
    USER,
    ADMIN,
    ;

    public fun satisfies(requiredRole: CommandRole): Boolean {
        return ordinal >= requiredRole.ordinal
    }
}

public data class CommandContext(
    val platform: String,
    val chatType: ChatType,
    val chatId: String,
    val senderId: String,
    val role: CommandRole = CommandRole.USER,
)

public data class CommandTarget(
    val platform: String,
    val chatType: ChatType,
    val chatId: String,
    val senderId: String? = null,
)

public enum class CommandStatus {
    SUCCESS,
    REJECTED,
    FAILED,
}
