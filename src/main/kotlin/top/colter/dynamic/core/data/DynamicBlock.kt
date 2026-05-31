package top.colter.dynamic.core.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
public sealed interface DynamicBlock {
    public val blockKind: DynamicBlockKind
    public val role: DynamicBlockRole
    public val id: String?
    public val link: String?
    public val sourceKind: String?
}

@Serializable
public enum class DynamicBlockKind {
    TEXT,
    IMAGE,
    VIDEO,
    CARD,
    POLL,
    REPOST,
}

@Serializable
public enum class DynamicBlockRole {
    BODY,
    ADDITIONAL,
}

@Serializable
@SerialName("TEXT")
public data class TextBlock(
    val content: DynamicContent,
    override val id: String? = null,
    override val link: String? = null,
    override val sourceKind: String? = null,
    override val role: DynamicBlockRole = DynamicBlockRole.BODY,
) : DynamicBlock {
    override val blockKind: DynamicBlockKind = DynamicBlockKind.TEXT
}

@Serializable
@SerialName("IMAGE")
public data class ImageGridBlock(
    val images: List<ImageItem>,
    override val id: String? = null,
    override val link: String? = null,
    override val sourceKind: String? = null,
    override val role: DynamicBlockRole = DynamicBlockRole.BODY,
) : DynamicBlock {
    override val blockKind: DynamicBlockKind = DynamicBlockKind.IMAGE
}

@Serializable
public data class ImageItem(
    @MediaType(MediaKind.IMAGE)
    val image: MediaRef,
    val width: Int? = null,
    val height: Int? = null,
    val sizeBytes: Long? = null,
    val badge: String? = null,
    val alt: String? = null,
)

@Serializable
@SerialName("MEDIA_CARD")
public data class MediaCardBlock(
    val card: DynamicMediaCard,
    val style: MediaCardStyle,
    override val role: DynamicBlockRole = DynamicBlockRole.BODY,
) : DynamicBlock {
    override val blockKind: DynamicBlockKind
        get() = if (card.kind == DynamicMediaCardKind.VIDEO) DynamicBlockKind.VIDEO else DynamicBlockKind.CARD
    override val id: String?
        get() = card.id
    override val link: String?
        get() = card.link
    override val sourceKind: String?
        get() = card.sourceKind
}

@Serializable
public enum class MediaCardStyle {
    LARGE,
    SMALL,
    MINI,
}

@Serializable
public data class DynamicMediaCard(
    val kind: DynamicMediaCardKind = DynamicMediaCardKind.UNKNOWN,
    val sourceKind: String? = null,
    val id: String? = null,
    val title: String,
    val description: String = "",
    val badge: String? = null,
    @MediaType(MediaKind.COVER)
    val cover: MediaRef? = null,
    val coverRatio: Float? = null,
    val durationSeconds: Long? = null,
    val info: String? = null,
    val metrics: List<DynamicMetric> = emptyList(),
    val mediaUri: String? = null,
    val link: String? = null,
)

@Serializable
public enum class DynamicMediaCardKind {
    VIDEO,
    ARTICLE,
    LIVE,
    MUSIC,
    COLLECTION,
    PRODUCT,
    LINK,
    BLOCKED,
    UNKNOWN,
}

@Serializable
@SerialName("REPOST")
public data class RepostBlock(
    val referenceKind: DynamicReferenceKind,
    val key: UpdateKey,
    override val link: String? = null,
    val embedded: SourceUpdate? = null,
    override val role: DynamicBlockRole = DynamicBlockRole.BODY,
) : DynamicBlock {
    override val blockKind: DynamicBlockKind = DynamicBlockKind.REPOST
    override val id: String
        get() = key.externalId
    override val sourceKind: String? = null
}

@Serializable
@SerialName("POLL")
public data class PollBlock(
    override val id: String? = null,
    val title: String,
    val options: List<PollOption> = emptyList(),
    val status: PollStatus = PollStatus.UNKNOWN,
    override val link: String? = null,
    override val sourceKind: String? = null,
    override val role: DynamicBlockRole = DynamicBlockRole.BODY,
) : DynamicBlock {
    override val blockKind: DynamicBlockKind = DynamicBlockKind.POLL
}

@Serializable
public data class PollOption(
    val id: String? = null,
    val text: String,
    val votes: Long? = null,
    val displayVotes: String? = null,
)

@Serializable
public enum class PollStatus {
    OPEN,
    CLOSED,
    UNKNOWN,
}
