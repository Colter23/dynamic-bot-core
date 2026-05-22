package top.colter.dynamic.core.plugin

import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory
import com.fasterxml.jackson.module.kotlin.registerKotlinModule
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withTimeoutOrNull
import top.colter.dynamic.core.command.CommandRegistry
import top.colter.dynamic.core.event.CommandEvent
import top.colter.dynamic.core.event.CommandResultEvent
import top.colter.dynamic.core.event.MessageEvent
import top.colter.dynamic.core.tools.logger
import java.io.File
import java.net.URLClassLoader
import java.util.concurrent.ConcurrentHashMap

public class PluginManager(
    pluginDirPath: String = "plugins",
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
    private val subscriberMaxConcurrency: Int = 4,
    private val shutdownDrainTimeoutMs: Long = 5000,
) {
    private val pluginDir: File = File(pluginDirPath)
    private val objectMapper: ObjectMapper = ObjectMapper(YAMLFactory()).registerKotlinModule()
    private val scanner = PluginScanner(pluginDir, objectMapper)
    private val loader = PluginLoader()
    private val subscriberSemaphore = Semaphore(subscriberMaxConcurrency)

    private val plugins = ConcurrentHashMap<String, PluginInfo>()
    private val inFlightDispatchJobs = ConcurrentHashMap.newKeySet<Job>()
    private val lifecycleLock: Any = Any()
    @Volatile
    private var isShuttingDown: Boolean = false

    public fun loadAllPlugins(): LoadResult {
        synchronized(lifecycleLock) {
            val result = LoadResult()
            val scanResults = scanner.scanForPlugins().sortedBy { it.descriptor.id }

            scanResults.forEach { scanResult ->
                val descriptor = scanResult.descriptor
                runCatching {
                    loadPlugin(scanResult)
                    result.loadedPlugins.add(descriptor.id)
                }.onFailure { e ->
                    result.failedPlugins[descriptor.id] = e.message ?: e::class.simpleName ?: "Unknown error"
                    logger.error(e) { "pluginId=${descriptor.id} type=${descriptor.type} state=FAILED action=load" }
                }
            }

            return result
        }
    }

    public fun initAndStartAllPlugins() {
        synchronized(lifecycleLock) {
            orderedPluginsForStart().forEach { info ->
                if (info.state == PluginState.LOADED) {
                    initAndStartPlugin(info.descriptor.id)
                }
            }
        }
    }

    public fun initAndStartPlugin(pluginId: String) {
        synchronized(lifecycleLock) {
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
                registerCommands(info)
                updateState(pluginId, PluginState.ACTIVE)
                logger.info { "pluginId=$pluginId type=${info.descriptor.type} state=ACTIVE action=start" }
            }.onFailure { e ->
                CommandRegistry.unregisterByOwner(pluginId)
                updateState(pluginId, PluginState.FAILED, e)
                logger.error(e) { "pluginId=$pluginId type=${info.descriptor.type} state=FAILED action=start" }
            }
        }
    }

    public fun stopAllPlugins() {
        synchronized(lifecycleLock) {
            // Stop publishers first, then subscribers.
            orderedPluginsForStop()
                .filter { it.descriptor.type == PluginType.PUBLISHER }
                .forEach { stopPlugin(it.descriptor.id) }

            orderedPluginsForStop()
                .filter { it.descriptor.type == PluginType.SUBSCRIBER }
                .forEach { stopPlugin(it.descriptor.id) }
        }
    }

    public fun stopPlugin(pluginId: String) {
        synchronized(lifecycleLock) {
            val info = plugins[pluginId] ?: return

            if (info.state == PluginState.STOPPED || info.state == PluginState.FAILED || info.state == PluginState.UNLOADED) {
                CommandRegistry.unregisterByOwner(pluginId)
                return
            }

            runCatching {
                CommandRegistry.unregisterByOwner(pluginId)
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
    }

    public fun unloadPlugin(pluginId: String): Boolean {
        synchronized(lifecycleLock) {
            val exists = plugins.containsKey(pluginId)
            if (!exists) return false

            stopPlugin(pluginId)
            val removed = plugins.remove(pluginId) != null
            if (removed) {
                logger.info { "pluginId=$pluginId state=UNLOADED action=unload" }
            }
            return removed
        }
    }

    public fun reloadPlugin(pluginId: String): Boolean {
        synchronized(lifecycleLock) {
            unloadPlugin(pluginId)
            val scanResult = scanner.scanForPlugins().firstOrNull { it.descriptor.id == pluginId }
            if (scanResult == null) {
                logger.warn { "pluginId=$pluginId action=reload result=not_found" }
                return false
            }

            return runCatching {
                loadPlugin(scanResult)
                initAndStartPlugin(pluginId)
                true
            }.getOrElse {
                logger.error(it) { "pluginId=$pluginId action=reload result=failed" }
                false
            }
        }
    }

    public fun dispatchMessageToSubscribers(event: MessageEvent) {
        if (isShuttingDown) {
            logger.warn { "eventId=${event.message.id} action=dispatch skipped=manager_shutting_down" }
            return
        }
        val eventId = event.message.id
        activeSubscriberPlugins().forEach { info ->
            val subscriber = info.instance as? SubscriberPlugin ?: return@forEach
            val job = scope.launch {
                if (isShuttingDown) return@launch
                subscriberSemaphore.withPermit {
                    runCatching { subscriber.onMessage(event) }
                        .onFailure {
                            logger.error(it) {
                                "pluginId=${info.descriptor.id} type=${info.descriptor.type} state=${info.state} eventId=$eventId action=dispatch"
                            }
                        }
                }
            }
            inFlightDispatchJobs.add(job)
            job.invokeOnCompletion {
                inFlightDispatchJobs.remove(job)
            }
        }
    }

    public fun dispatchCommandToSubscribers(event: CommandEvent) {
        if (isShuttingDown) {
            logger.warn { "traceId=${event.traceId} action=dispatch_command skipped=manager_shutting_down" }
            return
        }
        activeSubscriberPlugins().forEach { info ->
            val subscriber = info.instance as? SubscriberPlugin ?: return@forEach
            val job = scope.launch {
                if (isShuttingDown) return@launch
                subscriberSemaphore.withPermit {
                    runCatching { subscriber.onCommand(event) }
                        .onFailure {
                            logger.error(it) {
                                "pluginId=${info.descriptor.id} type=${info.descriptor.type} state=${info.state} traceId=${event.traceId} action=dispatch_command"
                            }
                        }
                }
            }
            inFlightDispatchJobs.add(job)
            job.invokeOnCompletion {
                inFlightDispatchJobs.remove(job)
            }
        }
    }

    public fun dispatchCommandResultToSubscribers(event: CommandResultEvent) {
        if (isShuttingDown) {
            logger.warn { "traceId=${event.inReplyTo} action=dispatch_command_result skipped=manager_shutting_down" }
            return
        }
        activeSubscriberPlugins().forEach { info ->
            val subscriber = info.instance as? SubscriberPlugin ?: return@forEach
            val job = scope.launch {
                if (isShuttingDown) return@launch
                subscriberSemaphore.withPermit {
                    runCatching { subscriber.onCommandResult(event) }
                        .onFailure {
                            logger.error(it) {
                                "pluginId=${info.descriptor.id} type=${info.descriptor.type} state=${info.state} traceId=${event.inReplyTo} action=dispatch_command_result"
                            }
                        }
                }
            }
            inFlightDispatchJobs.add(job)
            job.invokeOnCompletion {
                inFlightDispatchJobs.remove(job)
            }
        }
    }

    public fun shutdown() {
        synchronized(lifecycleLock) {
            if (isShuttingDown) return
            isShuttingDown = true
        }
        stopAllPlugins()
        runBlocking {
            withTimeoutOrNull(shutdownDrainTimeoutMs) {
                while (inFlightDispatchJobs.isNotEmpty()) {
                    inFlightDispatchJobs.toList().forEach { it.join() }
                }
            } ?: logger.warn { "action=shutdown result=dispatch_drain_timeout timeoutMs=$shutdownDrainTimeoutMs" }
        }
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

    public fun findPlatformPublisherPlugin(platformId: String): PlatformPublisherPlugin? {
        return activePublisherPlugins()
            .mapNotNull { it.instance as? PlatformPublisherPlugin }
            .firstOrNull { it.platformId.equals(platformId, ignoreCase = true) }
    }

    private fun loadPlugin(scanResult: PluginScanner.ScanResult) {
        val descriptor = scanResult.descriptor
        require(!plugins.containsKey(descriptor.id)) { "Duplicated plugin id: ${descriptor.id}" }
        validateApiVersion(descriptor.apiVersion)

        val loaded = loader.load(descriptor, scanResult.jarFile.absolutePath)
        val info = PluginInfo(
            descriptor = descriptor,
            state = PluginState.LOADED,
            instance = loaded.instance,
            classLoader = loaded.classLoader,
            sourceJarPath = scanResult.jarFile.absolutePath,
        )
        plugins[descriptor.id] = info
        logger.info {
            "pluginId=${descriptor.id} type=${descriptor.type} state=LOADED apiVersion=${descriptor.apiVersion} action=load"
        }
    }

    private fun validateApiVersion(apiVersion: String) {
        val parsed = parseSemVer(apiVersion)
            ?: throw IllegalArgumentException("Invalid apiVersion=$apiVersion, expected major.minor.patch")
        require(parsed.major == 1) { "Unsupported apiVersion=$apiVersion, expected major=1" }
    }

    private fun parseSemVer(version: String): SemVer? {
        val match = Regex("^(\\d+)\\.(\\d+)\\.(\\d+)$").matchEntire(version) ?: return null
        return SemVer(
            major = match.groupValues[1].toInt(),
            minor = match.groupValues[2].toInt(),
            patch = match.groupValues[3].toInt(),
        )
    }

    private fun activeSubscriberPlugins(): List<PluginInfo> {
        return plugins.values
            .filter { it.descriptor.type == PluginType.SUBSCRIBER && it.state == PluginState.ACTIVE }
            .sortedBy { it.descriptor.id }
    }

    private fun activePublisherPlugins(): List<PluginInfo> {
        return plugins.values
            .filter { it.descriptor.type == PluginType.PUBLISHER && it.state == PluginState.ACTIVE }
            .sortedBy { it.descriptor.id }
    }

    private fun registerCommands(info: PluginInfo) {
        val contributor = info.instance as? CommandContributor ?: return
        contributor.commandHandlers().forEach { handler ->
            CommandRegistry.register(handler, info.descriptor.id)
        }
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

    private data class SemVer(
        val major: Int,
        val minor: Int,
        val patch: Int,
    )
}

public data class LoadResult(
    val loadedPlugins: MutableList<String> = mutableListOf(),
    val failedPlugins: MutableMap<String, String> = mutableMapOf(),
)
