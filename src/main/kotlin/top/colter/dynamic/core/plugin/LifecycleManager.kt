package top.colter.dynamic.core.plugin

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

//public class LifecycleManager(
//    private val pluginManager: PluginManager,
//    private val dependencyResolver: DependencyResolver,
//    private val coroutineScope: CoroutineScope
//) {
//    private val pluginStates = ConcurrentHashMap<String, PluginState>()
//    private val stateChangeListeners = mutableListOf<(String, PluginState, PluginState) -> Unit>()
//
//    /**
//     * 初始化插件生命周期
//     */
//    public suspend fun initializePlugin(pluginId: String) {
//        val pluginInfo = pluginManager.getPlugin(pluginId)
//        if (pluginInfo == null) {
//            throw IllegalStateException("Plugin $pluginId not found")
//        }
//
//        // 检查当前状态
//        if (pluginInfo.state != PluginState.RESOLVED) {
//            throw IllegalStateException("Plugin $pluginId is not in RESOLVED state")
//        }
//
//        // 更新状态为初始化中
//        updatePluginState(pluginId, PluginState.INITIALIZING)
//
//        try {
//            // 异步初始化插件
//            withContext(Dispatchers.IO) {
//                pluginInfo.instance?.initialize()
//            }
//
//            // 更新状态为激活
//            updatePluginState(pluginId, PluginState.ACTIVE)
//            println("Plugin $pluginId initialized successfully")
//        } catch (e: Exception) {
//            // 更新状态为失败
//            updatePluginState(pluginId, PluginState.FAILED, e)
//            throw e
//        }
//    }
//
//    /**
//     * 停止插件
//     */
//    public suspend fun stopPlugin(pluginId: String) {
//        val pluginInfo = pluginManager.getPlugin(pluginId)
//        if (pluginInfo == null) {
//            throw IllegalStateException("Plugin $pluginId not found")
//        }
//
//        // 检查当前状态
//        if (pluginInfo.state != PluginState.ACTIVE) {
//            throw IllegalStateException("Plugin $pluginId is not in ACTIVE state")
//        }
//
//        // 更新状态为停止中
//        updatePluginState(pluginId, PluginState.STOPPING)
//
//        try {
//            // 异步停止插件
//            withContext(Dispatchers.IO) {
//                pluginInfo.instance?.stop()
//            }
//
//            // 更新状态为已停止
//            updatePluginState(pluginId, PluginState.STOPPED)
//            println("Plugin $pluginId stopped successfully")
//        } catch (e: Exception) {
//            // 更新状态为失败
//            updatePluginState(pluginId, PluginState.FAILED, e)
//            throw e
//        }
//    }
//
//    /**
//     * 启动所有插件（按照依赖顺序）
//     */
//    public suspend fun startAllPlugins() {
//        val plugins = pluginManager.getAllPlugins()
//        val sortedPlugins = sortPluginsByDependencies(plugins)
//
//        sortedPlugins.forEach { pluginInfo ->
//            if (pluginInfo.state == PluginState.RESOLVED) {
//                try {
//                    initializePlugin(pluginInfo.descriptor.id)
//                } catch (e: Exception) {
//                    println("Failed to initialize plugin ${pluginInfo.descriptor.id}: ${e.message}")
//                }
//            }
//        }
//    }
//
//    /**
//     * 停止所有插件（按照依赖逆序）
//     */
//    public suspend fun stopAllPlugins() {
//        val plugins = pluginManager.getAllPlugins()
//        val sortedPlugins = sortPluginsByDependencies(plugins).reversed()
//
//        sortedPlugins.forEach { pluginInfo ->
//            if (pluginInfo.state == PluginState.ACTIVE) {
//                try {
//                    stopPlugin(pluginInfo.descriptor.id)
//                } catch (e: Exception) {
//                    println("Failed to stop plugin ${pluginInfo.descriptor.id}: ${e.message}")
//                }
//            }
//        }
//    }
//
//    /**
//     * 按照依赖关系对插件进行排序
//     */
//    private fun sortPluginsByDependencies(plugins: List<PluginInfo>): List<PluginInfo> {
//        val graph = mutableMapOf<String, MutableSet<String>>()
//        val inDegree = mutableMapOf<String, Int>()
//        val pluginMap = plugins.associateBy { it.descriptor.id }
//
//        // 构建图
//        plugins.forEach { plugin ->
//            val pluginId = plugin.descriptor.id
//            graph[pluginId] = mutableSetOf()
//            inDegree[pluginId] = 0
//        }
//
//        // 添加边
//        plugins.forEach { plugin ->
//            plugin.dependencies.forEach { dependency ->
//                val dependencyId = dependency.descriptor.id
//                if (graph.containsKey(dependencyId)) {
//                    graph[dependencyId]!!.add(plugin.descriptor.id)
//                    inDegree[plugin.descriptor.id] = inDegree[plugin.descriptor.id]!! + 1
//                }
//            }
//        }
//
//        // 拓扑排序
//        val queue = ArrayDeque<String>()
//        inDegree.forEach { (node, degree) ->
//            if (degree == 0) {
//                queue.add(node)
//            }
//        }
//
//        val result = mutableListOf<PluginInfo>()
//        while (queue.isNotEmpty()) {
//            val node = queue.removeFirst()
//            pluginMap[node]?.let { result.add(it) }
//
//            graph[node]?.forEach { neighbor ->
//                inDegree[neighbor] = inDegree[neighbor]!! - 1
//                if (inDegree[neighbor] == 0) {
//                    queue.add(neighbor)
//                }
//            }
//        }
//
//        // 检查是否有循环依赖
//        if (result.size != plugins.size) {
//            throw IllegalStateException("Circular dependency detected among plugins")
//        }
//
//        return result
//    }
//
//    /**
//     * 更新插件状态
//     */
//    private fun updatePluginState(pluginId: String, newState: PluginState, error: Throwable? = null) {
//        val oldState = pluginStates[pluginId] ?: PluginState.UNLOADED
//        pluginStates[pluginId] = newState
//
//        // 更新插件信息
//        pluginManager.updatePluginState(pluginId, newState, error)
//
//        // 通知监听器
//        stateChangeListeners.forEach { listener ->
//            try {
//                listener(pluginId, oldState, newState)
//            } catch (e: Exception) {
//                println("Error in state change listener: ${e.message}")
//            }
//        }
//    }
//
//    /**
//     * 添加状态变更监听器
//     */
//    public fun addStateChangeListener(listener: (String, PluginState, PluginState) -> Unit) {
//        stateChangeListeners.add(listener)
//    }
//
//    /**
//     * 移除状态变更监听器
//     */
//    public fun removeStateChangeListener(listener: (String, PluginState, PluginState) -> Unit) {
//        stateChangeListeners.remove(listener)
//    }
//
//    /**
//     * 获取插件状态
//     */
//    public fun getPluginState(pluginId: String): PluginState {
//        return pluginStates[pluginId] ?: PluginState.UNLOADED
//    }
//}