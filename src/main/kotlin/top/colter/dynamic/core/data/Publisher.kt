package top.colter.dynamic.core.data

import kotlinx.serialization.Serializable

@Serializable
public data class PublisherInfo(
    val key: PublisherKey,
    val name: String,
    val avatarBadgeKey: String? = null,
    val state: EntityState = EntityState.ACTIVE,
    @MediaType(MediaKind.AVATAR)
    val avatar: MediaRef,
    @MediaType(MediaKind.COVER)
    val banner: MediaRef? = null,
    @MediaType(MediaKind.AVATAR)
    val pendant: MediaRef? = null,
) {
    public val platformId: PlatformId
        get() = key.platformId

    public val externalId: String
        get() = key.externalId

    public val kind: PublisherKind
        get() = key.kind
}

@Serializable
public data class Publisher(
    val id: Int,
    val key: PublisherKey,
    val name: String,
    val avatarBadgeKey: String? = null,
    val state: EntityState = EntityState.ACTIVE,
    @MediaType(MediaKind.AVATAR)
    val avatar: MediaRef,
    @MediaType(MediaKind.COVER)
    val banner: MediaRef? = null,
    @MediaType(MediaKind.AVATAR)
    val pendant: MediaRef? = null,
    val createTime: Long,
    val createUser: Int,
) {
    public val platformId: PlatformId
        get() = key.platformId

    public val externalId: String
        get() = key.externalId

    public val kind: PublisherKind
        get() = key.kind

    public fun toInfo(): PublisherInfo = PublisherInfo(
        key = key,
        name = name,
        avatarBadgeKey = avatarBadgeKey,
        state = state,
        avatar = avatar,
        banner = banner,
        pendant = pendant,
    )
}
