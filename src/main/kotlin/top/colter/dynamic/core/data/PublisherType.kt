package top.colter.dynamic.core.data

import kotlinx.serialization.Serializable


/**
 * # 发布者类型
 *
 * [USER] : 用户
 *
 * [OTHER] : 其他
 *
 */

@Serializable
public enum class PublisherType(public val value: Int) {
    USER(1),
    OTHER(9)
}

//public fun PublisherType.Companion.valueOf(value: Int): PublisherType = PublisherType.entries.find { it.value == value }!!
