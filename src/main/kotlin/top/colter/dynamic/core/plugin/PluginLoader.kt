package top.colter.dynamic.core.plugin

import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory
import com.fasterxml.jackson.module.kotlin.registerKotlinModule
import sun.tools.jar.resources.jar
import top.colter.dynamic.core.tools.logger
import java.io.File
import java.net.URLClassLoader
import java.util.concurrent.ConcurrentHashMap
import java.util.jar.JarFile

//public class PluginLoader{
//
//    private val plugins = ConcurrentHashMap<String, PluginInfo>()
//    private val objectMapper = ObjectMapper(YAMLFactory()).registerKotlinModule()
//
//    public fun load():Plugin{
//        val pluginFiles = scanPlugins("plugin")
//
//        // 解析插件
//        for (pluginFile in pluginFiles) {
//            val pluginClassLoader = URLClassLoader(arrayOf(pluginFile.toURI().toURL()), this.javaClass.classLoader)
//
//            val pluginJar = JarFile(pluginFile)
//
//            // 查找plugin.yml文件
//            val entry = pluginJar.getEntry("plugin.yml")
//            if (entry == null) {
//                logger.info { "未找到 ${pluginFile.name} 内的 plugin.yml 文件，忽略此jar包" }
//                continue
//            }
//
//            // 读取并解析YAML内容
//            pluginJar.getInputStream(entry).use { input ->
//                objectMapper.readValue(input, PluginDescriptor::class.java)
//            }
//
//        }
//
//        // 加载插件
//
//
//    }
//
//    public fun scanPlugins(pluginDir: String):List<File>{
//        val directory = File(pluginDir)
//        if (!directory.exists() || !directory.isDirectory) {
//            logger.info { "无插件目录：$pluginDir" }
//            return emptyList()
//        }
//
//        return directory.listFiles { file ->
//            file.extension == "jar"
//        }?.toList() ?: emptyList()
//    }
//
//}