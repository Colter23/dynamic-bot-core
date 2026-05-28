package top.colter.dynamic.core.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

@Serializable
public sealed interface DynamicAttachment {
    public val kind: DynamicAttachmentKind
    public val id: String?
    public val link: String?
    public val display: DynamicAttachmentDisplay
}

@Serializable
public enum class DynamicAttachmentKind {
    IMAGE,
    VIDEO,
    AUDIO,
    CARD,
    POLL,
    TAG,
    FILE,
    UNKNOWN,
}

@Serializable
public enum class DynamicAttachmentDisplay {
    INLINE,
    LARGE_CARD,
    SMALL_CARD,
    MINI_CARD,
}

@Serializable
@SerialName("IMAGE")
public data class DynamicImageAttachment(
    val images: List<DynamicImageItem>,
    override val display: DynamicAttachmentDisplay = DynamicAttachmentDisplay.INLINE,
    override val id: String? = null,
    override val link: String? = null,
) : DynamicAttachment {
    override val kind: DynamicAttachmentKind = DynamicAttachmentKind.IMAGE
}

@Serializable
public data class DynamicImageItem(
    @ImgType(ImageType.IMAGES)
    val image: LazyImage,
    val width: Int? = null,
    val height: Int? = null,
    val size: Float? = null,
    val badge: String? = null,
    val alt: String? = null,
)

@Serializable
@SerialName("VIDEO")
public data class DynamicVideoAttachment(
    override val id: String,
    val title: String,
    val description: String = "",
    @ImgType(ImageType.COVER)
    val cover: LazyImage? = null,
    val duration: String? = null,
    val badge: String? = null,
    val metrics: List<DynamicMetric> = emptyList(),
    val videoUri: String? = null,
    override val link: String? = null,
    override val display: DynamicAttachmentDisplay = DynamicAttachmentDisplay.LARGE_CARD,
) : DynamicAttachment {
    override val kind: DynamicAttachmentKind = DynamicAttachmentKind.VIDEO
}

@Serializable
@SerialName("AUDIO")
public data class DynamicAudioAttachment(
    override val id: String? = null,
    val title: String? = null,
    val duration: String? = null,
    val audioUri: String,
    override val link: String? = audioUri,
    override val display: DynamicAttachmentDisplay = DynamicAttachmentDisplay.INLINE,
) : DynamicAttachment {
    override val kind: DynamicAttachmentKind = DynamicAttachmentKind.AUDIO
}

@Serializable
@SerialName("CARD")
public data class DynamicCardAttachment(
    override val id: String? = null,
    val cardType: String,
    val title: String,
    val description: String = "",
    val badge: String? = null,
    @ImgType(ImageType.COVER)
    val cover: LazyImage? = null,
    val coverRatio: Float? = null,
    val info: String? = null,
    override val link: String? = null,
    override val display: DynamicAttachmentDisplay = DynamicAttachmentDisplay.LARGE_CARD,
) : DynamicAttachment {
    override val kind: DynamicAttachmentKind = DynamicAttachmentKind.CARD
}

@Serializable
@SerialName("POLL")
public data class DynamicPollAttachment(
    override val id: String? = null,
    val title: String,
    val options: List<DynamicPollOption> = emptyList(),
    val status: DynamicPollStatus = DynamicPollStatus.UNKNOWN,
    override val link: String? = null,
    override val display: DynamicAttachmentDisplay = DynamicAttachmentDisplay.INLINE,
) : DynamicAttachment {
    override val kind: DynamicAttachmentKind = DynamicAttachmentKind.POLL
}

@Serializable
public data class DynamicPollOption(
    val id: String? = null,
    val text: String,
    val votes: Long? = null,
    val displayVotes: String? = null,
)

@Serializable
public enum class DynamicPollStatus {
    OPEN,
    CLOSED,
    UNKNOWN,
}

@Serializable
@SerialName("TAG")
public data class DynamicTagAttachment(
    override val id: String? = null,
    val text: String,
    val tagType: DynamicContentTagType = DynamicContentTagType.UNKNOWN,
    override val link: String? = null,
    override val display: DynamicAttachmentDisplay = DynamicAttachmentDisplay.INLINE,
) : DynamicAttachment {
    override val kind: DynamicAttachmentKind = DynamicAttachmentKind.TAG
}

@Serializable
@SerialName("FILE")
public data class DynamicFileAttachment(
    override val id: String? = null,
    val name: String,
    val uri: String,
    val mimeType: String? = null,
    val sizeBytes: Long? = null,
    override val link: String? = uri,
    override val display: DynamicAttachmentDisplay = DynamicAttachmentDisplay.INLINE,
) : DynamicAttachment {
    override val kind: DynamicAttachmentKind = DynamicAttachmentKind.FILE
}

@Serializable
@SerialName("UNKNOWN")
public data class DynamicUnknownAttachment(
    override val id: String? = null,
    val sourceType: String? = null,
    val data: JsonElement? = null,
    override val link: String? = null,
    override val display: DynamicAttachmentDisplay = DynamicAttachmentDisplay.INLINE,
) : DynamicAttachment {
    override val kind: DynamicAttachmentKind = DynamicAttachmentKind.UNKNOWN
}
