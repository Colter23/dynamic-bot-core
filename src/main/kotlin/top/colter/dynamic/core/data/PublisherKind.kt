package top.colter.dynamic.core.data

import kotlinx.serialization.Serializable

@Serializable
public enum class PublisherKind {
    USER,
    //CHANNEL,
    //TOPIC,
    //COMMUNITY,
    //COLLECTION,
    LIVE_ROOM,
    OTHER,
}

