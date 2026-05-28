package top.colter.dynamic.core.data

import kotlinx.serialization.Serializable


/**
 * # 订阅者类型
 *
 * [USER] : 用户
 *
 * [GROUP] : 群组
 *
 * [CHANNEL] : 频道
 *
 * [OTHER] : 其他
 *
 */
@Serializable
public enum class SubscriberType(public val value: Int) {
    USER(1),
    GROUP(2),
    CHANNEL(3),
    OTHER(9);

    public companion object
}

public fun SubscriberType.Companion.fromValue(value: Int): SubscriberType? =
    SubscriberType.entries.find { it.value == value }

//@Serializable
//public enum class SubscriberType {
//    USER,
//    GROUP,
//    CHANNEL,
//    OTHER
//}

