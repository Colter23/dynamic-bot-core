package top.colter.dynamic.core.plugin

import top.colter.dynamic.core.tools.logger
import java.net.URLClassLoader

public class PluginLoader {

    public fun load(descriptor: PluginDescriptor, jarPath: String): LoadedPlugin {
        val classLoader = URLClassLoader(arrayOf(java.io.File(jarPath).toURI().toURL()), this::class.java.classLoader)

        try {
            val pluginClass = classLoader.loadClass(descriptor.mainClass)
            val instance = pluginClass.getDeclaredConstructor().newInstance() as? Plugin
                ?: throw IllegalArgumentException("Class ${descriptor.mainClass} does not implement Plugin")

            validatePluginType(descriptor, instance)
            return LoadedPlugin(instance, classLoader)
        } catch (e: Throwable) {
            runCatching { classLoader.close() }
                .onFailure { logger.warn(it) { "Failed to close classloader for ${descriptor.id}" } }
            throw e
        }
    }

    private fun validatePluginType(descriptor: PluginDescriptor, instance: Plugin) {
        when (descriptor.type) {
            PluginType.PUBLISHER -> require(instance is PublisherPlugin) {
                "Plugin ${descriptor.id} has type PUBLISHER but does not implement PublisherPlugin"
            }

            PluginType.SUBSCRIBER -> require(instance is SubscriberPlugin) {
                "Plugin ${descriptor.id} has type SUBSCRIBER but does not implement SubscriberPlugin"
            }
        }
    }
}

public data class LoadedPlugin(
    val instance: Plugin,
    val classLoader: URLClassLoader,
)
