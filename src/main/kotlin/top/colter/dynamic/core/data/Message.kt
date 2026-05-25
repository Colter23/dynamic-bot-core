package top.colter.dynamic.core.data


public data class Message(
    val id: Long,
    val time: Long,

    val targets: List<MessageTarget>,
    val chain: List<MessageChain>
)

public data class MessageTarget(
    val platformId: String,
    val type: SubscriberType,
    val targetId: String,
)

public data class MessageChain(
    val content: List<MessageContent>
)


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
public sealed interface MessageContent {
    public val fallbackText: String

    public data class Text(
        override val fallbackText: String
    ) : MessageContent

    public data class Mention(
        override val fallbackText: String,
        val targetId: String
    ) : MessageContent

    public data class MentionAll(
        override val fallbackText: String
    ) : MessageContent

    public data class Image(
        override val fallbackText: String,
        val image: LazyImage
    ) : MessageContent

    public data class Video(
        override val fallbackText: String,
        val videoUri: String
    ) : MessageContent

    public data class Audio(
        override val fallbackText: String,
        val audioUri: String
    ) : MessageContent

    public data class Reply(
        override val fallbackText: String,
        val messageId: String
    ) : MessageContent

    public data class Forward(
        override val fallbackText: String,
        val messages: List<Message>
    ) : MessageContent
}


//public data class Message(
//    val platform: String,
//    val name: String,
//    val uid: String,
//    val did: String,
//    val time: String,
//    val content: String,
//    val link: String,
//    val image: String,
//    val draw: String,
//    val targetType: String = "OTHER",
//    val targetId: String = "",
//)
