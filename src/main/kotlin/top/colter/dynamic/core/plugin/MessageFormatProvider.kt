package top.colter.dynamic.core.plugin

import kotlinx.serialization.Serializable

@Serializable
public data class MessageFormatDescriptor(
    val id: String,
    val label: String,
    val description: String = "",
    val placeholder: String = "",
    val previewMode: MessageFormatPreviewMode = MessageFormatPreviewMode.PLAIN,
    val allowMentionAll: Boolean = false,
    val snippets: List<MessageFormatSnippet> = emptyList(),
    val buttonLimits: MessageButtonLimits? = null,
    /** 决定模板的解析方式；预览样式不替代语法声明。 */
    val syntax: MessageTemplateSyntax = if (id == "markdown" || previewMode == MessageFormatPreviewMode.MARKDOWN)
        MessageTemplateSyntax.RICH else MessageTemplateSyntax.PLAIN,
    val supportsVideo: Boolean = true,
    /** 是否将未指定格式的富文本自动交给此格式，null 表示不提供自动选择信息。 */
    val automaticRichText: Boolean? = null,
) {
    init {
        require(ID_REGEX.matches(id)) { "消息格式 ID 不合法：$id" }
        require(label.isNotBlank()) { "消息格式名称不能为空" }
        require(id != "markdown" || syntax == MessageTemplateSyntax.RICH) { "markdown 格式使用通用富文本语法" }
    }

    public companion object {
        public val ID_REGEX: Regex = Regex("^[a-z0-9][a-z0-9_-]{0,31}$")
        public fun isValidId(id: String): Boolean = ID_REGEX.matches(id)
    }
}

@Serializable
public data class MessageButtonLimits(
    val maxButtons: Int,
    val maxLabelCodePoints: Int,
    val maxButtonsPerRow: Int,
) {
    init {
        require(maxButtons > 0 && maxLabelCodePoints > 0 && maxButtonsPerRow > 0) { "按钮数量、标签长度和每行数量必须为正数" }
    }
}

@Serializable
public data class MessageFormatSnippet(
    val label: String,
    val snippet: String,
    val description: String = "",
) {
    init {
        require(label.isNotBlank()) { "消息格式快捷片段名称不能为空" }
        require(snippet.isNotEmpty()) { "消息格式快捷片段内容不能为空" }
    }
}

@Serializable
public enum class MessageTemplateSyntax { PLAIN, RICH }

@Serializable
public enum class MessageFormatPreviewMode {
    PLAIN,
    MARKDOWN,
}

/** Plugins declare formats they render and formats their sink can send. */
public interface MessageFormatProvider : Plugin {
    public val providedMessageFormats: List<MessageFormatDescriptor>
        get() = emptyList()

    public val supportedMessageFormatIds: Set<String>
        get() = providedMessageFormats.mapTo(linkedSetOf()) { it.id }
}
