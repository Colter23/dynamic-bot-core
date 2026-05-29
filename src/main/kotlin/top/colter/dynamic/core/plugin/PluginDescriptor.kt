package top.colter.dynamic.core.plugin

public const val CORE_PLUGIN_API_VERSION: String = "3.0.0"

public data class PluginDescriptor(
    val id: String,
    val name: String,
    val version: String,
    val mainClass: String,
    val apiVersion: String = CORE_PLUGIN_API_VERSION,
    val description: String = "",
    val author: String = "",
)

public enum class PluginCapability {
    PUBLISHER_SOURCE,
    PUBLISHER_LOOKUP,
    PUBLISHER_FOLLOW,
    PUBLISHER_LOGIN,
    MESSAGE_SINK,
    COMMAND_CONTRIBUTOR,
    LINK_RESOLVER,
    CONFIGURABLE,
}

public enum class PluginState {
    LOADED,
    ACTIVE,
    FAILED,
}

public data class PluginInfo(
    val descriptor: PluginDescriptor,
    val capabilities: Set<PluginCapability>,
    val state: PluginState,
    val sourceJarPath: String,
    val loadTime: Long = System.currentTimeMillis(),
    val error: Throwable? = null,
)

public data class PluginHandle<T : Any>(
    val info: PluginInfo,
    val instance: T,
)
