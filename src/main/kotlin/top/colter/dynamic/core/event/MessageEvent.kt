package top.colter.dynamic.core.event

import top.colter.dynamic.core.data.Message

public class MessageEvent(
    source: String,
    public val message: Message
) : Event {
    public val source: String = source
}
