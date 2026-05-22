package top.colter.dynamic.core.command

public data class ParsedCommand(
    val tokens: List<String>,
) {
    val commandName: String = tokens.firstOrNull().orEmpty()
    val args: List<String> = tokens.drop(1)
}

public object CommandParser {
    public fun parse(rawText: String, prefix: String): ParsedCommand? {
        val trimmed = rawText.trim()
        if (!trimmed.startsWith(prefix)) return null

        val body = trimmed.removePrefix(prefix).trim()
        if (body.isBlank()) return ParsedCommand(tokens = listOf("help"))

        val parts = body.split(Regex("\\s+")).filter { it.isNotBlank() }
        if (parts.isEmpty()) return null
        return ParsedCommand(tokens = listOf(parts.first().lowercase()) + parts.drop(1))
    }
}
