package top.colter.dynamic.core.data

import kotlinx.serialization.Serializable

@Serializable
@JvmInline
public value class SourceEventType(public val value: String) {
    init {
        require(value.isNotBlank()) { "source event type must not be blank" }
    }

    override fun toString(): String = value

    public companion object {
        public val DYNAMIC_CREATED: SourceEventType = of("dynamic.created")
        public val LIVE_STARTED: SourceEventType = of("live.started")
        public val LIVE_ENDED: SourceEventType = of("live.ended")

        public fun of(value: String): SourceEventType = SourceEventType(value.trim().lowercase())
    }
}
