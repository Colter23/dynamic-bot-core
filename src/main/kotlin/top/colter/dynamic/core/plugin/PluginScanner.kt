package top.colter.dynamic.core.plugin

import com.fasterxml.jackson.databind.ObjectMapper
import java.io.File
import java.util.jar.JarFile

//public class PluginScanner(
//    private val pluginDir: String,
//    private val objectMapper: ObjectMapper
//) {
//    /**
//     * 扫描插件目录，查找所有插件
//     */
//    public fun scanForPlugins(): List<PluginDescriptor> {
//        val directory = File(pluginDir)
//        if (!directory.exists() || !directory.isDirectory) {
//            println("Plugin directory does not exist: $pluginDir")
//            return emptyList()
//        }
//
//        return directory.listFiles { file ->
//            file.extension == "jar"
//        }?.mapNotNull { jarFile ->
//            try {
//                parsePluginDescriptor(jarFile)
//            } catch (e: Exception) {
//                println("Failed to parse plugin descriptor from ${jarFile.name}: ${e.message}")
//                null
//            }
//        } ?: emptyList()
//    }
//
//    /**
//     * 从JAR文件中解析插件描述符
//     */
//    private fun parsePluginDescriptor(jarFile: File): PluginDescriptor {
//        JarFile(jarFile).use { jar ->
//            // 查找plugin.yml文件
//            val entry = jar.getEntry("plugin.yml") ?: throw IllegalArgumentException("No plugin.yml found in JAR")
//
//            // 读取并解析YAML内容
//            jar.getInputStream(entry).use { input ->
//                return objectMapper.readValue(input, PluginDescriptor::class.java)
//            }
//        }
//    }
//}