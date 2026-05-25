package top.colter.dynamic.core.data


/**
 * @param id 内部唯一ID
 * @param platform 订阅平台
 * @param type 用户类型
 * @param userId 平台内用户ID
 * @param name 用户名
 * @param state 状态
 */
public data class Subscriber(
    val id: Int,
    val platformId: String,
    val type: SubscriberType,
    val targetId: String,
    val name: String,
    val state: EntityState,

    val createTime: Long,
    val createUser: Int,
) {
    public fun toMessageTarget(): MessageTarget = MessageTarget(
        platformId = platformId,
        type = type,
        targetId = targetId,
    )
}
