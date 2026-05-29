package top.colter.dynamic.core.data

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

@Serializable
public data class PublisherProfile(
    val key: PublisherKey,
    val name: String,
    val official: String? = null,
    val state: EntityState = EntityState.ACTIVE,
    @MediaType(MediaKind.AVATAR)
    val avatar: MediaRef,
    @MediaType(MediaKind.COVER)
    val banner: MediaRef? = null,
    @MediaType(MediaKind.AVATAR)
    val pendant: MediaRef? = null,
    val metadata: Map<String, JsonElement> = emptyMap(),
) {
    public val platformId: PlatformId
        get() = key.platformId

    public val externalId: String
        get() = key.externalId

    public val kind: PublisherKind
        get() = key.kind

    public fun toSnapshot(): PublisherSnapshot = PublisherSnapshot(
        key = key,
        name = name,
        official = official,
        state = state,
        avatar = avatar,
        banner = banner,
        pendant = pendant,
        metadata = metadata,
    )
}

@Serializable
public data class PublisherSnapshot(
    val key: PublisherKey,
    val name: String,
    val official: String? = null,
    val state: EntityState = EntityState.ACTIVE,
    @MediaType(MediaKind.AVATAR)
    val avatar: MediaRef,
    @MediaType(MediaKind.COVER)
    val banner: MediaRef? = null,
    @MediaType(MediaKind.AVATAR)
    val pendant: MediaRef? = null,
    val metadata: Map<String, JsonElement> = emptyMap(),
) {
    public val platformId: PlatformId
        get() = key.platformId

    public val externalId: String
        get() = key.externalId

    public val kind: PublisherKind
        get() = key.kind

    public fun toProfile(): PublisherProfile = PublisherProfile(
        key = key,
        name = name,
        official = official,
        state = state,
        avatar = avatar,
        banner = banner,
        pendant = pendant,
        metadata = metadata,
    )
}

@Serializable
public data class Publisher(
    val id: Int,
    val key: PublisherKey,
    val name: String,
    val official: String? = null,
    val state: EntityState = EntityState.ACTIVE,
    @MediaType(MediaKind.AVATAR)
    val avatar: MediaRef,
    @MediaType(MediaKind.COVER)
    val banner: MediaRef? = null,
    @MediaType(MediaKind.AVATAR)
    val pendant: MediaRef? = null,
    val metadata: Map<String, JsonElement> = emptyMap(),
    val createTime: Long,
    val createUser: Int,
) {
    public val platformId: PlatformId
        get() = key.platformId

    public val externalId: String
        get() = key.externalId

    public val kind: PublisherKind
        get() = key.kind

    public fun toSnapshot(): PublisherSnapshot = PublisherSnapshot(
        key = key,
        name = name,
        official = official,
        state = state,
        avatar = avatar,
        banner = banner,
        pendant = pendant,
        metadata = metadata,
    )

    public fun toProfile(): PublisherProfile = PublisherProfile(
        key = key,
        name = name,
        official = official,
        state = state,
        avatar = avatar,
        banner = banner,
        pendant = pendant,
        metadata = metadata,
    )
}
