package top.colter.dynamic.core.plugin

import top.colter.dynamic.core.data.PlatformId
import top.colter.dynamic.core.data.PlatformDescriptor
import top.colter.dynamic.core.data.PublisherInfo

public interface PublisherLookupPlugin : Plugin {
    public val platformId: PlatformId

    public val platformDescriptor: PlatformDescriptor
        get() = PlatformDescriptor.of(
            id = platformId.value,
            displayName = platformId.value,
        )

    public suspend fun fetchPublisherInfo(userId: String): PublisherInfo?

    public suspend fun searchPublisherInfo(query: String, limit: Int = 10): List<PublisherInfo> {
        return emptyList()
    }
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
    /** The requested follow action completed successfully. */
    DONE,

    /** No remote change was needed or the action was safely skipped. */
    NOOP,

    /** The platform attempted the action but it failed. */
    FAILED,

    /** The platform does not support this action. */
    UNSUPPORTED,
}

public data class FollowActionResult(
    val status: FollowActionStatus,
    val message: String? = null,
)
