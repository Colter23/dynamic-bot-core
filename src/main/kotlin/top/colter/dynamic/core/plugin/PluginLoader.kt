package top.colter.dynamic.core.plugin

import top.colter.dynamic.core.link.DynamicLinkResolver
import top.colter.dynamic.core.tools.loggerFor
import java.net.URLClassLoader

private val logger = loggerFor<PluginLoader>()

public class PluginLoader {

    public fun load(descriptor: PluginDescriptor, jarPath: String): LoadedPlugin {
        val classLoader = URLClassLoader(arrayOf(java.io.File(jarPath).toURI().toURL()), this::class.java.classLoader)

        try {
            val pluginClass = classLoader.loadClass(descriptor.mainClass)
            val instance = pluginClass.getDeclaredConstructor().newInstance() as? Plugin
                ?: throw IllegalArgumentException("Class ${descriptor.mainClass} does not implement Plugin")

            validatePluginCapabilities(descriptor, instance)
            return LoadedPlugin(instance, classLoader)
        } catch (e: Throwable) {
            runCatching { classLoader.close() }
                .onFailure { logger.warn(it) { "Failed to close classloader for ${descriptor.id}" } }
            throw e
        }
    }

    private fun validatePluginCapabilities(descriptor: PluginDescriptor, instance: Plugin) {
        require(descriptor.capabilities.isNotEmpty()) { "Plugin ${descriptor.id} must declare at least one capability" }

        descriptor.capabilities.forEach { capability ->
            when (capability) {
                PluginCapability.DYNAMIC_SOURCE -> require(instance is DynamicSourcePlugin) {
                    "Plugin ${descriptor.id} declares DYNAMIC_SOURCE but does not implement DynamicSourcePlugin"
                }

                PluginCapability.MESSAGE_SINK -> require(instance is MessageSinkPlugin) {
                    "Plugin ${descriptor.id} declares MESSAGE_SINK but does not implement MessageSinkPlugin"
                }

                PluginCapability.COMMAND_CONTRIBUTOR -> require(instance is CommandContributor) {
                    "Plugin ${descriptor.id} declares COMMAND_CONTRIBUTOR but does not implement CommandContributor"
                }

                PluginCapability.LINK_RESOLVER -> require(instance is DynamicLinkResolver) {
                    "Plugin ${descriptor.id} declares LINK_RESOLVER but does not implement DynamicLinkResolver"
                }
            }
        }
    }
}

public data class LoadedPlugin(
    val instance: Plugin,
    val classLoader: URLClassLoader,
)
