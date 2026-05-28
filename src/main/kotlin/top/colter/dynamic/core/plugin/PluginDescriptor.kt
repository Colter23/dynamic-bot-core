package top.colter.dynamic.core.plugin

public data class PluginDescriptor(
    val id: String,
    val name: String,
    val version: String,
    val mainClass: String,
    val capabilities: Set<PluginCapability>,
    val apiVersion: String = "2.3.0",
    val description: String = "",
    val author: String = "",
)

public enum class PluginCapability {
    DYNAMIC_SOURCE,
    MESSAGE_SINK,
    COMMAND_CONTRIBUTOR,
    LINK_RESOLVER,
}

public enum class PluginState {
    UNLOADED,
    LOADED,
    INITIALIZED,
    ACTIVE,
    STOPPED,
    FAILED,
}

public data class PluginInfo(
    val descriptor: PluginDescriptor,
    val state: PluginState,
    val instance: Plugin?,
    val classLoader: ClassLoader?,
    val sourceJarPath: String,
    val loadTime: Long = System.currentTimeMillis(),
    val error: Throwable? = null,
)
