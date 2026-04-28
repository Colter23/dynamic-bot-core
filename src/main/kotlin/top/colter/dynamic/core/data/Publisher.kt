package top.colter.dynamic.core.data


/**
 * 发布者
 *
 *
 */
public data class Publisher(
    val id: Int,
    val platform: String? = null,
    val type: PublisherType? = null,
    val userId: String? = null,
    val name: String? = null,
    val official: String? = null,
    val state: Int? = null,
    val subscribeNum: Int? = null,

    @ImgType(ImageType.USER)
    val face: LazyImage? = null,
    @ImgType(ImageType.USER)
    val pendant: LazyImage? = null,
    @ImgType(ImageType.USER)
    val header: LazyImage? = null,

    val createTime: Long? = null,
    val createUser: Int? = null,
) {
//    val id: String get() = "${platform.pid}${type.value}${userId}"
}
