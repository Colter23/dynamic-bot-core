package top.colter.dynamic.core.event

import top.colter.dynamic.core.data.CommandStatus
import top.colter.dynamic.core.data.CommandTarget
import top.colter.dynamic.core.data.MessageChain

public data class CommandResultEvent(
    val sourcePlugin: String,
    val target: CommandTarget,
    val chain: List<MessageChain>,
    val inReplyTo: String,
    val status: CommandStatus,
    val errorMessage: String? = null,
) : AbstractEvent(sourcePlugin)
