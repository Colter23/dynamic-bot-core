package top.colter.dynamic.core.config

import java.nio.file.Path
import kotlin.reflect.KClass

public interface ConfigService {
    public fun <T : Any> loadOrCreate(
        pluginId: String,
        clazz: KClass<T>,
        migrations: List<ConfigMigration> = emptyList(),
        defaultProvider: () -> T,
    ): T

    public fun <T : Any> save(pluginId: String, config: T)
    public fun <T : Any> reload(
        pluginId: String,
        clazz: KClass<T>,
        migrations: List<ConfigMigration> = emptyList(),
    ): T

    public fun exists(pluginId: String): Boolean
    public fun delete(pluginId: String): Boolean
    public fun resolvePath(pluginId: String): Path
}

public interface PluginDataStore {
    public val dataDir: Path

    public fun <T : Any> loadOrCreate(
        name: String,
        clazz: KClass<T>,
        migrations: List<ConfigMigration> = emptyList(),
        defaultProvider: () -> T,
    ): T

    public fun <T : Any> save(name: String, value: T)
    public fun <T : Any> reload(
        name: String,
        clazz: KClass<T>,
        migrations: List<ConfigMigration> = emptyList(),
    ): T

    public fun exists(name: String): Boolean
    public fun delete(name: String): Boolean
    public fun resolvePath(name: String): Path
}

public data class ConfigMigration(
    public val id: String,
    public val description: String = "",
    public val action: MutableConfigDocument.() -> Unit,
) {
    init {
        require(id.isNotBlank()) { "迁移 ID 不能为空" }
    }

    public fun apply(document: MutableConfigDocument) {
        document.action()
    }
}

public interface MutableConfigDocument {
    public fun contains(path: String): Boolean
    public fun get(path: String): Any?
    public fun set(path: String, value: Any?)
    public fun remove(path: String): Boolean
    public fun move(from: String, to: String, overwrite: Boolean = false): Boolean
}

public class ConfigException(
    message: String,
    public val configPath: Path,
    cause: Throwable? = null,
) : RuntimeException("$message，路径：${configPath.toAbsolutePath()}", cause)

public inline fun <reified T : Any> ConfigService.loadOrCreate(
    pluginId: String,
    migrations: List<ConfigMigration> = emptyList(),
    noinline defaultProvider: () -> T,
): T {
    return loadOrCreate(pluginId, T::class, migrations, defaultProvider)
}

public inline fun <reified T : Any> ConfigService.reload(
    pluginId: String,
    migrations: List<ConfigMigration> = emptyList(),
): T {
    return reload(pluginId, T::class, migrations)
}

public inline fun <reified T : Any> PluginDataStore.loadOrCreate(
    name: String,
    migrations: List<ConfigMigration> = emptyList(),
    noinline defaultProvider: () -> T,
): T {
    return loadOrCreate(name, T::class, migrations, defaultProvider)
}

public inline fun <reified T : Any> PluginDataStore.reload(
    name: String,
    migrations: List<ConfigMigration> = emptyList(),
): T {
    return reload(name, T::class, migrations)
}
