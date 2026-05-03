package top.colter.dynamic.core.command

import java.util.concurrent.ConcurrentHashMap

public object CommandRegistry {
    private val handlers: MutableMap<String, CommandHandler> = ConcurrentHashMap()

    public fun register(handler: CommandHandler) {
        handlers[handler.command.lowercase()] = handler
    }

    public fun unregister(command: String): Boolean {
        return handlers.remove(command.lowercase()) != null
    }

    public fun find(command: String): CommandHandler? {
        return handlers[command.lowercase()]
    }

    public fun listCommands(): List<String> {
        return handlers.keys.sorted()
    }

    public fun clear() {
        handlers.clear()
    }
}
