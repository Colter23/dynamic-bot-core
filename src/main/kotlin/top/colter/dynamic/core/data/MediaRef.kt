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
    /** 仅用于绘图的预览地址；原图查看和消息发送仍使用 [uri]。 */
    val previewUri: String? = null,
) {
    // 保留已有插件调用的构造器和 copy JVM 签名，包括 Kotlin 默认参数入口。
    public constructor(
        uri: String,
        kind: MediaKind = MediaKind.OTHER,
        alt: String? = null,
        width: Int? = null,
        height: Int? = null,
        mimeType: String? = null,
    ) : this(uri, kind, alt, width, height, mimeType, previewUri = null)

    public fun copy(
        uri: String = this.uri,
        kind: MediaKind = this.kind,
        alt: String? = this.alt,
        width: Int? = this.width,
        height: Int? = this.height,
        mimeType: String? = this.mimeType,
    ): MediaRef = MediaRef(uri, kind, alt, width, height, mimeType, previewUri)
}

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
    blocks.forEach { block -> addAll(block.mediaReferences()) }
}

private fun DynamicBlock.mediaReferences(): List<MediaReference> {
    return when (this) {
        is TextBlock -> content.mediaReferences()
        is ImageGridBlock -> images.map { it.image.asReference(MediaKind.IMAGE) }
        is MediaCardBlock -> listOfNotNull(
            card.cover?.asReference(MediaKind.COVER),
            card.mediaUri?.takeIf { it.isNotBlank() }?.let {
                MediaRef(uri = it, kind = MediaKind.VIDEO).asReference(MediaKind.VIDEO)
            },
        )
        is PollBlock -> emptyList()
        is RepostBlock -> embedded?.mediaReferences().orEmpty()
    }
}

private fun DynamicContent.mediaReferences(): List<MediaReference> {
    return nodes.mapNotNull { node ->
        when (node) {
            is DynamicContentNodeEmoji -> node.image?.asReference(MediaKind.EMOJI)
            else -> null
        }
    }
}

private fun MediaRef.asReference(defaultKind: MediaKind): MediaReference {
    return MediaReference(
        media = this,
        kind = kind.takeIf { it != MediaKind.OTHER } ?: defaultKind,
    )
}
