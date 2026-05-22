package top.colter.dynamic.core.command

import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicLong
import top.colter.dynamic.core.data.CommandRole
import top.colter.dynamic.core.event.CommandEvent

public object CommandRegistry {
    private data class RegisteredCommand(
        val handler: CommandHandler,
        val spec: CommandSpec,
        val order: Long,
    )

    private val registrations: MutableList<RegisteredCommand> = CopyOnWriteArrayList()
    private val sequence: AtomicLong = AtomicLong(0)

    public fun register(handler: CommandHandler) {
        register(handler, handler.spec.ownerPluginId)
    }

    public fun register(handler: CommandHandler, ownerPluginId: String) {
        val wrappedHandler = handler.withOwner(ownerPluginId)
        val spec = wrappedHandler.spec
        validateSpec(spec)
        val newPaths = normalizedPaths(spec)

        synchronized(this) {
            registrations.forEach { existing ->
                val duplicatedPath = newPaths.firstOrNull { candidate ->
                    normalizedPaths(existing.spec).any { it == candidate }
                }
                require(duplicatedPath == null) {
                    "Duplicated command path: ${duplicatedPath?.joinToString(" ")}"
                }
            }
            registrations += RegisteredCommand(
                handler = wrappedHandler,
                spec = spec,
                order = sequence.incrementAndGet(),
            )
        }
    }

    public fun unregisterByOwner(ownerPluginId: String): Int {
        val removed = registrations.count { it.spec.ownerPluginId == ownerPluginId }
        registrations.removeIf { it.spec.ownerPluginId == ownerPluginId }
        return removed
    }

    public fun match(tokens: List<String>): CommandMatch? {
        if (tokens.isEmpty()) return null
        val loweredTokens = tokens.map { it.lowercase() }
        val orderedRegistrations = registrations.sortedBy { it.order }

        var bestMatch: CommandMatch? = null
        var bestLength = -1
        var bestAlias = true

        orderedRegistrations.forEach { registration ->
            val candidates = listOf(registration.spec.path to false) + registration.spec.aliases.map { it to true }
            candidates.forEach { (candidatePath, alias) ->
                val normalizedPath = normalizePath(candidatePath)
                if (loweredTokens.size < normalizedPath.size) return@forEach
                if (loweredTokens.take(normalizedPath.size) != normalizedPath) return@forEach

                if (normalizedPath.size > bestLength || (normalizedPath.size == bestLength && bestAlias && !alias)) {
                    bestMatch = CommandMatch(
                        spec = registration.spec,
                        handler = registration.handler,
                        matchedPath = candidatePath,
                        args = tokens.drop(normalizedPath.size),
                    )
                    bestLength = normalizedPath.size
                    bestAlias = alias
                }
            }
        }

        return bestMatch
    }

    public fun visibleCommandsFor(role: CommandRole): List<CommandSpec> {
        return listCommands().filter { role.satisfies(it.requiredRole) }
    }

    public fun listCommands(): List<CommandSpec> {
        return registrations
            .map { it.spec }
            .distinctBy { "${it.ownerPluginId}:${normalizePath(it.path).joinToString(" ")}" }
            .sortedBy { normalizePath(it.path).joinToString(" ") }
    }

    public fun clear() {
        registrations.clear()
        sequence.set(0)
    }

    private fun validateSpec(spec: CommandSpec) {
        require(spec.ownerPluginId.isNotBlank()) { "Command ownerPluginId cannot be blank" }
        require(spec.path.isNotEmpty()) { "Command path cannot be empty" }
        require(spec.path.all { it.isNotBlank() }) { "Command path cannot contain blank segments" }
        require(spec.aliases.all { alias -> alias.isNotEmpty() && alias.all { it.isNotBlank() } }) {
            "Command aliases cannot contain blank segments"
        }
    }

    private fun normalizedPaths(spec: CommandSpec): List<List<String>> {
        return (listOf(spec.path) + spec.aliases).map(::normalizePath)
    }

    private fun normalizePath(path: List<String>): List<String> {
        return path.map { it.lowercase() }
    }

    private fun CommandHandler.withOwner(ownerPluginId: String): CommandHandler {
        if (spec.ownerPluginId == ownerPluginId) return this
        val delegate = this
        return object : CommandHandler {
            override val spec: CommandSpec = delegate.spec.copy(ownerPluginId = ownerPluginId)

            override suspend fun handle(event: CommandEvent): CommandExecutionResult {
                return delegate.handle(event)
            }
        }
    }
}
