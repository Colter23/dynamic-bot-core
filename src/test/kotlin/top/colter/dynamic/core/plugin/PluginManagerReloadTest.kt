package top.colter.dynamic.core.plugin

import java.net.URL
import java.net.URLClassLoader
import java.util.concurrent.ConcurrentHashMap
import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PluginManagerReloadTest {

    @Test
    fun reloadPluginShouldReturnNotFoundForUnknownPlugin() {
        val manager = PluginManager(pluginDirPath = createTempDirectory("plugin-manager-reload-missing").toString())

        val result = manager.reloadPlugin("missing")

        assertFalse(result.success)
        assertFalse(result.changed)
        assertEquals("missing", result.pluginId)
        assertEquals(null, result.pluginState)
    }

    @Test
    fun unloadPluginShouldReleaseFailedPluginResources() {
        val manager = PluginManager(pluginDirPath = createTempDirectory("plugin-manager-reload-failed").toString())
        val plugin = TrackingPlugin()
        val classLoader = TrackingClassLoader()
        pluginMap(manager)["failed-plugin"] = PluginInfo(
            descriptor = PluginDescriptor(
                id = "failed-plugin",
                name = "Failed Plugin",
                version = "0.0.1",
                mainClass = TrackingPlugin::class.java.name,
                capabilities = emptySet(),
            ),
            state = PluginState.FAILED,
            instance = plugin,
            classLoader = classLoader,
            sourceJarPath = "",
        )

        assertTrue(manager.unloadPlugin("failed-plugin"))

        assertEquals(0, plugin.stopCalls)
        assertEquals(1, plugin.cleanupCalls)
        assertTrue(classLoader.closed)
    }

    @Suppress("UNCHECKED_CAST")
    private fun pluginMap(manager: PluginManager): ConcurrentHashMap<String, PluginInfo> {
        val field = PluginManager::class.java.getDeclaredField("plugins")
        field.isAccessible = true
        return field.get(manager) as ConcurrentHashMap<String, PluginInfo>
    }

    private class TrackingPlugin : Plugin {
        var stopCalls = 0
        var cleanupCalls = 0

        override fun init() {
        }

        override fun start() {
        }

        override fun stop() {
            stopCalls += 1
        }

        override fun cleanup() {
            cleanupCalls += 1
        }
    }

    private class TrackingClassLoader : URLClassLoader(emptyArray<URL>()) {
        var closed = false

        override fun close() {
            closed = true
            super.close()
        }
    }
}
