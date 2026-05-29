package top.colter.dynamic.core.event

import top.colter.dynamic.core.data.SourceUpdate
import top.colter.dynamic.core.data.Subscriber

public class SourceUpdateEvent(
    source: String,
    public val targetOverride: Subscriber? = null,
    public val label: String? = null,
    public val update: SourceUpdate,
) : AbstractEvent(source)
