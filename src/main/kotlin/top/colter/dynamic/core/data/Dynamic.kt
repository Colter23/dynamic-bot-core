package top.colter.dynamic.core.data

import kotlinx.serialization.Serializable


/**
 * 动态
 * @param platform 发布者平台 [PublisherPlatform]
 *
 */
@Serializable
public data class Dynamic(
    override val platform: PlatformDescriptor,
    val dynamicId: String,
    override val publisher: Publisher,
    override val time: Long,
    override val link: String,

    // 平台通知
    val notice: String? = null,
    // 标题
    val title: String? = null,
    // 文字内容
    val content: DynamicContent? = null,
    // 媒体
    val media: DynamicMedia? = null,
    // 附加
    val additional: DynamicAdditional? = null,

    val stats: DynamicStats? = null,
    val origin: Dynamic? = null
) : SourceUpdate {
    override val updateId: String
        get() = dynamicId

    override val updateType: String
        get() = "dynamic"
}

/**
 * 统计
 * @param like 点赞
 * @param comment 评论
 * @param forward 转发
 */
@Serializable
public data class DynamicStats(
    val like: String,
    val comment: String,
    val forward: String,
)





