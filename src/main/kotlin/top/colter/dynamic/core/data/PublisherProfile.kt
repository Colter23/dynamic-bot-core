package top.colter.dynamic.core.data

public data class PublisherProfile(
    val platformId: String,
    val externalId: String,
    val type: PublisherType = PublisherType.USER,
    val name: String,
    val official: String? = null,
    val state: EntityState = EntityState.ACTIVE,
    val face: LazyImage,
    val header: LazyImage? = null,
    val pendant: LazyImage? = null,
)
