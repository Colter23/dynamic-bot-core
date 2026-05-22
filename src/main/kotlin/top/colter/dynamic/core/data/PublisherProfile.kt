package top.colter.dynamic.core.data

public data class PublisherProfile(
    val platform: String,
    val userId: String,
    val type: PublisherType = PublisherType.USER,
    val name: String,
    val official: String? = null,
    val state: Int = 1,
    val face: LazyImage,
    val header: LazyImage? = null,
    val pendant: LazyImage? = null,
)
