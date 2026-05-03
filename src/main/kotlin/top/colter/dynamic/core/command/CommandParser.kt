package top.colter.dynamic.core.command

public data class ParsedCommand(
    val commandName: String,
    val args: List<String>,
)

public object CommandParser {
    public fun parse(rawText: String, prefix: String): ParsedCommand? {
        val trimmed = rawText.trim()
        if (!trimmed.startsWith(prefix)) return null

        val body = trimmed.removePrefix(prefix).trim()
        if (body.isBlank()) return ParsedCommand(commandName = "help", args = emptyList())

        val parts = body.split(Regex("\\s+")).filter { it.isNotBlank() }
        if (parts.isEmpty()) return null
        return ParsedCommand(
            commandName = parts.first().lowercase(),
            args = parts.drop(1),
        )
    }
}
