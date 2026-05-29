package top.colter.dynamic.core.plugin

import top.colter.dynamic.core.command.CommandHandler

public interface CommandContributor : Plugin {
    public fun commandHandlers(): Collection<CommandHandler> = emptyList()
}
