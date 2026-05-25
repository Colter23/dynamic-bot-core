package top.colter.dynamic.core.data

import kotlin.test.Test
import kotlin.test.assertEquals

class LazyImageReferenceTest {

    @Test
    fun collectReferencesShouldHandleNullableListsAndNestedData() {
        val holder = Holder(
            face = LazyImage("https://example.com/face.png"),
            images = listOf(
                LazyImage("https://example.com/a.png"),
                null,
                LazyImage("https://example.com/b.png"),
            ),
            child = Child(
                emoji = LazyImage("https://example.com/emoji.png"),
                nested = Nested(LazyImage("https://example.com/cover.png")),
            ),
        )

        val references = collectLazyImageReferences(holder)
            .associate { it.image.uri to it.type }

        assertEquals(ImageType.USER, references["https://example.com/face.png"])
        assertEquals(ImageType.IMAGES, references["https://example.com/a.png"])
        assertEquals(ImageType.IMAGES, references["https://example.com/b.png"])
        assertEquals(ImageType.EMOJI, references["https://example.com/emoji.png"])
        assertEquals(ImageType.COVER, references["https://example.com/cover.png"])
        assertEquals(5, references.size)
    }

    @Test
    fun collectReferencesShouldAvoidCycles() {
        val node = Node(icon = LazyImage("https://example.com/icon.png"))
        node.next = node

        val references = collectLazyImageReferences(node)

        assertEquals(listOf(LazyImageReference(LazyImage("https://example.com/icon.png"), ImageType.OTHER)), references)
    }

    private data class Holder(
        @ImgType(ImageType.USER)
        val face: LazyImage?,
        @ImgType(ImageType.IMAGES)
        val images: List<LazyImage?>,
        val child: Child?,
    )

    private data class Child(
        @ImgType(ImageType.EMOJI)
        val emoji: LazyImage?,
        val nested: Nested?,
    )

    private data class Nested(
        @ImgType(ImageType.COVER)
        val cover: LazyImage,
    )

    private data class Node(
        @ImgType(ImageType.OTHER)
        val icon: LazyImage,
    ) {
        var next: Node? = null
    }
}
