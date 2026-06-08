package top.colter.dynamic.core.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
public data class DynamicContent(
    val nodes: List<DynamicContentNode>,
) {
    public val plainText: String
        get() = nodes.joinToString(separator = "") { it.text }

    public companion object {
        public fun text(value: String): DynamicContent = DynamicContent(
            nodes = listOf(DynamicContentNodeText(value)),
        )
    }
}

@Serializable
public sealed interface DynamicContentNode {
    public val text: String
}

@Serializable
@SerialName("TEXT")
public data class DynamicContentNodeText(
    override val text: String,
) : DynamicContentNode

@Serializable
@SerialName("EMOJI")
public data class DynamicContentNodeEmoji(
    override val text: String,
    @MediaType(MediaKind.EMOJI)
    val image: MediaRef? = null,
) : DynamicContentNode

@Serializable
public data class DynamicContentIcon(
    val platformId: PlatformId,
    val assetKey: String,
    val alt: String = "",
) {
    init {
        require(assetKey.isNotBlank()) { "动态内容图标资源 key 不能为空" }
    }
}

@Serializable
@SerialName("LINK")
public data class DynamicContentNodeLink(
    override val text: String,
    val icon: DynamicContentIcon? = null,
    val url: String? = null,
) : DynamicContentNode

@Serializable
@SerialName("MENTION")
public data class DynamicContentNodeMention(
    override val text: String,
    val publisherKey: PublisherKey? = null,
    val url: String? = null,
) : DynamicContentNode

@Serializable
@SerialName("TAG")
public data class DynamicContentNodeTag(
    override val text: String,
    val icon: DynamicContentIcon? = null,
    val tagType: DynamicContentTagType = DynamicContentTagType.HASHTAG,
    val externalId: String? = null,
    val url: String? = null,
) : DynamicContentNode

@Serializable
public enum class DynamicContentTagType {
    HASHTAG,
    TOPIC,
    CASHTAG,
    UNKNOWN,
}
