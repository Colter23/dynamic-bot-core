package top.colter.dynamic.core.plugin

import top.colter.dynamic.core.data.PublisherProfile

public interface PlatformPublisherPlugin : DynamicSourcePlugin, PublisherLoginProvider {
    public val platformId: String

    public suspend fun fetchPublisherProfile(userId: String): PublisherProfile?

    public suspend fun queryFollowState(userId: String): FollowState

    public suspend fun followPublisher(userId: String): FollowActionResult

    public suspend fun unfollowPublisher(userId: String): FollowActionResult = FollowActionResult(
        status = FollowActionStatus.UNSUPPORTED,
        message = "unfollow is unsupported",
    )
}

public enum class FollowState {
    FOLLOWING,
    NOT_FOLLOWING,
    UNSUPPORTED,
}

public enum class FollowActionStatus {
    FOLLOWED,
    ALREADY_FOLLOWING,
    FAILED,
    UNSUPPORTED,
}

public data class FollowActionResult(
    val status: FollowActionStatus,
    val message: String? = null,
)
