package top.colter.dynamic.core.event

import top.colter.dynamic.core.data.CommandContext

public data class CommandEvent(
    val sourcePlugin: String,
    val context: CommandContext,
    val rawText: String,
    val commandName: String,
    val args: List<String>,
    val traceId: String,
    val commandTokens: List<String> = buildList {
        if (commandName.isNotBlank()) {
            add(commandName)
        }
        addAll(args)
    },
    val matchedPath: List<String> = emptyList(),
) : AbstractEvent(sourcePlugin)
