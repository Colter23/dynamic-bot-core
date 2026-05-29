package top.colter.dynamic.core.data

import kotlinx.serialization.Serializable

@Serializable
public enum class TargetKind {
    USER,
    GROUP,
    CHANNEL,
    THREAD,
    WEBHOOK,
    OTHER,
}

