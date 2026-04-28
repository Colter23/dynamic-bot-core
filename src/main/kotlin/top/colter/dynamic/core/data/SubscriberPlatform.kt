package top.colter.dynamic.core.data

import kotlinx.serialization.Serializable


/**
 * # 订阅者平台
 * @param id 唯一ID，用于区别不同平台，例子：qq、qq-channel、discord、webhook、rss
 * @param name 显示名称，BiliBili、Weibo
 */
public class SubscriberPlatform (
    public val id: String,
    public val name: String,
    public val link: String,
    public val icon: String
)
