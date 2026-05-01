package top.colter.dynamic.core.plugin

public data class PluginDescriptor(
    val id: String,
    val name: String,
    val version: String,
    val mainClass: String,
    val type: PluginType,
    val apiVersion: String = "1.1.0",
    val description: String = "",
    val author: String = "",
)

public enum class PluginType {
    PUBLISHER,
    SUBSCRIBER,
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
