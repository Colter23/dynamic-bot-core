package top.colter.dynamic.core.data

import kotlinx.serialization.Serializable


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
)
