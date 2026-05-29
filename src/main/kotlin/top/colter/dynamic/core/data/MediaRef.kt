package top.colter.dynamic.core.data

import java.util.Collections
import java.util.IdentityHashMap
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialInfo
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlin.reflect.KClass
import kotlin.reflect.KProperty1
import kotlin.reflect.full.declaredMemberProperties
import kotlin.reflect.full.findAnnotation
import kotlin.reflect.jvm.isAccessible
import kotlin.reflect.jvm.jvmErasure

@Serializable
public data class MediaRef(
    val uri: String,
    val kind: MediaKind = MediaKind.OTHER,
    val alt: String? = null,
    val width: Int? = null,
    val height: Int? = null,
    val mimeType: String? = null,
    val headers: Map<String, String> = emptyMap(),
    val cacheKey: String? = null,
    val metadata: Map<String, JsonElement> = emptyMap(),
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

public fun collectMediaReferences(obj: Any): List<MediaReference> {
    val references = mutableListOf<MediaReference>()
    val visited = Collections.newSetFromMap(IdentityHashMap<Any, Boolean>())
    collectMediaReferences(obj, MediaKind.OTHER, references, visited)
    return references
}

public fun forEachMediaFields(obj: Any, block: MediaRef.(MediaKind) -> Unit) {
    collectMediaReferences(obj).forEach { reference ->
        reference.media.block(reference.kind)
    }
}

private fun collectMediaReferences(
    value: Any?,
    inheritedKind: MediaKind,
    references: MutableList<MediaReference>,
    visited: MutableSet<Any>,
) {
    if (value == null) return
    when (value) {
        is MediaRef -> references += MediaReference(
            media = value,
            kind = value.kind.takeIf { it != MediaKind.OTHER } ?: inheritedKind,
        )
        is Iterable<*> -> value.forEach { collectMediaReferences(it, inheritedKind, references, visited) }
        else -> collectObjectMediaReferences(value, references, visited)
    }
}

private fun collectObjectMediaReferences(
    obj: Any,
    references: MutableList<MediaReference>,
    visited: MutableSet<Any>,
) {
    val clazz = obj::class
    if (!clazz.shouldInspect()) return
    if (!visited.add(obj)) return

    clazz.declaredMemberProperties.forEach { property ->
        val mediaKind = property.findAnnotation<MediaType>()?.kind ?: MediaKind.OTHER
        val value = property.readValue(obj) ?: return@forEach

        if (property.returnType.jvmErasure == MediaRef::class) {
            val media = value as MediaRef
            references += MediaReference(
                media = media,
                kind = media.kind.takeIf { it != MediaKind.OTHER } ?: mediaKind,
            )
        } else {
            collectMediaReferences(value, mediaKind, references, visited)
        }
    }
}

private fun KClass<*>.shouldInspect(): Boolean {
    return isData && this != MediaRef::class
}

private fun KProperty1<out Any, *>.readValue(obj: Any): Any? {
    return runCatching {
        isAccessible = true
        getter.call(obj)
    }.getOrNull()
}

