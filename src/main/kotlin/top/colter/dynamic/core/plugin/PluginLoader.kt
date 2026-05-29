package top.colter.dynamic.core.plugin

import top.colter.dynamic.core.tools.loggerFor
import java.io.File
import java.net.URLClassLoader

private val logger = loggerFor<PluginLoader>()

public class PluginLoader {

    public fun load(descriptor: PluginDescriptor, jarPath: String): LoadedPlugin {
        val classLoader = URLClassLoader(arrayOf(File(jarPath).toURI().toURL()), this::class.java.classLoader)

        try {
            val pluginClass = classLoader.loadClass(descriptor.mainClass)
            val instance = pluginClass.getDeclaredConstructor().newInstance() as? Plugin
                ?: throw IllegalArgumentException("${descriptor.mainClass} does not implement Plugin")

            return LoadedPlugin(instance, classLoader)
        } catch (e: Throwable) {
            runCatching { classLoader.close() }
                .onFailure { logger.warn(it) { "Failed to close plugin classloader: pluginId=${descriptor.id}" } }
            throw e
        }
    }
}

public data class LoadedPlugin(
    val instance: Plugin,
    val classLoader: URLClassLoader,
)
