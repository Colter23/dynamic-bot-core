package top.colter.dynamic.core.data


/**
 * # 发布者平台
 * @param id 唯一ID，用于区别不同平台，例子：bilibili、weibo、x、rss
 * @param name 显示名称，BiliBili、Weibo
 */
public class PublisherPlatform (
    public val id: String,
    public val name: String,
    public val link: String,
    public val icon: String
)
