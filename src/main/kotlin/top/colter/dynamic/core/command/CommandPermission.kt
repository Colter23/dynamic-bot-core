package top.colter.dynamic.core.command

import top.colter.dynamic.core.data.CommandContext
import top.colter.dynamic.core.data.CommandRole
import top.colter.dynamic.core.data.TargetKind

public data class CommandPermissionRule(
    val commandPath: String = "*",
    val platformId: String = "*",
    val targetKind: TargetKind? = null,
    val targetId: String = "*",
    val scopeId: String = "*",
    val threadId: String = "*",
    val botAccountId: String = "*",
    val senderId: String = "*",
    val role: CommandRole = CommandRole.MANAGER,
)

public class CommandPermissionResolver(
    private val rules: List<CommandPermissionRule>,
) {
    public fun resolve(
        context: CommandContext,
        commandPath: List<String> = emptyList(),
        defaultRole: CommandRole = CommandRole.USER,
    ): CommandRole {
        return rules
            .asSequence()
            .filter { it.matches(context, commandPath) }
            .map { it.role }
            .maxByOrNull { it.level }
            ?: defaultRole
    }

    private fun CommandPermissionRule.matches(context: CommandContext, commandPath: List<String>): Boolean {
        val target = context.target
        return matchesValue(platformId, target.platformId.value, ignoreCase = true) &&
            matchesCommandPath(this.commandPath, commandPath) &&
            (targetKind == null || targetKind == target.kind) &&
            matchesValue(targetId, target.externalId) &&
            matchesNullable(scopeId, target.scopeId) &&
            matchesNullable(threadId, target.threadId) &&
            matchesNullable(botAccountId, context.botAccountId) &&
            matchesValue(senderId, context.senderId)
    }

    private fun matchesCommandPath(pattern: String, commandPath: List<String>): Boolean {
        val normalizedPattern = pattern.trim()
        if (normalizedPattern.isBlank() || normalizedPattern == "*") return true
        val normalizedPath = commandPath.joinToString(" ").trim()
        if (normalizedPath.isBlank()) return false
        if (normalizedPattern.endsWith(" *")) {
            val prefix = normalizedPattern.removeSuffix(" *").trim()
            return normalizedPath.equals(prefix, ignoreCase = true) ||
                normalizedPath.startsWith("$prefix ", ignoreCase = true)
        }
        return normalizedPattern.equals(normalizedPath, ignoreCase = true)
    }

    private fun matchesNullable(pattern: String, value: String?): Boolean {
        return matchesValue(pattern, value.orEmpty())
    }

    private fun matchesValue(pattern: String, value: String, ignoreCase: Boolean = false): Boolean {
        return pattern.isBlank() || pattern == "*" || pattern.equals(value, ignoreCase = ignoreCase)
    }
}
