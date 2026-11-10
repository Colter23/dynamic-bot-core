package top.colter.dynamic.core.plugin

import top.colter.dynamic.core.data.PlatformDescriptor
import top.colter.dynamic.core.data.PlatformId
import top.colter.dynamic.core.data.PublisherInfo

public interface PublisherLookupPlugin : Plugin {
    public val platformId: PlatformId

    public val platformDescriptor: PlatformDescriptor
        get() = PlatformDescriptor.of(
            id = platformId.value,
            displayName = platformId.value,
        )

    public suspend fun fetchPublisherInfo(userId: String): PublisherInfo?

    /** 在本地或远端资料补全后应用绘图预览策略；不得请求网络或修改原图地址。 */
    public fun preparePublisherForDrawing(publisher: PublisherInfo): PublisherInfo = publisher

    public suspend fun searchPublisherInfo(query: String, limit: Int = 10): List<PublisherInfo> {
        return emptyList()
    }
}

/**
 * 批量查询用户发布者资料。
 *
 * 返回结果允许缺少部分 userId，调用方应把缺失项按未查询到资料处理。
 */
public interface PublisherBatchLookupPlugin : PublisherLookupPlugin {
    public suspend fun fetchPublisherInfos(userIds: Collection<String>): Map<String, PublisherInfo>
}

public interface PublisherFollowPlugin : PublisherLookupPlugin {

    public suspend fun queryFollowState(userId: String): FollowState

    public suspend fun queryFollowStates(userIds: Collection<String>): Map<String, FollowState> {
        return userIds.distinct().associateWith { userId -> queryFollowState(userId) }
    }

    public suspend fun followPublisher(userId: String): FollowActionResult

    public suspend fun followPublishers(userIds: Collection<String>): Map<String, FollowActionResult> {
        return userIds.distinct().associateWith { userId -> followPublisher(userId) }
    }

    public suspend fun unfollowPublisher(userId: String): FollowActionResult = FollowActionResult(
        status = FollowActionStatus.UNSUPPORTED,
        message = "不支持取消关注",
    )
}

public enum class FollowState {
    FOLLOWING,
    NOT_FOLLOWING,
    UNSUPPORTED,
}

public enum class FollowActionStatus {
    /** 关注操作已成功完成。 */
    DONE,

    /** 不需要远端变更，或该操作已安全跳过。 */
    NOOP,

    /** 平台已尝试执行操作，但执行失败。 */
    FAILED,

    /** 平台不支持该操作。 */
    UNSUPPORTED,
}

public data class FollowActionResult(
    val status: FollowActionStatus,
    val message: String? = null,
)
