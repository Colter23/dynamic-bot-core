package top.colter.dynamic.core.data

public enum class ChatType {
    GROUP,
    PRIVATE,
}

public data class CommandContext(
    val platform: String,
    val chatType: ChatType,
    val chatId: String,
    val senderId: String,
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
