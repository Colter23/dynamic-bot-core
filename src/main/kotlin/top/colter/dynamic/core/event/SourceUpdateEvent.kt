package top.colter.dynamic.core.event

import top.colter.dynamic.core.data.SourceUpdate
import top.colter.dynamic.core.data.Subscriber

public data class SourceUpdateEvent(
    val sourcePlugin: String,
    val update: SourceUpdate,
    val deliveryTarget: Subscriber? = null,
    val deliveryTag: String? = null,
) : Event
