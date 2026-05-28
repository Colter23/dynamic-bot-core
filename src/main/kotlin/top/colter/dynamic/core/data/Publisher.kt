package top.colter.dynamic.core.data

import kotlinx.serialization.Serializable

@Serializable
public data class PublisherIdentity(
    val platformId: String,
    val externalId: String,
    val type: PublisherType = PublisherType.USER,
)

@Serializable
public data class PublisherSnapshot(
    val identity: PublisherIdentity,
    val name: String,
    val official: String? = null,
    val state: EntityState = EntityState.ACTIVE,

    @ImgType(ImageType.USER)
    val face: LazyImage,
    @ImgType(ImageType.USER)
    val pendant: LazyImage? = null,
    @ImgType(ImageType.USER)
    val header: LazyImage? = null,
) {
    public val platformId: String
        get() = identity.platformId

    public val externalId: String
        get() = identity.externalId

    public val type: PublisherType
        get() = identity.type
}


/**
 * 发布者
 *
 *
 */
@Serializable
public data class Publisher(
    val id: Int,
    val platformId: String,
    val type: PublisherType,
    val externalId: String,
    val name: String,
    val official: String? = null,
    val state: EntityState = EntityState.ACTIVE,

    @ImgType(ImageType.USER)
    val face: LazyImage,
    @ImgType(ImageType.USER)
    val pendant: LazyImage? = null,
    @ImgType(ImageType.USER)
    var header: LazyImage? = null,

    val createTime: Long,
    val createUser: Int,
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
        pendant = pendant,
        header = header,
    )
}
