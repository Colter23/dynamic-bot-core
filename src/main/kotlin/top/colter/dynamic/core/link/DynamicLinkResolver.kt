package top.colter.dynamic.core.link

import top.colter.dynamic.core.data.PlatformId
import top.colter.dynamic.core.data.SourceUpdate
import top.colter.dynamic.core.plugin.Plugin

public data class ParsedDynamicLink(
    val platformId: PlatformId,
    public val updateId: String,
    val normalizedUrl: String,
    public val sourceUrl: String = normalizedUrl,
)

public sealed interface DynamicLinkResolution {
    public val parsedLink: ParsedDynamicLink

    public data class Success(
        override val parsedLink: ParsedDynamicLink,
        public val update: SourceUpdate,
    ) : DynamicLinkResolution

    public data class Failed(
        override val parsedLink: ParsedDynamicLink,
        public val reason: String,
        public val cause: Throwable? = null,
    ) : DynamicLinkResolution
}

public interface DynamicLinkResolver : Plugin {
    public val platformId: PlatformId

    public suspend fun parseDynamicLink(inputUrl: String): ParsedDynamicLink?

    public suspend fun resolveDynamicLink(parsedLink: ParsedDynamicLink): DynamicLinkResolution
}
