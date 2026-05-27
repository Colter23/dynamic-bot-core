package top.colter.dynamic.core.plugin

import com.fasterxml.jackson.databind.ObjectMapper
import top.colter.dynamic.core.tools.loggerFor
import java.io.File
import java.util.jar.JarFile

private val logger = loggerFor<PluginScanner>()

public class PluginScanner(
    private val pluginDir: File,
    private val objectMapper: ObjectMapper,
) {
    public data class ScanResult(
        val descriptor: PluginDescriptor,
        val jarFile: File,
    )

    public fun scanForPlugins(): List<ScanResult> {
        if (!pluginDir.exists()) {
            pluginDir.mkdirs()
            logger.info { "Plugin directory created: ${pluginDir.absolutePath}" }
            return emptyList()
        }

        if (!pluginDir.isDirectory) {
            logger.error { "Plugin path is not a directory: ${pluginDir.absolutePath}" }
            return emptyList()
        }

        return pluginDir
            .listFiles { file -> file.isFile && file.extension.equals("jar", ignoreCase = true) }
            ?.mapNotNull { jarFile ->
                runCatching { parsePluginDescriptor(jarFile) }
                    .onFailure { logger.error(it) { "Failed to parse plugin descriptor from ${jarFile.name}" } }
                    .getOrNull()
                    ?.let { ScanResult(it, jarFile) }
            }
            ?: emptyList()
    }

    private fun parsePluginDescriptor(jarFile: File): PluginDescriptor {
        JarFile(jarFile).use { jar ->
            val entry = jar.getEntry("plugin.yml")
                ?: throw IllegalArgumentException("No plugin.yml found in ${jarFile.name}")

            jar.getInputStream(entry).use { input ->
                return objectMapper.readValue(input, PluginDescriptor::class.java)
            }
        }
    }
}
