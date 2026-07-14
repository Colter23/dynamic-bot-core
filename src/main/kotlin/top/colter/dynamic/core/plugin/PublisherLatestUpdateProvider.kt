package top.colter.dynamic.core.plugin

import top.colter.dynamic.core.data.DynamicPayload
import top.colter.dynamic.core.data.PlatformId
import top.colter.dynamic.core.data.SourceUpdate

public data class PublisherLatestUpdateRequest(
    val publisherInput: String,
) {
    init {
        require(publisherInput.isNotBlank()) { "发布者标识不能为空" }
    }
}

public sealed interface PublisherLatestUpdateResult {
    /**
     * 最新动态查询只承载动态内容，不包含直播状态更新。
     *
     * 直播状态具有独立的订阅、记录和模板语义，不能作为按需动态预览投递。
     */
    public data class Found(
        val update: SourceUpdate,
    ) : PublisherLatestUpdateResult {
        init {
            require(update.payload is DynamicPayload) { "最新动态查询只能返回动态内容" }
        }
    }

    public data class Empty(
        val message: String = "未找到可展示的最新更新",
    ) : PublisherLatestUpdateResult

    public data class Failed(
        val message: String,
    ) : PublisherLatestUpdateResult
}

/** 平台插件按自身标识规则查询发布者最新动态的能力。 */
public interface PublisherLatestUpdateProvider : Plugin {
    public val platformId: PlatformId

    public suspend fun fetchLatestPublisherUpdate(
        request: PublisherLatestUpdateRequest,
    ): PublisherLatestUpdateResult
}
