package top.colter.dynamic.core.plugin

import kotlinx.serialization.Serializable
import top.colter.dynamic.core.data.PlatformId

/** 用途由投递链路决定。插件可在各用途下扩展类型。 */
public object TemplatePurposes {
    public const val SUBSCRIPTION: String = "subscription"
    public const val LINK_PARSING: String = "link_parsing"
    public const val MANUAL_QUERY: String = "manual_query"

    private val BUILTINS: Set<String> = setOf(SUBSCRIPTION, LINK_PARSING, MANUAL_QUERY)

    public fun isValidId(id: String): Boolean = id in BUILTINS
    public fun isBuiltin(id: String): Boolean = id in BUILTINS
}

/** 标准模板类型 ID 与校验工具；插件也可以申请自定义类型 ID（如 game）。 */
public object TemplateTypes {
    public const val DYNAMIC: String = "dynamic"
    public const val LIVE_STARTED: String = "live_started"
    public const val LIVE_ENDED: String = "live_ended"
    public const val VIDEO: String = "video"
    public const val LIVE: String = "live"
    public const val USER: String = "user"
    public const val LINK: String = "link"

    public val ID_REGEX: Regex = Regex("^[a-z0-9][a-z0-9_-]{0,31}$")

    public fun isValidId(id: String): Boolean = ID_REGEX.matches(id)
}

@Serializable
public enum class MessageTemplateFieldGroup {
    MEDIA,
    IDENTITY,
    CONTENT,
    STATS,
    OTHER,
}

@Serializable
public data class MessageTemplateFieldDescriptor(
    val key: String,
    val label: String,
    val group: MessageTemplateFieldGroup = MessageTemplateFieldGroup.CONTENT,
    val description: String = "",
    val sampleValue: String = "",
    val dependency: String? = null,
) {
    init {
        require(KEY_REGEX.matches(key)) { "模板字段 key 不合法：$key" }
        require(key !in RESERVED) { "模板专属字段与内置字段重名：$key" }
        require(label.isNotBlank()) { "模板字段名称不能为空" }
    }

    public companion object {
        public val RESERVED: Set<String> = setOf(
            "draw", "images", "cover", "video", "name", "uid", "id",
            "did", "rid", "kind", "atAll", "title", "content", "time",
            "area", "startTime", "endTime", "duration", "size", "link", "url",
            "links", "stats", "play", "danmaku", "like", "coin", "favorite",
            "comment", "share", "repost", "online", "follow",
        )
        public val KEY_REGEX: Regex = Regex("^[a-zA-Z][a-zA-Z0-9_]{0,31}$")
    }
}

@Serializable
public data class MessageTemplateSlotDescriptor(
    val purpose: String,
    val type: String,
    val label: String,
    val description: String = "",
    val defaultTemplate: String,
    val fields: List<String> = emptyList(),
    val extraFields: List<MessageTemplateFieldDescriptor> = emptyList(),
    val sampleValues: Map<String, String> = emptyMap(),
    val allowMentionAll: Boolean = purpose == TemplatePurposes.SUBSCRIPTION,
) {
    init {
        require(TemplatePurposes.isValidId(purpose)) { "模板用途 ID 不合法：$purpose" }
        require(TemplateTypes.isValidId(type)) { "模板类型 ID 不合法：$type" }
        require(label.isNotBlank()) { "模板类型名称不能为空" }
        require(defaultTemplate.isNotBlank()) { "模板默认内容不能为空" }
        require(fields.all { it in MessageTemplateFieldDescriptor.RESERVED }) { "专属字段请通过 extraFields 声明" }
        require(extraFields.map { it.key }.distinct().size == extraFields.size) {
            "模板专属字段 key 不能重复：$purpose/$type"
        }
    }
}

/** 来源或链接解析插件声明自己所需的模板用途、类型、默认模板与专属字段。 */
public interface MessageTemplateProvider : Plugin {
    public val platformId: PlatformId
    public val messageTemplates: List<MessageTemplateSlotDescriptor>
}
