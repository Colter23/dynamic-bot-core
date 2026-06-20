package top.colter.dynamic.core.data

import kotlinx.serialization.Serializable

@Serializable
public enum class SubscriberState(
    public val allowsInbound: Boolean,
    public val allowsActiveDelivery: Boolean,
) {
    ACTIVE(allowsInbound = true, allowsActiveDelivery = true),
    DELIVERY_PAUSED(allowsInbound = true, allowsActiveDelivery = false),
    BLOCKED(allowsInbound = false, allowsActiveDelivery = false),
    ;

    public val blocksInbound: Boolean
        get() = !allowsInbound
}
