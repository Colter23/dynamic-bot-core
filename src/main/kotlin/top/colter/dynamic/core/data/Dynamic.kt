package top.colter.dynamic.core.data

import kotlinx.serialization.Serializable


/**
 * 动态
 * @param platform 发布者平台 [PublisherPlatform]
 *
 */
public data class Dynamic(
    val platform: PublisherPlatform,
    val dynamicId: String,
    val publisher: Publisher,
    val time: Long,
    val link: String,

    // TODO 动态内容分为五块：平台通知、标题、文字内容、媒体、附加
    val notice: String? = null,
    val title: String? = null,
    val content: DynamicContent? = null,
    val media: DynamicMedia? = null,
    val additional: DynamicAdditional? = null,

    val stats: DynamicStats? = null,

    val origin: Dynamic? = null
)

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





