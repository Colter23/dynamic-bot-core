package top.colter.dynamic.core.data

public enum class CommandRole(public val level: Int) {
    NONE(-1),
    USER(0),
    MANAGER(50),
    ADMIN(100),
    ;

    public fun satisfies(requiredRole: CommandRole): Boolean {
        return level >= requiredRole.level
    }
}

public data class CommandContext(
    val target: TargetAddress,
    val senderId: String,
    val botAccountId: String? = null,
    val mentionedAccountIds: Set<String> = emptySet(),
    val senderName: String? = null,
    val senderAvatar: MediaRef? = null,
) {
    public val platform: String
        get() = target.platformId.value

    public val chatType: TargetKind
        get() = target.kind

    public val chatId: String
        get() = target.externalId

    public companion object {
        public fun of(
            platform: String,
            kind: TargetKind,
            externalId: String,
            senderId: String,
            scopeId: String? = null,
            threadId: String? = null,
            accountId: String? = null,
            botAccountId: String? = null,
            mentionedAccountIds: Set<String> = emptySet(),
            senderName: String? = null,
            senderAvatar: MediaRef? = null,
        ): CommandContext = CommandContext(
            target = TargetAddress.of(
                platformId = platform,
                kind = kind,
                externalId = externalId,
                scopeId = scopeId,
                threadId = threadId,
                accountId = accountId,
            ),
            senderId = senderId,
            senderName = senderName?.trim()?.takeIf(String::isNotBlank),
            senderAvatar = senderAvatar,
            botAccountId = botAccountId?.trim()?.takeIf { it.isNotBlank() },
            mentionedAccountIds = mentionedAccountIds.mapNotNullTo(linkedSetOf()) { it.trim().takeIf(String::isNotBlank) },
        )
    }
}

public data class CommandTarget(
    val address: TargetAddress,
    val senderId: String? = null,
) {
    public val platform: String
        get() = address.platformId.value

    public val chatType: TargetKind
        get() = address.kind

    public val chatId: String
        get() = address.externalId

    public companion object {
        public fun of(
            platform: String,
            kind: TargetKind,
            externalId: String,
            senderId: String? = null,
            scopeId: String? = null,
            threadId: String? = null,
            accountId: String? = null,
        ): CommandTarget = CommandTarget(
            address = TargetAddress.of(
                platformId = platform,
                kind = kind,
                externalId = externalId,
                scopeId = scopeId,
                threadId = threadId,
                accountId = accountId,
            ),
            senderId = senderId,
        )
    }
}

public enum class CommandStatus {
    SUCCESS,
    REJECTED,
    FAILED,
}
