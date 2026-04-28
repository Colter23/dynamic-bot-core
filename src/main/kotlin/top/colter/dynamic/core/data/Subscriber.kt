package top.colter.dynamic.core.data


public data class Subscriber(
    val id: Int,
    val platform: String,
    val type: SubscriberType? = null,
    val userId: String,
    val name: String,
    val state: Int,

//    val publishers: List<String>,

    val createTime: Long,
    val createUser: Int,
)