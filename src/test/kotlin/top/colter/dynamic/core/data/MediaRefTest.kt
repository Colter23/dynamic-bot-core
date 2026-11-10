package top.colter.dynamic.core.data

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString

class MediaRefTest {
    @Test
    fun previewShouldRoundTripWithoutChangingOriginalUri() {
        val image = MediaRef(
            uri = "https://example.com/image.jpg",
            kind = MediaKind.IMAGE,
            width = 4000,
            height = 12000,
            previewUri = "https://example.com/image.jpg@1920w_80q.webp",
        )

        val decoded = coreJson.decodeFromString<MediaRef>(coreJson.encodeToString(image))

        assertEquals(image, decoded)
        assertEquals(image.previewUri, image.copy(alt = "preview").previewUri)
        assertNull(coreJson.decodeFromString<MediaRef>("""{"uri":"old.jpg","kind":"IMAGE"}""").previewUri)
    }

    @Test
    fun legacyJvmEntryPointsShouldRemainAvailable() {
        val legacyTypes = arrayOf<Class<*>>(
            String::class.java, MediaKind::class.java, String::class.java,
            Int::class.javaObjectType, Int::class.javaObjectType, String::class.java,
        )
        val marker = Class.forName("kotlin.jvm.internal.DefaultConstructorMarker")
        val legacyDefaultTypes = legacyTypes + arrayOf(Int::class.javaPrimitiveType!!, marker)
        val constructor = MediaRef::class.java.getConstructor(*legacyDefaultTypes)
        val image = constructor.newInstance("image.jpg", null, null, null, null, null, 62, null)
        assertEquals(MediaKind.OTHER, image.kind)
        assertNull(image.previewUri)

        val copy = MediaRef::class.java.getMethod(
            "copy\$default",
            MediaRef::class.java, *legacyTypes, Int::class.javaPrimitiveType, Any::class.java,
        )
        val copied = copy.invoke(null, image, "other.jpg", null, null, null, null, null, 62, null) as MediaRef
        assertEquals("other.jpg", copied.uri)
        assertEquals(MediaKind.OTHER, copied.kind)
        MediaRef::class.java.getConstructor(*legacyTypes)
        MediaRef::class.java.getMethod("copy", *legacyTypes)
    }
}
