package top.colter.dynamic.core.link

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject
import top.colter.dynamic.core.data.DynamicMetric
import top.colter.dynamic.core.data.LiveStatus
import top.colter.dynamic.core.data.MediaRef
import top.colter.dynamic.core.data.MessageBatch
import top.colter.dynamic.core.data.PlatformId
import top.colter.dynamic.core.data.PublisherInfo
import top.colter.dynamic.core.data.SourceUpdate
import top.colter.dynamic.core.data.templateFields
import top.colter.dynamic.core.data.templateType
import top.colter.dynamic.core.data.withTemplateMeta
import top.colter.dynamic.core.plugin.Plugin

public object LinkKinds {
    public const val DYNAMIC: String = "dynamic"
    public const val VIDEO: String = "video"
    public const val LIVE: String = "live"
    public const val USER: String = "user"
}

@Serializable
public data class ParsedLink(
    val platformId: PlatformId,
    val kind: String,
    val targetId: String,
    val normalizedUrl: String,
    val sourceUrl: String = normalizedUrl,
    val extra: JsonObject? = null,
)

@Serializable
public data class LinkPreview(
    val platformId: PlatformId,
    val kind: String,
    val id: String,
    val url: String,
    val title: String,
    val description: String = "",
    val badge: String? = null,
    val cover: MediaRef? = null,
    val publisher: PublisherInfo? = null,
    val metrics: List<DynamicMetric> = emptyList(),
    val durationSeconds: Long? = null,
    val liveStatus: LiveStatus? = null,
    val liveStartedAtEpochSeconds: Long? = null,
    val publishedAtEpochSeconds: Long? = null,
)

@Serializable
public enum class LinkVideoQuality {
    AUTO_LOWEST,
    P240,
    P360,
    P480,
    P720,
    P720_60,
    P1080,
    P1080_PLUS,
    P1080_60,
    P4K,
    HDR,
    DOLBY,
    P8K,
    AUTO_HIGHEST,
}

public data class LinkVideoDownloadRequest(
    val parsedLink: ParsedLink,
    val directory: java.io.File,
    val maxBytes: Long,
    val quality: LinkVideoQuality = LinkVideoQuality.P720,
    val ffmpegPath: String = "",
    val resource: LinkVideoResource? = null,
)

/**
 * 本次解析得到的视频资源。与展示卡片分离，不得写入动态快照、后台响应或日志。
 * downloadParameters 只由对应平台插件解释，可能包含短期有效的媒体地址。
 */
public class LinkVideoResource(
    public val platformId: PlatformId,
    public val id: String,
    public val durationSeconds: Long? = null,
    public val downloadParameters: JsonObject = JsonObject(emptyMap()),
) {
    override public fun toString(): String = "LinkVideoResource(platformId=$platformId, id=$id)"
}

public data class LinkVideoDownloadResult(
    val video: MediaRef,
    val fileSizeBytes: Long,
    val title: String = "",
    val durationSeconds: Long? = null,
)

public sealed interface LinkResolution {
    public val parsedLink: ParsedLink

    public data class Dynamic(
        override val parsedLink: ParsedLink,
        public val update: SourceUpdate,
        /**
         * 动态里附带的可下载视频。
         *
         * 仅用于按链接解析模板发送视频（`{video}` 占位符），**不参与动态卡片渲染**——
         * 视频本身已经作为 payload 里的媒体卡块参与渲染。来源插件只有在确实能提供可下载视频时填充，
         * 默认 null 表示这条动态不支持下载视频。
         */
        public val video: LinkVideoResource? = null,
    ) : LinkResolution {
        public val templateType: String? get() = parsedLink.extra.templateType
        public val templateFields: Map<String, String> get() = parsedLink.extra.templateFields

        public fun withTemplate(
            templateType: String? = this.templateType,
            templateFields: Map<String, String> = this.templateFields,
        ): Dynamic = copy(
            parsedLink = parsedLink.copy(extra = parsedLink.extra.withTemplateMeta(templateType, templateFields)),
        )
    }

    public data class Preview(
        override val parsedLink: ParsedLink,
        public val preview: LinkPreview,
        public val video: LinkVideoResource? = null,
    ) : LinkResolution {
        public val templateType: String? get() = parsedLink.extra.templateType
        public val templateFields: Map<String, String> get() = parsedLink.extra.templateFields

        public fun withTemplate(
            templateType: String? = this.templateType,
            templateFields: Map<String, String> = this.templateFields,
        ): Preview = copy(
            parsedLink = parsedLink.copy(extra = parsedLink.extra.withTemplateMeta(templateType, templateFields)),
        )
    }

    public data class Message(
        override val parsedLink: ParsedLink,
        public val batches: List<MessageBatch>,
    ) : LinkResolution

    public data class Failed(
        override val parsedLink: ParsedLink,
        public val reason: String,
        public val cause: Throwable? = null,
    ) : LinkResolution
}

public interface LinkResolver : Plugin {
    public val platformId: PlatformId

    public fun matchesLink(inputUrl: String): Boolean

    public suspend fun parseLink(inputUrl: String): ParsedLink?

    public suspend fun resolveLink(parsedLink: ParsedLink): LinkResolution
}

public interface LinkVideoDownloader : Plugin {
    public val platformId: PlatformId

    public suspend fun downloadVideoLink(request: LinkVideoDownloadRequest): LinkVideoDownloadResult
}
