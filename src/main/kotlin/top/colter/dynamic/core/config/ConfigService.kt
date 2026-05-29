package top.colter.dynamic.core.config

import com.fasterxml.jackson.databind.DeserializationFeature
import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory
import com.fasterxml.jackson.module.kotlin.registerKotlinModule
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths
import java.nio.file.StandardCopyOption
import java.util.concurrent.ConcurrentHashMap
import kotlin.io.path.inputStream
import kotlin.io.path.outputStream
import kotlin.reflect.KClass
import top.colter.dynamic.core.tools.loggerFor

private val logger = loggerFor<YamlConfigService>()

public interface ConfigService {
    public fun <T : Any> loadOrCreate(pluginId: String, clazz: KClass<T>, defaultProvider: () -> T): T
    public fun <T : Any> save(pluginId: String, config: T)
    public fun <T : Any> reload(pluginId: String, clazz: KClass<T>): T
    public fun exists(pluginId: String): Boolean
    public fun resolvePath(pluginId: String): Path
}

public class YamlConfigService(
    private val baseDir: Path = Paths.get("config"),
) : ConfigService {
    private val objectMapper: ObjectMapper = ObjectMapper(YAMLFactory())
        .registerKotlinModule()
        .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, true)

    private val lockMap: ConcurrentHashMap<String, Any> = ConcurrentHashMap()

    override fun <T : Any> loadOrCreate(pluginId: String, clazz: KClass<T>, defaultProvider: () -> T): T {
        val path = resolvePath(pluginId)
        val lock = lockMap.computeIfAbsent(pluginId) { Any() }

        synchronized(lock) {
            return try {
                if (!Files.exists(path)) {
                    val defaultConfig = defaultProvider()
                    writeAtomically(path, defaultConfig)
                    logger.info { "配置文件已创建：pluginId=$pluginId，path=${path.toAbsolutePath()}" }
                    defaultConfig
                } else {
                    path.inputStream().use { input ->
                        objectMapper.readValue(input, clazz.java)
                    }
                }
            } catch (e: Exception) {
                throw ConfigException("加载或创建配置失败：pluginId=$pluginId", path, e)
            }
        }
    }

    override fun <T : Any> save(pluginId: String, config: T) {
        val path = resolvePath(pluginId)
        val lock = lockMap.computeIfAbsent(pluginId) { Any() }

        synchronized(lock) {
            try {
                writeAtomically(path, config)
            } catch (e: Exception) {
                throw ConfigException("保存配置失败：pluginId=$pluginId", path, e)
            }
        }
    }

    override fun <T : Any> reload(pluginId: String, clazz: KClass<T>): T {
        val path = resolvePath(pluginId)
        val lock = lockMap.computeIfAbsent(pluginId) { Any() }

        synchronized(lock) {
            try {
                require(Files.exists(path)) { "配置文件不存在：pluginId=$pluginId" }
                path.inputStream().use { input ->
                    return objectMapper.readValue(input, clazz.java)
                }
            } catch (e: Exception) {
                throw ConfigException("重新加载配置失败：pluginId=$pluginId", path, e)
            }
        }
    }

    override fun exists(pluginId: String): Boolean {
        return Files.exists(resolvePath(pluginId))
    }

    override fun resolvePath(pluginId: String): Path {
        validatePluginId(pluginId)
        return baseDir.resolve("$pluginId.yml")
    }

    private fun validatePluginId(pluginId: String) {
        require(pluginId.isNotBlank()) { "pluginId 不能为空" }
        require(PLUGIN_ID_REGEX.matches(pluginId)) {
            "pluginId 包含非法字符：$pluginId"
        }
    }

    private fun <T : Any> writeAtomically(path: Path, config: T) {
        Files.createDirectories(path.parent)
        val tempPath = Files.createTempFile(path.parent, "${path.fileName}.", ".tmp")
        try {
            tempPath.outputStream().use { output ->
                objectMapper.writeValue(output, config)
            }
            runCatching {
                Files.move(
                    tempPath,
                    path,
                    StandardCopyOption.ATOMIC_MOVE,
                    StandardCopyOption.REPLACE_EXISTING,
                )
            }.getOrElse {
                Files.move(tempPath, path, StandardCopyOption.REPLACE_EXISTING)
            }
        } finally {
            Files.deleteIfExists(tempPath)
        }
    }

    private companion object {
        private val PLUGIN_ID_REGEX: Regex = Regex("^[a-zA-Z0-9._-]+$")
    }
}

public class ConfigException(
    message: String,
    public val configPath: Path,
    cause: Throwable? = null,
) : RuntimeException("$message，路径：${configPath.toAbsolutePath()}", cause)

public inline fun <reified T : Any> ConfigService.loadOrCreate(pluginId: String, noinline defaultProvider: () -> T): T {
    return loadOrCreate(pluginId, T::class, defaultProvider)
}

public inline fun <reified T : Any> ConfigService.reload(pluginId: String): T {
    return reload(pluginId, T::class)
}
