package top.colter.dynamic.core.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

@Serializable
public sealed interface DynamicAttachment {
    public val kind: DynamicAttachmentKind
    public val id: String?
    public val link: String?
    public val metadata: Map<String, JsonElement>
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
@SerialName("IMAGE")
public data class ImageAttachment(
    val images: List<ImageItem>,
    override val id: String? = null,
    override val link: String? = null,
    override val metadata: Map<String, JsonElement> = emptyMap(),
) : DynamicAttachment {
    override val kind: DynamicAttachmentKind = DynamicAttachmentKind.IMAGE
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
@SerialName("VIDEO")
public data class VideoAttachment(
    override val id: String,
    val title: String,
    val description: String = "",
    @MediaType(MediaKind.COVER)
    val cover: MediaRef? = null,
    val durationSeconds: Long? = null,
    val badge: String? = null,
    val metrics: List<DynamicMetric> = emptyList(),
    val mediaUri: String? = null,
    override val link: String? = null,
    override val metadata: Map<String, JsonElement> = emptyMap(),
) : DynamicAttachment {
    override val kind: DynamicAttachmentKind = DynamicAttachmentKind.VIDEO
}

@Serializable
@SerialName("AUDIO")
public data class AudioAttachment(
    override val id: String? = null,
    val title: String? = null,
    val durationSeconds: Long? = null,
    val mediaUri: String,
    override val link: String? = mediaUri,
    override val metadata: Map<String, JsonElement> = emptyMap(),
) : DynamicAttachment {
    override val kind: DynamicAttachmentKind = DynamicAttachmentKind.AUDIO
}

@Serializable
@SerialName("CARD")
public data class CardAttachment(
    override val id: String? = null,
    val cardKind: String,
    val title: String,
    val description: String = "",
    val badge: String? = null,
    @MediaType(MediaKind.COVER)
    val cover: MediaRef? = null,
    val coverRatio: Float? = null,
    val info: String? = null,
    override val link: String? = null,
    override val metadata: Map<String, JsonElement> = emptyMap(),
) : DynamicAttachment {
    override val kind: DynamicAttachmentKind = DynamicAttachmentKind.CARD
}

@Serializable
@SerialName("POLL")
public data class PollAttachment(
    override val id: String? = null,
    val title: String,
    val options: List<PollOption> = emptyList(),
    val status: PollStatus = PollStatus.UNKNOWN,
    override val link: String? = null,
    override val metadata: Map<String, JsonElement> = emptyMap(),
) : DynamicAttachment {
    override val kind: DynamicAttachmentKind = DynamicAttachmentKind.POLL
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

@Serializable
@SerialName("TAG")
public data class TagAttachment(
    override val id: String? = null,
    val text: String,
    val tagType: DynamicContentTagType = DynamicContentTagType.UNKNOWN,
    override val link: String? = null,
    override val metadata: Map<String, JsonElement> = emptyMap(),
) : DynamicAttachment {
    override val kind: DynamicAttachmentKind = DynamicAttachmentKind.TAG
}

@Serializable
@SerialName("FILE")
public data class FileAttachment(
    override val id: String? = null,
    val name: String,
    @MediaType(MediaKind.FILE)
    val media: MediaRef,
    val sizeBytes: Long? = null,
    override val link: String? = media.uri,
    override val metadata: Map<String, JsonElement> = emptyMap(),
) : DynamicAttachment {
    override val kind: DynamicAttachmentKind = DynamicAttachmentKind.FILE
}

@Serializable
@SerialName("UNKNOWN")
public data class UnknownAttachment(
    override val id: String? = null,
    val sourceType: String? = null,
    val data: JsonElement? = null,
    override val link: String? = null,
    override val metadata: Map<String, JsonElement> = emptyMap(),
) : DynamicAttachment {
    override val kind: DynamicAttachmentKind = DynamicAttachmentKind.UNKNOWN
}
