package top.colter.dynamic.core.config

import java.nio.file.Path
import kotlin.reflect.KClass

public interface ConfigService {
    public fun <T : Any> loadOrCreate(pluginId: String, clazz: KClass<T>, defaultProvider: () -> T): T
    public fun <T : Any> save(pluginId: String, config: T)
    public fun <T : Any> reload(pluginId: String, clazz: KClass<T>): T
    public fun exists(pluginId: String): Boolean
    public fun delete(pluginId: String): Boolean
    public fun resolvePath(pluginId: String): Path
}

public interface PluginDataStore {
    public val dataDir: Path

    public fun <T : Any> loadOrCreate(name: String, clazz: KClass<T>, defaultProvider: () -> T): T
    public fun <T : Any> save(name: String, value: T)
    public fun <T : Any> reload(name: String, clazz: KClass<T>): T
    public fun exists(name: String): Boolean
    public fun delete(name: String): Boolean
    public fun resolvePath(name: String): Path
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

public inline fun <reified T : Any> PluginDataStore.loadOrCreate(name: String, noinline defaultProvider: () -> T): T {
    return loadOrCreate(name, T::class, defaultProvider)
}

public inline fun <reified T : Any> PluginDataStore.reload(name: String): T {
    return reload(name, T::class)
}
