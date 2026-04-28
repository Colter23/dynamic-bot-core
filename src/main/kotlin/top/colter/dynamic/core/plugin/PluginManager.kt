package top.colter.dynamic.core.plugin

import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory
import com.fasterxml.jackson.module.kotlin.registerKotlinModule
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import top.colter.dynamic.core.event.MessageEvent
import top.colter.dynamic.core.tools.logger
import java.io.File
import java.net.URLClassLoader
import java.util.concurrent.ConcurrentHashMap

public class PluginManager(
    pluginDirPath: String = "plugins",
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
    private val subscriberMaxConcurrency: Int = 4,
) {
    private val pluginDir: File = File(pluginDirPath)
    private val objectMapper: ObjectMapper = ObjectMapper(YAMLFactory()).registerKotlinModule()
    private val scanner = PluginScanner(pluginDir, objectMapper)
    private val loader = PluginLoader()
    private val subscriberSemaphore = Semaphore(subscriberMaxConcurrency)

    private val plugins = ConcurrentHashMap<String, PluginInfo>()

    public fun loadAllPlugins(): LoadResult {
        val result = LoadResult()
        val scanResults = scanner.scanForPlugins().sortedBy { it.descriptor.id }

        scanResults.forEach { scanResult ->
            val descriptor = scanResult.descriptor
            runCatching {
                require(!plugins.containsKey(descriptor.id)) { "Duplicated plugin id: ${descriptor.id}" }
                require(descriptor.apiVersion.startsWith("1.")) {
                    "Unsupported apiVersion=${descriptor.apiVersion}, expected 1.x"
                }

                val loaded = loader.load(descriptor, scanResult.jarFile.absolutePath)
                val info = PluginInfo(
                    descriptor = descriptor,
                    state = PluginState.LOADED,
                    instance = loaded.instance,
                    classLoader = loaded.classLoader,
                    sourceJarPath = scanResult.jarFile.absolutePath,
                )
                plugins[descriptor.id] = info
                result.loadedPlugins.add(descriptor.id)
                logger.info { "pluginId=${descriptor.id} type=${descriptor.type} state=LOADED apiVersion=${descriptor.apiVersion}" }
            }.onFailure { e ->
                result.failedPlugins[descriptor.id] = e.message ?: e::class.simpleName ?: "Unknown error"
                logger.error(e) { "pluginId=${descriptor.id} type=${descriptor.type} state=FAILED action=load" }
            }
        }

        return result
    }

    public fun initAndStartAllPlugins() {
        orderedPluginsForStart().forEach { info ->
            if (info.state == PluginState.LOADED) {
                initAndStartPlugin(info.descriptor.id)
            }
        }
    }

    public fun initAndStartPlugin(pluginId: String) {
        val info = plugins[pluginId] ?: return

        if (info.state == PluginState.STOPPED) {
            logger.warn { "pluginId=$pluginId type=${info.descriptor.type} state=STOPPED action=start denied=reload_required" }
            return
        }

        if (info.state != PluginState.LOADED) {
            logger.warn { "pluginId=$pluginId type=${info.descriptor.type} state=${info.state} action=start skipped" }
            return
        }

        runCatching {
            info.instance?.init()
            updateState(pluginId, PluginState.INITIALIZED)
            info.instance?.start()
            updateState(pluginId, PluginState.ACTIVE)
            logger.info { "pluginId=$pluginId type=${info.descriptor.type} state=ACTIVE action=start" }
        }.onFailure { e ->
            updateState(pluginId, PluginState.FAILED, e)
            logger.error(e) { "pluginId=$pluginId type=${info.descriptor.type} state=FAILED action=start" }
        }
    }

    public fun stopAllPlugins() {
        // Stop publishers first, then subscribers.
        orderedPluginsForStop()
            .filter { it.descriptor.type == PluginType.PUBLISHER }
            .forEach { stopPlugin(it.descriptor.id) }

        orderedPluginsForStop()
            .filter { it.descriptor.type == PluginType.SUBSCRIBER }
            .forEach { stopPlugin(it.descriptor.id) }
    }

    public fun stopPlugin(pluginId: String) {
        val info = plugins[pluginId] ?: return

        if (info.state == PluginState.STOPPED || info.state == PluginState.FAILED || info.state == PluginState.UNLOADED) {
            return
        }

        runCatching {
            info.instance?.stop()
            info.instance?.cleanup()
            (info.classLoader as? URLClassLoader)?.close()
            updateState(pluginId, PluginState.STOPPED)
            logger.info { "pluginId=$pluginId type=${info.descriptor.type} state=STOPPED action=stop" }
        }.onFailure { e ->
            updateState(pluginId, PluginState.FAILED, e)
            logger.error(e) { "pluginId=$pluginId type=${info.descriptor.type} state=FAILED action=stop" }
        }
    }

    public fun dispatchMessageToSubscribers(event: MessageEvent) {
        val eventId = event.message.did
        activeSubscriberPlugins().forEach { info ->
            val subscriber = info.instance as? SubscriberPlugin ?: return@forEach
            scope.launch {
                subscriberSemaphore.withPermit {
                    runCatching { subscriber.onMessage(event) }
                        .onFailure {
                            logger.error(it) {
                                "pluginId=${info.descriptor.id} type=${info.descriptor.type} state=${info.state} eventId=$eventId action=dispatch"
                            }
                        }
                }
            }
        }
    }

    public fun shutdown() {
        stopAllPlugins()
        scope.cancel("Plugin manager shutdown")
    }

    public fun getPublisherPlugins(): List<PluginInfo> {
        return plugins.values.filter { it.descriptor.type == PluginType.PUBLISHER }
    }

    public fun getSubscriberPlugins(): List<PluginInfo> {
        return plugins.values.filter { it.descriptor.type == PluginType.SUBSCRIBER }
    }

    public fun getAllPlugins(): List<PluginInfo> {
        return plugins.values.toList()
    }

    private fun activeSubscriberPlugins(): List<PluginInfo> {
        return plugins.values
            .filter { it.descriptor.type == PluginType.SUBSCRIBER && it.state == PluginState.ACTIVE }
            .sortedBy { it.descriptor.id }
    }

    private fun orderedPluginsForStart(): List<PluginInfo> {
        return plugins.values.sortedWith(compareBy<PluginInfo> { it.descriptor.type.name }.thenBy { it.descriptor.id })
    }

    private fun orderedPluginsForStop(): List<PluginInfo> {
        return plugins.values.sortedByDescending { it.descriptor.id }
    }

    private fun updateState(pluginId: String, state: PluginState, error: Throwable? = null) {
        val current = plugins[pluginId] ?: return
        plugins[pluginId] = current.copy(state = state, error = error)
    }
}

public data class LoadResult(
    val loadedPlugins: MutableList<String> = mutableListOf(),
    val failedPlugins: MutableMap<String, String> = mutableMapOf(),
)
