package top.colter.dynamic.core.plugin

public const val CORE_PLUGIN_API_VERSION: String = "1.0.0"

public data class PluginDescriptor(
    val id: String,
    val name: String,
    val version: String,
    val mainClass: String,
    val apiVersion: String = CORE_PLUGIN_API_VERSION,
    val description: String = "",
    val author: String = "",
    val drawAssets: List<PlatformDrawAssetDescriptor> = emptyList(),
)
