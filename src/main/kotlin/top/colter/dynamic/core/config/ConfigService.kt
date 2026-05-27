package top.colter.dynamic.core.config

import com.fasterxml.jackson.databind.DeserializationFeature
import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory
import com.fasterxml.jackson.module.kotlin.registerKotlinModule
import top.colter.dynamic.core.tools.loggerFor
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths
import java.util.concurrent.ConcurrentHashMap
import kotlin.io.path.inputStream
import kotlin.io.path.outputStream
import kotlin.reflect.KClass

private val logger = loggerFor<DefaultConfigService>()

public interface ConfigService {
    public fun <T : Any> loadOrCreate(pluginId: String, clazz: KClass<T>, defaultProvider: () -> T): T
    public fun <T : Any> save(pluginId: String, config: T, clazz: KClass<T>)
    public fun <T : Any> reload(pluginId: String, clazz: KClass<T>): T
    public fun exists(pluginId: String): Boolean
    public fun resolvePath(pluginId: String): Path
}

public object DefaultConfigService : ConfigService {
    private val objectMapper: ObjectMapper = ObjectMapper(YAMLFactory())
        .registerKotlinModule()
        .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false)

    private val lockMap: ConcurrentHashMap<String, Any> = ConcurrentHashMap()
    private val baseDir: Path = Paths.get("config")

    override fun <T : Any> loadOrCreate(pluginId: String, clazz: KClass<T>, defaultProvider: () -> T): T {
        val path = resolvePath(pluginId)
        val lock = lockMap.computeIfAbsent(pluginId) { Any() }

        synchronized(lock) {
            return try {
                if (!Files.exists(path)) {
                    Files.createDirectories(path.parent)
                    val defaultConfig = defaultProvider()
                    path.outputStream().use { output ->
                        objectMapper.writeValue(output, defaultConfig)
                    }
                    logger.info { "pluginId=$pluginId action=config_create path=${path.toAbsolutePath()}" }
                    defaultConfig
                } else {
                    path.inputStream().use { input ->
                        objectMapper.readValue(input, clazz.java)
                    }
                }
            } catch (e: Exception) {
                throw ConfigException("Failed to load or create config for pluginId=$pluginId", path, e)
            }
        }
    }

    override fun <T : Any> save(pluginId: String, config: T, clazz: KClass<T>) {
        val path = resolvePath(pluginId)
        val lock = lockMap.computeIfAbsent(pluginId) { Any() }

        synchronized(lock) {
            try {
                Files.createDirectories(path.parent)
                path.outputStream().use { output ->
                    objectMapper.writeValue(output, config)
                }
            } catch (e: Exception) {
                throw ConfigException("Failed to save config for pluginId=$pluginId", path, e)
            }
        }
    }

    override fun <T : Any> reload(pluginId: String, clazz: KClass<T>): T {
        val path = resolvePath(pluginId)
        val lock = lockMap.computeIfAbsent(pluginId) { Any() }

        synchronized(lock) {
            try {
                require(Files.exists(path)) { "Config file does not exist for pluginId=$pluginId" }
                path.inputStream().use { input ->
                    return objectMapper.readValue(input, clazz.java)
                }
            } catch (e: Exception) {
                throw ConfigException("Failed to reload config for pluginId=$pluginId", path, e)
            }
        }
    }

    override fun exists(pluginId: String): Boolean {
        val path = resolvePath(pluginId)
        return Files.exists(path)
    }

    override fun resolvePath(pluginId: String): Path {
        validatePluginId(pluginId)
        return baseDir.resolve("$pluginId.yml")
    }

    private fun validatePluginId(pluginId: String) {
        require(pluginId.isNotBlank()) { "pluginId must not be blank" }
        require(PLUGIN_ID_REGEX.matches(pluginId)) {
            "pluginId contains illegal characters: $pluginId"
        }
    }

    private val PLUGIN_ID_REGEX: Regex = Regex("^[a-zA-Z0-9._-]+$")
}

public class ConfigException(
    message: String,
    public val configPath: Path,
    cause: Throwable? = null,
) : RuntimeException("$message at ${configPath.toAbsolutePath()}", cause)

public inline fun <reified T : Any> ConfigService.loadOrCreate(pluginId: String, noinline defaultProvider: () -> T): T {
    return loadOrCreate(pluginId, T::class, defaultProvider)
}

public inline fun <reified T : Any> ConfigService.save(pluginId: String, config: T): Unit {
    save(pluginId, config, T::class)
}

public inline fun <reified T : Any> ConfigService.reload(pluginId: String): T {
    return reload(pluginId, T::class)
}
