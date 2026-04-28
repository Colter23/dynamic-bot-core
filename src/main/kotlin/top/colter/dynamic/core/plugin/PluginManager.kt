package top.colter.dynamic.core.plugin

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import java.net.URLClassLoader
import java.util.concurrent.ConcurrentHashMap

//public class PluginManager(
//    private val pluginDir: String = "plugins",
//    private val coroutineScope: CoroutineScope = CoroutineScope(Dispatchers.Default)
//) {
//    private val plugins = ConcurrentHashMap<String, PluginInfo>()
//    private val dependencyResolver = DependencyResolver()
//    private val lifecycleManager = LifecycleManager(this, dependencyResolver, coroutineScope)
//    private val objectMapper = ObjectMapper(YAMLFactory()).registerKotlinModule()
//    private val pluginScanner = PluginScanner(pluginDir, objectMapper)
//
//    /**
//     * 加载所有插件
//     */
//    public suspend fun loadAllPlugins(): LoadResult {
//        val result = LoadResult()
//
//        // 扫描插件目录
//        val pluginDescriptors = pluginScanner.scanForPlugins()
//
//        // 加载每个插件
//        pluginDescriptors.forEach { descriptor ->
//            try {
//                loadPlugin(descriptor)
//                result.loadedPlugins.add(descriptor.id)
//            } catch (e: Exception) {
//                result.failedPlugins[descriptor.id] = e.message ?: "Unknown error"
//            }
//        }
//
//        // 解析依赖关系
//        try {
//            val resolutionResult = dependencyResolver.resolveDependencies(
//                plugins,
//                pluginDescriptors.associateBy { it.id }
//            )
//
//            if (resolutionResult.hasErrors()) {
//                resolutionResult.errors.forEach { error ->
//                    result.dependencyErrors.add(error)
//                }
//            } else {
//                // 更新插件依赖信息
//                resolutionResult.dependencies.forEach { (pluginId, dependencies) ->
//                    updatePluginDependencies(pluginId, dependencies)
//                }
//            }
//        } catch (e: Exception) {
//            result.dependencyErrors.add("Failed to resolve dependencies: ${e.message}")
//        }
//
//        return result
//    }
//
//    /**
//     * 加载单个插件
//     */
//    private fun loadPlugin(descriptor: PluginDescriptor) {
//        // 验证描述符
//        val validationErrors = descriptor.validate()
//        if (validationErrors.isNotEmpty()) {
//            throw IllegalArgumentException("Invalid plugin descriptor: ${validationErrors.joinToString()}")
//        }
//
//        // 检查插件是否已加载
//        if (plugins.containsKey(descriptor.id)) {
//            throw IllegalStateException("Plugin ${descriptor.id} is already loaded")
//        }
//
//        // 加载插件JAR
//        val jarFile = File("$pluginDir/${descriptor.id}-${descriptor.version}.jar")
//        if (!jarFile.exists()) {
//            throw IllegalArgumentException("Plugin JAR file not found: ${jarFile.absolutePath}")
//        }
//
//        val classLoader = URLClassLoader(arrayOf(jarFile.toURI().toURL()), this.javaClass.classLoader)
//
//        // 加载插件主类
//        val pluginClass = classLoader.loadClass(descriptor.mainClass)
//        val pluginInstance = pluginClass.getDeclaredConstructor().newInstance() as Plugin
//
//        // 创建插件信息
//        val pluginInfo = PluginInfo(
//            descriptor = descriptor,
//            state = PluginState.LOADED,
//            instance = pluginInstance,
//            classLoader = classLoader,
//            loadTime = System.currentTimeMillis()
//        )
//
//        // 存储插件信息
//        plugins[descriptor.id] = pluginInfo
//        println("Loaded plugin: ${descriptor.name} v${descriptor.version}")
//    }
//
//    /**
//     * 更新插件依赖信息
//     */
//    private fun updatePluginDependencies(pluginId: String, dependencies: List<PluginInfo>) {
//        val pluginInfo = plugins[pluginId] ?: return
//
//        // 更新插件状态为已解析
//        val updatedInfo = pluginInfo.copy(
//            state = PluginState.RESOLVED,
//            dependencies = dependencies
//        )
//
//        plugins[pluginId] = updatedInfo
//
//        // 更新依赖项的依赖者信息
//        dependencies.forEach { dependency ->
//            val dependencyInfo = plugins[dependency.descriptor.id]
//            if (dependencyInfo != null) {
//                val updatedDependency = dependencyInfo.copy(
//                    dependents = dependencyInfo.dependents + updatedInfo
//                )
//                plugins[dependency.descriptor.id] = updatedDependency
//            }
//        }
//    }
//
//    /**
//     * 更新插件状态
//     */
//    public fun updatePluginState(pluginId: String, state: PluginState, error: Throwable? = null) {
//        val pluginInfo = plugins[pluginId] ?: return
//        plugins[pluginId] = pluginInfo.copy(state = state, error = error)
//    }
//
//    /**
//     * 获取插件信息
//     */
//    public fun getPlugin(pluginId: String): PluginInfo? {
//        return plugins[pluginId]
//    }
//
//    /**
//     * 获取所有插件
//     */
//    public fun getAllPlugins(): List<PluginInfo> {
//        return plugins.values.toList()
//    }
//
//    /**
//     * 卸载插件
//     */
//    public suspend fun unloadPlugin(pluginId: String) {
//        val pluginInfo = plugins[pluginId] ?: return
//
//        // 检查是否有其他插件依赖此插件
//        if (pluginInfo.dependents.isNotEmpty()) {
//            val dependentNames = pluginInfo.dependents.joinToString { it.descriptor.name }
//            throw IllegalStateException("Cannot unload plugin ${pluginInfo.descriptor.name} because it is depended on by: $dependentNames")
//        }
//
//        // 停止插件（如果正在运行）
//        if (pluginInfo.state == PluginState.ACTIVE) {
//            try {
//                lifecycleManager.stopPlugin(pluginId)
//            } catch (e: Exception) {
//                println("Failed to stop plugin $pluginId before unloading: ${e.message}")
//            }
//        }
//
//        // 清理资源
//        try {
//            pluginInfo.instance?.cleanup()
//            (pluginInfo.classLoader as? URLClassLoader)?.close()
//        } catch (e: Exception) {
//            println("Error during plugin cleanup: ${e.message}")
//        }
//
//        // 移除插件
//        plugins.remove(pluginId)
//        println("Unloaded plugin: ${pluginInfo.descriptor.name}")
//    }
//
//    /**
//     * 获取生命周期管理器
//     */
//    public fun getLifecycleManager(): LifecycleManager {
//        return lifecycleManager
//    }
//
//    /**
//     * 启动所有插件
//     */
//    public suspend fun startAllPlugins() {
//        lifecycleManager.startAllPlugins()
//    }
//
//    /**
//     * 停止所有插件
//     */
//    public suspend fun stopAllPlugins() {
//        lifecycleManager.stopAllPlugins()
//    }
//}
//
//public data class LoadResult(
//    val loadedPlugins: MutableList<String> = mutableListOf(),
//    val failedPlugins: MutableMap<String, String> = mutableMapOf(),
//    val dependencyErrors: MutableList<String> = mutableListOf()
//)