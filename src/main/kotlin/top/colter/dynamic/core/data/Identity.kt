package top.colter.dynamic.core.data

import kotlinx.serialization.Serializable

@Serializable
public data class PublisherKey(
    val platformId: PlatformId,
    val kind: PublisherKind,
    val externalId: String,
) {
    init {
        require(externalId.isNotBlank()) { "publisher external id must not be blank" }
    }

    public companion object {
        public fun of(
            platformId: String,
            kind: PublisherKind = PublisherKind.USER,
            externalId: String,
        ): PublisherKey = PublisherKey(
            platformId = PlatformId.of(platformId),
            kind = kind,
            externalId = externalId.trim(),
        )
    }

    public fun stableValue(): String {
        return "${platformId.value}:${kind.name}:${externalId}"
    }
}

@Serializable
public data class TargetAddress(
    val platformId: PlatformId,
    val kind: TargetKind,
    val externalId: String,
    val scopeId: String? = null,
    val threadId: String? = null,
    val accountId: String? = null,
) {
    init {
        require(externalId.isNotBlank()) { "target external id must not be blank" }
    }

    public companion object {
        public fun of(
            platformId: String,
            kind: TargetKind,
            externalId: String,
            scopeId: String? = null,
            threadId: String? = null,
            accountId: String? = null,
        ): TargetAddress = TargetAddress(
            platformId = PlatformId.of(platformId),
            kind = kind,
            externalId = externalId.trim(),
            scopeId = scopeId?.trim()?.takeIf { it.isNotBlank() },
            threadId = threadId?.trim()?.takeIf { it.isNotBlank() },
            accountId = accountId?.trim()?.takeIf { it.isNotBlank() },
        )
    }

    public fun stableValue(): String {
        // accountId is a routing preference and is intentionally excluded from target identity.
        return listOf(
            platformId.value,
            kind.name,
            externalId.trim(),
            scopeId?.trim().orEmpty(),
            threadId?.trim().orEmpty(),
        ).joinToString(separator = "\u001F")
    }
}

@Serializable
public data class UpdateKey(
    val publisherKey: PublisherKey,
    val eventType: SourceEventType,
    val externalId: String,
) {
    init {
        require(externalId.isNotBlank()) { "update external id must not be blank" }
    }

    public val platformId: PlatformId
        get() = publisherKey.platformId

    public fun stableValue(): String {
        return "${publisherKey.stableValue()}:${eventType.value}:${externalId.trim()}"
    }

    public companion object {
        public fun of(
            publisherKey: PublisherKey,
            eventType: SourceEventType,
            externalId: String,
        ): UpdateKey = UpdateKey(
            publisherKey = publisherKey,
            eventType = eventType,
            externalId = externalId.trim(),
        )
    }
}
