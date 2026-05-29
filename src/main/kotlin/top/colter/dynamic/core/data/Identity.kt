package top.colter.dynamic.core.data

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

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
}

@Serializable
public data class TargetAddress(
    val platformId: PlatformId,
    val kind: TargetKind,
    val externalId: String,
    val scopeId: String? = null,
    val threadId: String? = null,
    val accountId: String? = null,
    val metadata: Map<String, JsonElement> = emptyMap(),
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
            metadata: Map<String, JsonElement> = emptyMap(),
        ): TargetAddress = TargetAddress(
            platformId = PlatformId.of(platformId),
            kind = kind,
            externalId = externalId.trim(),
            scopeId = scopeId?.trim()?.takeIf { it.isNotBlank() },
            threadId = threadId?.trim()?.takeIf { it.isNotBlank() },
            accountId = accountId?.trim()?.takeIf { it.isNotBlank() },
            metadata = metadata,
        )
    }
}

@Serializable
public data class UpdateKey(
    val platformId: PlatformId,
    val updateType: String,
    val externalId: String,
    val publisherKey: PublisherKey? = null,
) {
    init {
        require(updateType.isNotBlank()) { "update type must not be blank" }
        require(externalId.isNotBlank()) { "update external id must not be blank" }
    }

    public fun stableValue(): String {
        val publisher = publisherKey?.let { ":${it.kind}:${it.externalId}" }.orEmpty()
        return "${platformId.value}:$updateType$publisher:$externalId"
    }

    public companion object {
        public fun of(
            platformId: String,
            updateType: String,
            externalId: String,
            publisherKey: PublisherKey? = null,
        ): UpdateKey = UpdateKey(
            platformId = PlatformId.of(platformId),
            updateType = updateType.trim(),
            externalId = externalId.trim(),
            publisherKey = publisherKey,
        )
    }
}

