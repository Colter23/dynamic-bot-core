package top.colter.dynamic.core.data

import kotlinx.serialization.Serializable

/** 单层排版片段。text 是字面值，不是平台标记；链接在纯文本出口保留地址。 */
@Serializable
public data class MessageTextRun(
    val text: String,
    val style: MessageTextStyle = MessageTextStyle.PLAIN,
    val url: String? = null,
    val action: MessageTextAction? = null,
    val actionData: String? = null,
    val buttonStyle: MessageButtonStyle = MessageButtonStyle.SECONDARY,
) {
    public fun plainText(): String {
        val target = when (action) {
            MessageTextAction.OPEN_URL -> url
            MessageTextAction.SEND_COMMAND, MessageTextAction.INPUT_TEXT -> actionData
            null -> url.takeIf { style == MessageTextStyle.LINK }
        }
        return if (target.isNullOrBlank() || text == target) text else "$text：$target"
    }
}

@Serializable
public enum class MessageTextAction {
    OPEN_URL,
    SEND_COMMAND,
    INPUT_TEXT,
}

@Serializable
public enum class MessageButtonStyle {
    SECONDARY,
    PRIMARY,
    DANGER,
}

@Serializable
public enum class MessageTextStyle {
    PLAIN, TITLE, HEADING, BOLD, QUOTE, DIVIDER, LINK,
}
