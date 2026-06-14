package top.colter.dynamic.core.data

import kotlinx.serialization.Serializable

@Serializable
@JvmInline
public value class PlatformId(public val value: String) {
    init {
        require(value.isNotBlank()) { "平台 ID 不能为空" }
    }

    override fun toString(): String = value

    public companion object {
        public fun of(value: String): PlatformId = PlatformId(value.trim().lowercase())
    }
}
