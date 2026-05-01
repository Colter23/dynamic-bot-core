package top.colter.dynamic.core.data


public data class Message(
    val id: Long,
    val time: Long,

    val subscriber: List<Subscriber>,
    val chain: List<MessageChain>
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
public interface MessageContent {
    public val text: String

    public data class Text(
        override val text: String
    ) : MessageContent

    public data class At(
        override val text: String,
        val targetId: String
    ) : MessageContent

    public data class AtAll(
        override val text: String
    ) : MessageContent

    public data class Image(
        override val text: String,
        val image: LazyImage
    ) : MessageContent

    public data class Video(
        override val text: String,
        val videoPath: String
    ) : MessageContent

    public data class Audio(
        override val text: String,
        val audioPath: String
    ) : MessageContent

    public data class Reply(
        override val text: String,
        val messageId: String
    ) : MessageContent

    public data class Forward(
        override val text: String,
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
