package top.colter.dynamic.core.data

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialInfo
import kotlinx.serialization.Serializable

@Serializable
public data class MediaRef(
    val uri: String,
    val kind: MediaKind = MediaKind.OTHER,
    val alt: String? = null,
    val width: Int? = null,
    val height: Int? = null,
    val mimeType: String? = null,
)

@Serializable
public enum class MediaKind {
    AVATAR,
    EMOJI,
    COVER,
    IMAGE,
    VIDEO,
    AUDIO,
    FILE,
    OTHER,
}

@OptIn(ExperimentalSerializationApi::class)
@SerialInfo
@Target(AnnotationTarget.PROPERTY)
public annotation class MediaType(
    val kind: MediaKind = MediaKind.OTHER,
)

public data class MediaReference(
    public val media: MediaRef,
    public val kind: MediaKind,
)

public fun SourceUpdate.mediaReferences(): List<MediaReference> = buildList {
    add(publisher.avatar.asReference(MediaKind.AVATAR))
    publisher.banner?.let { add(it.asReference(MediaKind.COVER)) }
    publisher.pendant?.let { add(it.asReference(MediaKind.AVATAR)) }
    addAll(payload.mediaReferences())
}

private fun SourcePayload.mediaReferences(): List<MediaReference> {
    return when (this) {
        is DynamicPayload -> mediaReferences()
        is LivePayload -> listOfNotNull(cover?.asReference(MediaKind.COVER))
    }
}

private fun DynamicPayload.mediaReferences(): List<MediaReference> = buildList {
    content?.nodes.orEmpty().forEach { node ->
        when (node) {
            is DynamicContentNodeEmoji -> node.image?.let { add(it.asReference(MediaKind.EMOJI)) }
            is DynamicContentNodeLink -> node.icon?.let { add(it.asReference(MediaKind.IMAGE)) }
            else -> Unit
        }
    }
    attachments.forEach { attachment ->
        addAll(attachment.mediaReferences())
    }
    references.mapNotNull { it.embedded }.forEach { embedded ->
        addAll(embedded.mediaReferences())
    }
}

private fun DynamicAttachment.mediaReferences(): List<MediaReference> {
    return when (this) {
        is ImageAttachment -> images.map { it.image.asReference(MediaKind.IMAGE) }
        is VideoAttachment -> listOfNotNull(
            cover?.asReference(MediaKind.COVER),
            mediaUri?.takeIf { it.isNotBlank() }?.let {
                MediaRef(uri = it, kind = MediaKind.VIDEO).asReference(MediaKind.VIDEO)
            },
        )
        is CardAttachment -> listOfNotNull(cover?.asReference(MediaKind.COVER))
        is PollAttachment -> emptyList()
    }
}

private fun MediaRef.asReference(defaultKind: MediaKind): MediaReference {
    return MediaReference(
        media = this,
        kind = kind.takeIf { it != MediaKind.OTHER } ?: defaultKind,
    )
}
