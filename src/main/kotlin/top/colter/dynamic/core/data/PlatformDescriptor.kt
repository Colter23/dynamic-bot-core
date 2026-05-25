package top.colter.dynamic.core.data

import kotlinx.serialization.Serializable

@Serializable
public data class PlatformDescriptor(
    val id: String,
    val name: String,
    val homepage: String,
    val iconUri: String,
    val kind: PlatformKind,
)

@Serializable
public enum class PlatformKind {
    PUBLISHER,
    SUBSCRIBER,
}
