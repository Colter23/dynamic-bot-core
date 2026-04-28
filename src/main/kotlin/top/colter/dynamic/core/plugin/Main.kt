package top.colter.dynamic.core.plugin

import kotlinx.coroutines.runBlocking
import top.colter.dynamic.core.plugin.PluginState
import java.io.File
import java.util.jar.JarFile

//public fun main(): Unit = runBlocking {
//
//    val jar = JarFile("")
//    jar.entries()
//
//
//    println("Starting advanced plugin system...")
//
//    // 创建插件目录（如果不存在）
//    val pluginDir = File("plugins").apply { mkdirs() }
//
//    // 初始化插件管理器
//    val pluginManager = PluginManager(pluginDir.absolutePath)
//
//    // 添加状态变更监听器
//    pluginManager.getLifecycleManager().addStateChangeListener { pluginId, oldState, newState ->
//        println("Plugin $pluginId state changed: $oldState -> $newState")
//    }
//
//    // 加载所有插件
//    println("Loading plugins...")
//    val loadResult = pluginManager.loadAllPlugins()
//
//    // 输出加载结果
//    if (loadResult.loadedPlugins.isNotEmpty()) {
//        println("Loaded plugins: ${loadResult.loadedPlugins.joinToString()}")
//    }
//
//    if (loadResult.failedPlugins.isNotEmpty()) {
//        println("Failed to load plugins:")
//        loadResult.failedPlugins.forEach { (pluginId, error) ->
//            println("  $pluginId: $error")
//        }
//    }
//
//    if (loadResult.dependencyErrors.isNotEmpty()) {
//        println("Dependency errors:")
//        loadResult.dependencyErrors.forEach { error ->
//            println("  $error")
//        }
//    }
//
//    // 启动所有插件
//    println("Starting plugins...")
//    pluginManager.startAllPlugins()
//
//    // 显示插件状态
//    println("\nPlugin status:")
//    pluginManager.getAllPlugins().forEach { plugin ->
//        println(" - ${plugin.descriptor.name} (${plugin.descriptor.version}): ${plugin.state}")
//        if (plugin.dependencies.isNotEmpty()) {
//            println("   Dependencies: ${plugin.dependencies.joinToString { it.descriptor.name }}")
//        }
//    }
//
//    // 执行示例插件（如果存在）
//    val examplePlugin = pluginManager.getPlugin("example-plugin")
//    if (examplePlugin != null && examplePlugin.state == PluginState.ACTIVE) {
//        println("\nExecuting example plugin:")
//        val result = examplePlugin.instance?.execute(mapOf("input" to "test data"))
//        println("Plugin result: $result")
//    }
//
//    // 等待用户输入
//    println("\nPress Enter to stop plugins and exit...")
//    readLine()
//
//    // 停止所有插件
//    println("Stopping plugins...")
//    pluginManager.stopAllPlugins()
//
//    println("Application exiting.")
//}