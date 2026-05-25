package top.colter.dynamic.core.data

import java.util.Collections
import java.util.IdentityHashMap
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlin.reflect.KClass
import kotlin.reflect.KProperty1
import kotlin.reflect.full.declaredMemberProperties
import kotlin.reflect.full.findAnnotation
import kotlin.reflect.jvm.isAccessible
import kotlin.reflect.jvm.jvmErasure

@Serializable(LazyImageSerializer::class)
public data class LazyImage(public val uri: String)

public data class LazyImageReference(
    public val image: LazyImage,
    public val type: ImageType,
)

public object LazyImageSerializer : KSerializer<LazyImage> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor(LazyImage::class.qualifiedName!!, PrimitiveKind.STRING)

    override fun deserialize(decoder: Decoder): LazyImage {
        return LazyImage(decoder.decodeString())
    }

    override fun serialize(encoder: Encoder, value: LazyImage) {
        encoder.encodeString(value.uri)
    }
}

public fun collectLazyImageReferences(obj: Any): List<LazyImageReference> {
    val references = mutableListOf<LazyImageReference>()
    val visited = Collections.newSetFromMap(IdentityHashMap<Any, Boolean>())
    collectLazyImageReferences(obj, ImageType.UNKNOWN, references, visited)
    return references
}

public fun forEachLazyImageFields(obj: Any, block: LazyImage.(ImageType) -> Unit) {
    collectLazyImageReferences(obj).forEach { reference ->
        reference.image.block(reference.type)
    }
}

private fun collectLazyImageReferences(
    value: Any?,
    inheritedType: ImageType,
    references: MutableList<LazyImageReference>,
    visited: MutableSet<Any>,
) {
    if (value == null) return
    when (value) {
        is LazyImage -> references += LazyImageReference(value, inheritedType)
        is Iterable<*> -> value.forEach { collectLazyImageReferences(it, inheritedType, references, visited) }
        else -> collectObjectLazyImageReferences(value, references, visited)
    }
}

private fun collectObjectLazyImageReferences(
    obj: Any,
    references: MutableList<LazyImageReference>,
    visited: MutableSet<Any>,
) {
    val clazz = obj::class
    if (!clazz.shouldInspect()) return
    if (!visited.add(obj)) return

    clazz.declaredMemberProperties.forEach { property ->
        val imageType = property.findAnnotation<ImgType>()?.type ?: ImageType.UNKNOWN
        val value = property.readValue(obj) ?: return@forEach

        if (property.returnType.jvmErasure == LazyImage::class) {
            references += LazyImageReference(value as LazyImage, imageType)
        } else {
            collectLazyImageReferences(value, imageType, references, visited)
        }
    }
}

private fun KClass<*>.shouldInspect(): Boolean {
    return isData && this != LazyImage::class
}

private fun KProperty1<out Any, *>.readValue(obj: Any): Any? {
    return runCatching {
        isAccessible = true
        getter.call(obj)
    }.getOrNull()
}
