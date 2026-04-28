package top.colter.dynamic.core.plugin

import java.util.Collections.emptyList


public data class PluginDescriptor(
    val id: String,
    val name: String,
    val version: String,
    val description: String = "",
    val author: String = "",
    val mainClass: String,

)

public data class PluginDependency(
    val pluginId: String,
    val versionRange: String = "*", // 支持版本范围，如 "1.0.0", ">=1.0.0", "[1.0,2.0)"
    val optional: Boolean = false
)

// main-app/src/main/kotlin/model/PluginState.kt
public enum class PluginState {
    UNLOADED,       // 插件未加载
    LOADED,         // 插件已加载但未解析依赖
    RESOLVED,       // 依赖已解析
    INITIALIZING,   // 正在初始化
    ACTIVE,         // 插件已激活可用
    STOPPING,       // 正在停止
    STOPPED,        // 插件已停止
    FAILED,         // 插件加载或运行失败
    UNINSTALLED     // 插件已卸载
}

// main-app/src/main/kotlin/model/PluginInfo.kt
public data class PluginInfo(
    val descriptor: PluginDescriptor,
    val state: PluginState,
    val instance: Plugin?,
    val classLoader: ClassLoader?,
    val dependencies: List<PluginInfo> = emptyList(),
    val dependents: List<PluginInfo> = emptyList(),
    val loadTime: Long = 0,
    val error: Throwable? = null
)