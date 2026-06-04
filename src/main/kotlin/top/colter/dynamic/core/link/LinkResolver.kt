package top.colter.dynamic.core.link

import kotlinx.serialization.json.JsonObject
import top.colter.dynamic.core.data.DynamicMetric
import top.colter.dynamic.core.data.MediaRef
import top.colter.dynamic.core.data.MessageBatch
import top.colter.dynamic.core.data.PlatformId
import top.colter.dynamic.core.data.PublisherInfo
import top.colter.dynamic.core.data.SourceUpdate
import top.colter.dynamic.core.plugin.Plugin

public object LinkKinds {
    public const val DYNAMIC: String = "dynamic"
    public const val VIDEO: String = "video"
    public const val LIVE: String = "live"
    public const val USER: String = "user"
}

public data class ParsedLink(
    val platformId: PlatformId,
    val kind: String,
    val targetId: String,
    val normalizedUrl: String,
    val sourceUrl: String = normalizedUrl,
    val extra: JsonObject? = null,
)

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
)

public sealed interface LinkResolution {
    public val parsedLink: ParsedLink

    public data class Dynamic(
        override val parsedLink: ParsedLink,
        public val update: SourceUpdate,
    ) : LinkResolution

    public data class Preview(
        override val parsedLink: ParsedLink,
        public val preview: LinkPreview,
    ) : LinkResolution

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

    public suspend fun parseLink(inputUrl: String): ParsedLink?

    public suspend fun resolveLink(parsedLink: ParsedLink): LinkResolution
}
