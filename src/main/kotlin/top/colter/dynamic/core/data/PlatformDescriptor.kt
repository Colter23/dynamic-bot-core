package top.colter.dynamic.core.data

import kotlinx.serialization.Serializable

@Serializable
public data class PlatformDescriptor(
    val id: PlatformId,
    val displayName: String,
    val homepageUri: String? = null,
    val icon: MediaRef? = null,
    val capabilities: Set<PlatformCapability> = emptySet(),
) {
    public companion object {
        public fun of(
            id: String,
            displayName: String,
            homepageUri: String? = null,
            iconUri: String? = null,
            capabilities: Set<PlatformCapability> = emptySet(),
        ): PlatformDescriptor = PlatformDescriptor(
            id = PlatformId.of(id),
            displayName = displayName,
            homepageUri = homepageUri,
            icon = iconUri?.let { MediaRef(uri = it, kind = MediaKind.IMAGE) },
            capabilities = capabilities,
        )
    }
}

@Serializable
public enum class PlatformCapability {
    PUBLISHER_SOURCE,
    LIVE_SOURCE,
    MESSAGE_SINK,
    COMMAND_SOURCE,
    LINK_RESOLVER,
}
