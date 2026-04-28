package top.colter.dynamic.core.event

import top.colter.dynamic.core.data.Dynamic
import top.colter.dynamic.core.data.Subscriber

public class DynamicEvent(
    source: String,
    public val target: Subscriber,
    public val label: String,
    public val dynamic: Dynamic
) : AbstractEvent(source) {}