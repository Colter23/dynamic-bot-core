package top.colter.dynamic.core.data

import kotlinx.serialization.Serializable

@Serializable
@JvmInline
public value class PlatformId(public val value: String) {
    init {
        require(value.isNotBlank()) { "platform id must not be blank" }
    }

    override fun toString(): String = value

    public companion object {
        public fun of(value: String): PlatformId = PlatformId(value.trim().lowercase())
    }
}

