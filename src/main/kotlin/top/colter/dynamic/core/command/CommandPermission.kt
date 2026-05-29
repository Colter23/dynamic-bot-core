package top.colter.dynamic.core.command

import top.colter.dynamic.core.data.CommandContext
import top.colter.dynamic.core.data.CommandRole
import top.colter.dynamic.core.data.TargetAddress
import top.colter.dynamic.core.data.TargetKind

public data class CommandPermissionRule(
    val platformId: String = "*",
    val targetKind: TargetKind? = null,
    val targetId: String = "*",
    val scopeId: String = "*",
    val threadId: String = "*",
    val accountId: String = "*",
    val senderId: String = "*",
    val role: CommandRole = CommandRole.ADMIN,
)

public class CommandPermissionResolver(
    private val rules: List<CommandPermissionRule>,
) {
    public fun resolve(context: CommandContext): CommandRole {
        return rules
            .asSequence()
            .filter { it.matches(context.target, context.senderId) }
            .map { it.role }
            .maxByOrNull { it.level }
            ?: CommandRole.USER
    }

    private fun CommandPermissionRule.matches(target: TargetAddress, sender: String): Boolean {
        return matchesValue(platformId, target.platformId.value, ignoreCase = true) &&
            (targetKind == null || targetKind == target.kind) &&
            matchesValue(targetId, target.externalId) &&
            matchesNullable(scopeId, target.scopeId) &&
            matchesNullable(threadId, target.threadId) &&
            matchesNullable(accountId, target.accountId) &&
            matchesValue(senderId, sender)
    }

    private fun matchesNullable(pattern: String, value: String?): Boolean {
        return matchesValue(pattern, value.orEmpty())
    }

    private fun matchesValue(pattern: String, value: String, ignoreCase: Boolean = false): Boolean {
        return pattern.isBlank() || pattern == "*" || pattern.equals(value, ignoreCase = ignoreCase)
    }
}
