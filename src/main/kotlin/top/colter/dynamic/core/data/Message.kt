package top.colter.dynamic.core.data

public data class Message(
    val platform: String,
    val name: String,
    val uid: String,
    val did: String,
    val time: String,
    val content: String,
    val link: String,
    val image: String,
    val draw: String,
    val targetType: String = "OTHER",
    val targetId: String = "",
)
