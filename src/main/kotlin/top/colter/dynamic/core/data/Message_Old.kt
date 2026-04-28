package top.colter.dynamic.core.data

public data class MessageOld(
    val mid: Long,
    val name: String,
    val time: String,
    val timestamp: Int,
    val drawPath: String?,

    val subscriber: List<Subscriber>,
    val content: List<MessageChain>
)

public interface MessageChain {
    public val text: List<MessageContent>

}


/**
 * 文字
 * 图片
 * 语音
 * 视频
 * 文件
 * xml
 * At
 * 链接
 * 回复
 * 戳一戳
 * 合并转发
 */
public interface MessageContent {
    public val text: String

}

public data class TextMessageContent(
    override val text: String
) : MessageContent


public data class ImageMessageContent(
    override val text: String
) : MessageContent

public data class AtMessageContent(
    override val text: String
) : MessageContent
