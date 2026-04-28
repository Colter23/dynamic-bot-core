package top.colter.dynamic.core.plugin

import org.apache.maven.artifact.versioning.DefaultArtifactVersion
import org.apache.maven.artifact.versioning.VersionRange

//public class DependencyResolver {
//    private val versionCache = mutableMapOf<String, DefaultArtifactVersion>()
//
//    /**
//     * 解析插件依赖关系
//     */
//    public fun resolveDependencies(
//        plugins: Map<String, PluginInfo>,
//        descriptors: Map<String, PluginDescriptor>
//    ): DependencyResolutionResult {
//        val resolutionResult = DependencyResolutionResult()
//        val graph = buildDependencyGraph(descriptors)
//
//        // 检查循环依赖
//        detectCycles(graph).forEach { cycle ->
//            resolutionResult.addError("Circular dependency detected: ${cycle.joinToString(" -> ")}")
//        }
//
//        // 解析依赖关系
//        descriptors.values.forEach { descriptor ->
//            try {
//                val dependencies = resolvePluginDependencies(descriptor, descriptors, plugins)
//                resolutionResult.addDependencies(descriptor.id, dependencies)
//            } catch (e: DependencyResolutionException) {
//                resolutionResult.addError("Failed to resolve dependencies for ${descriptor.id}: ${e.message}")
//            }
//        }
//
//        return resolutionResult
//    }
//
//    /**
//     * 构建依赖关系图
//     */
//    private fun buildDependencyGraph(descriptors: Map<String, PluginDescriptor>): Map<String, Set<String>> {
//        val graph = mutableMapOf<String, MutableSet<String>>()
//
//        descriptors.values.forEach { descriptor ->
//            val dependencies = mutableSetOf<String>()
//
//            // 添加必需依赖
//            descriptor.dependencies.forEach { dep ->
//                dependencies.add(dep.pluginId)
//            }
//
//            // 添加可选依赖（如果存在）
//            descriptor.optionalDependencies.forEach { dep ->
//                if (descriptors.containsKey(dep.pluginId)) {
//                    dependencies.add(dep.pluginId)
//                }
//            }
//
//            graph[descriptor.id] = dependencies
//        }
//
//        return graph
//    }
//
//    /**
//     * 检测循环依赖
//     */
//    private fun detectCycles(graph: Map<String, Set<String>>): List<List<String>> {
//        val cycles = mutableListOf<List<String>>()
//        val visited = mutableSetOf<String>()
//        val recursionStack = mutableSetOf<String>()
//
//        fun dfs(node: String, path: MutableList<String>) {
//            if (node in recursionStack) {
//                // 找到循环依赖
//                val cycleStart = path.indexOf(node)
//                if (cycleStart != -1) {
//                    cycles.add(path.subList(cycleStart, path.size) + node)
//                }
//                return
//            }
//
//            if (node in visited) return
//
//            visited.add(node)
//            recursionStack.add(node)
//            path.add(node)
//
//            graph[node]?.forEach { neighbor ->
//                dfs(neighbor, path)
//            }
//
//            path.removeAt(path.size - 1)
//            recursionStack.remove(node)
//        }
//
//        graph.keys.forEach { node ->
//            if (node !in visited) {
//                dfs(node, mutableListOf())
//            }
//        }
//
//        return cycles
//    }
//
//    /**
//     * 解析单个插件的依赖关系
//     */
//    private fun resolvePluginDependencies(
//        descriptor: PluginDescriptor,
//        allDescriptors: Map<String, PluginDescriptor>,
//        loadedPlugins: Map<String, PluginInfo>
//    ): List<PluginInfo> {
//        val dependencies = mutableListOf<PluginInfo>()
//
//        // 处理必需依赖
//        descriptor.dependencies.forEach { dep ->
//            val dependencyPlugin = resolveDependency(dep, allDescriptors, loadedPlugins)
//            dependencies.add(dependencyPlugin)
//        }
//
//        // 处理可选依赖
//        descriptor.optionalDependencies.forEach { dep ->
//            try {
//                val dependencyPlugin = resolveDependency(dep, allDescriptors, loadedPlugins)
//                dependencies.add(dependencyPlugin)
//            } catch (e: DependencyResolutionException) {
//                // 可选依赖解析失败，只记录日志不抛出异常
//                println("Optional dependency ${dep.pluginId} not available for plugin ${descriptor.id}")
//            }
//        }
//
//        return dependencies
//    }
//
//    /**
//     * 解析单个依赖
//     */
//    private fun resolveDependency(
//        dependency: PluginDependency,
//        allDescriptors: Map<String, PluginDescriptor>,
//        loadedPlugins: Map<String, PluginInfo>
//    ): PluginInfo {
//        val pluginId = dependency.pluginId
//
//        // 检查依赖插件是否存在
//        if (!allDescriptors.containsKey(pluginId)) {
//            throw DependencyResolutionException("Dependency plugin $pluginId not found")
//        }
//
//        // 检查依赖插件是否已加载
//        val pluginInfo = loadedPlugins[pluginId]
//        if (pluginInfo == null || pluginInfo.state == PluginState.FAILED) {
//            throw DependencyResolutionException("Dependency plugin $pluginId is not loaded or failed")
//        }
//
//        // 检查版本兼容性
//        val dependencyDescriptor = allDescriptors[pluginId]!!
//        if (!isVersionCompatible(dependencyDescriptor.version, dependency.versionRange)) {
//            throw DependencyResolutionException(
//                "Version ${dependencyDescriptor.version} of plugin $pluginId does not satisfy version requirement ${dependency.versionRange}"
//            )
//        }
//
//        return pluginInfo
//    }
//
//    /**
//     * 检查版本兼容性
//     */
//    private fun isVersionCompatible(version: String, versionRange: String): Boolean {
//        if (versionRange == "*") return true
//
//        try {
//            val currentVersion = DefaultArtifactVersion(version)
//            val range = VersionRange.createFromVersionSpec(versionRange)
//            return range.containsVersion(currentVersion)
//        } catch (e: Exception) {
//            println("Invalid version range format: $versionRange")
//            return false
//        }
//    }
//}
//
//public class DependencyResolutionException(message: String) : Exception(message)
//
//public data class DependencyResolutionResult(
//    val dependencies: MutableMap<String, List<PluginInfo>> = mutableMapOf(),
//    val errors: MutableList<String> = mutableListOf()
//) {
//    public fun addDependencies(pluginId: String, deps: List<PluginInfo>) {
//        dependencies[pluginId] = deps
//    }
//
//    public fun addError(error: String) {
//        errors.add(error)
//    }
//
//    public fun hasErrors(): Boolean = errors.isNotEmpty()
//}