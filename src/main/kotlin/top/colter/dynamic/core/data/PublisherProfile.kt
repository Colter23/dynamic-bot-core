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
) {
    public fun toSnapshot(): PublisherSnapshot = PublisherSnapshot(
        identity = PublisherIdentity(
            platformId = platformId,
            externalId = externalId,
            type = type,
        ),
        name = name,
        official = official,
        state = state,
        face = face,
        header = header,
        pendant = pendant,
    )
}
