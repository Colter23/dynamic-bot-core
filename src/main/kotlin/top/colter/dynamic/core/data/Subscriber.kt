package top.colter.dynamic.core.data

public data class Subscriber(
    val id: Int,
    val address: TargetAddress,
    val name: String,
    val state: SubscriberState = SubscriberState.ACTIVE,
    val createTime: Long,
    val createUser: Int,
    val avatar: MediaRef? = null,
) {
    public val platformId: PlatformId
        get() = address.platformId

    public val kind: TargetKind
        get() = address.kind

    public val externalId: String
        get() = address.externalId
}
