package top.colter.dynamic.core.data

import java.util.Collections
import java.util.IdentityHashMap
import kotlinx.serialization.Serializable
import kotlin.reflect.KClass
import kotlin.reflect.KProperty1
import kotlin.reflect.full.declaredMemberProperties
import kotlin.reflect.full.findAnnotation
import kotlin.reflect.jvm.isAccessible
import kotlin.reflect.jvm.jvmErasure

@Serializable
public data class LazyImage(
    public val uri: String,
    public val alt: String? = null,
    public val width: Int? = null,
    public val height: Int? = null,
    public val mimeType: String? = null,
    public val category: ImageType = ImageType.UNKNOWN,
    public val headers: Map<String, String> = emptyMap(),
)

public data class LazyImageReference(
    public val image: LazyImage,
    public val type: ImageType,
)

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
        is LazyImage -> references += LazyImageReference(
            image = value,
            type = value.category.takeIf { it != ImageType.UNKNOWN } ?: inheritedType,
        )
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
            val image = value as LazyImage
            references += LazyImageReference(
                image = image,
                type = image.category.takeIf { it != ImageType.UNKNOWN } ?: imageType,
            )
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
