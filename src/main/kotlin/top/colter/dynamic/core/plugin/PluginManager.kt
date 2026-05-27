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
import top.colter.dynamic.core.event.CommandResultEvent
import top.colter.dynamic.core.event.EventManger
import top.colter.dynamic.core.event.Listener
import top.colter.dynamic.core.event.ListenerToken
import top.colter.dynamic.core.event.MessageEvent
import top.colter.dynamic.core.event.SubscriptionChangedEvent
import top.colter.dynamic.core.event.register
import top.colter.dynamic.core.link.DynamicLinkResolver
import top.colter.dynamic.core.tools.loggerFor
import java.io.File
import java.net.URLClassLoader
import java.util.concurrent.ConcurrentHashMap

private val logger = loggerFor<PluginManager>()

public class PluginManager(
    pluginDirPath: String = "plugins",
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
    private val sinkMaxConcurrency: Int = 4,
    private val shutdownDrainTimeoutMs: Long = 5000,
) {
    private val pluginDir: File = File(pluginDirPath)
    private val objectMapper: ObjectMapper = ObjectMapper(YAMLFactory()).registerKotlinModule()
    private val scanner: PluginScanner = PluginScanner(pluginDir, objectMapper)
    private val loader: PluginLoader = PluginLoader()
    private val sinkSemaphore: Semaphore = Semaphore(sinkMaxConcurrency)

    private val plugins = ConcurrentHashMap<String, PluginInfo>()
    private val inFlightDispatchJobs = ConcurrentHashMap.newKeySet<Job>()
    private val lifecycleLock: Any = Any()
    private val subscriptionChangedListenerToken: ListenerToken = object : Listener<SubscriptionChangedEvent> {
        override suspend fun onMessage(event: SubscriptionChangedEvent) {
            dispatchSubscriptionChangedToSources(event)
        }
    }.register<SubscriptionChangedEvent>()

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
                    result.failedPlugins[descriptor.id] = e.message ?: e::class.simpleName ?: "未知错误"
                    logger.error(e) {
                        "插件加载失败：pluginId=${descriptor.id}"
                    }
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
                logger.warn {
                    "插件启动被拒绝，需重新加载：pluginId=$pluginId"
                }
                return
            }

            if (info.state != PluginState.LOADED) {
                logger.warn {
                    "跳过插件启动：pluginId=$pluginId，状态=${info.state}"
                }
                return
            }

            runCatching {
                info.instance?.init()
                updateState(pluginId, PluginState.INITIALIZED)
                info.instance?.start()
                registerCommands(info)
                updateState(pluginId, PluginState.ACTIVE)
                logger.info {
                    "插件已启动：pluginId=$pluginId"
                }
            }.onFailure { e ->
                CommandRegistry.unregisterByOwner(pluginId)
                updateState(pluginId, PluginState.FAILED, e)
                logger.error(e) {
                    "插件启动失败：pluginId=$pluginId"
                }
            }
        }
    }

    public fun stopAllPlugins() {
        synchronized(lifecycleLock) {
            orderedPluginsForStop().forEach { info ->
                stopPlugin(info.descriptor.id)
            }
        }
    }

    public fun stopPlugin(pluginId: String) {
        synchronized(lifecycleLock) {
            val info = plugins[pluginId] ?: return

            if (info.state == PluginState.UNLOADED) {
                CommandRegistry.unregisterByOwner(pluginId)
                return
            }

            if (info.state == PluginState.STOPPED) {
                CommandRegistry.unregisterByOwner(pluginId)
                runCatching { (info.classLoader as? URLClassLoader)?.close() }
                    .onFailure { logger.warn(it) { "关闭插件类加载器失败：pluginId=$pluginId" } }
                return
            }

            runCatching {
                CommandRegistry.unregisterByOwner(pluginId)
                if (info.state != PluginState.FAILED) {
                    info.instance?.stop()
                }
                info.instance?.cleanup()
                (info.classLoader as? URLClassLoader)?.close()
                updateState(pluginId, PluginState.STOPPED)
                logger.info {
                    "插件已停止：pluginId=$pluginId"
                }
            }.onFailure { e ->
                updateState(pluginId, PluginState.FAILED, e)
                logger.error(e) {
                    "插件停止失败：pluginId=$pluginId"
                }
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
                logger.info { "插件已卸载：pluginId=$pluginId" }
            }
            return removed
        }
    }

    public fun reloadPlugin(pluginId: String): PluginReloadResult {
        synchronized(lifecycleLock) {
            if (!plugins.containsKey(pluginId)) {
                val message = "插件不存在：$pluginId"
                logger.warn { "插件重载失败，未找到插件：pluginId=$pluginId" }
                return PluginReloadResult(
                    pluginId = pluginId,
                    success = false,
                    changed = false,
                    message = message,
                    error = message,
                )
            }

            unloadPlugin(pluginId)
            val scanResult = scanner.scanForPlugins().firstOrNull { it.descriptor.id == pluginId }
            if (scanResult == null) {
                val message = "插件文件不存在：$pluginId"
                logger.warn { "插件重载失败，未找到插件文件：pluginId=$pluginId" }
                return PluginReloadResult(
                    pluginId = pluginId,
                    success = false,
                    changed = true,
                    message = message,
                    error = message,
                )
            }

            return runCatching {
                loadPlugin(scanResult)
                initAndStartPlugin(pluginId)
                val info = plugins[pluginId]
                if (info?.state == PluginState.ACTIVE) {
                    PluginReloadResult(
                        pluginId = pluginId,
                        success = true,
                        changed = true,
                        pluginState = info.state,
                        message = "插件已重载：$pluginId",
                    )
                } else {
                    val message = info?.error?.message
                        ?: "插件重载结束但状态异常：${info?.state ?: "未知"}"
                    PluginReloadResult(
                        pluginId = pluginId,
                        success = false,
                        changed = true,
                        pluginState = info?.state,
                        message = message,
                        error = message,
                    )
                }
            }.getOrElse {
                logger.error(it) { "插件重载失败：pluginId=$pluginId" }
                PluginReloadResult(
                    pluginId = pluginId,
                    success = false,
                    changed = true,
                    pluginState = plugins[pluginId]?.state,
                    message = it.message ?: it::class.simpleName ?: "插件重载失败",
                    error = it.message ?: it::class.qualifiedName ?: "插件重载失败",
                )
            }
        }
    }

    public fun dispatchMessageToSinks(event: MessageEvent) {
        if (isShuttingDown) {
            logger.debug { "关闭中跳过消息分发：messageId=${event.message.id}" }
            return
        }

        val eventId = event.message.id
        activeMessageSinkPlugins().forEach { info ->
            val sink = info.instance as? MessageSinkPlugin ?: return@forEach
            val job = scope.launch {
                if (isShuttingDown) return@launch
                sinkSemaphore.withPermit {
                    runCatching { sink.onMessage(event) }
                        .onFailure {
                            logger.error(it) {
                                "消息分发失败：pluginId=${info.descriptor.id}，messageId=$eventId"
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

    public fun dispatchCommandResultToSinks(event: CommandResultEvent) {
        if (isShuttingDown) {
            logger.debug { "关闭中跳过命令结果分发：traceId=${event.inReplyTo}" }
            return
        }

        activeMessageSinkPlugins().forEach { info ->
            val sink = info.instance as? MessageSinkPlugin ?: return@forEach
            val job = scope.launch {
                if (isShuttingDown) return@launch
                sinkSemaphore.withPermit {
                    runCatching { sink.onCommandResult(event) }
                        .onFailure {
                            logger.error(it) {
                                "命令结果分发失败：pluginId=${info.descriptor.id}，traceId=${event.inReplyTo}"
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

    public fun dispatchSubscriptionChangedToSources(event: SubscriptionChangedEvent) {
        if (isShuttingDown) {
            logger.debug {
                "关闭中跳过订阅变更分发：publisherId=${event.publisher.id}，subscriptionId=${event.subscription.id}"
            }
            return
        }

        activeDynamicSourcePlugins().forEach { info ->
            val source = info.instance as? DynamicSourcePlugin ?: return@forEach
            val job = scope.launch {
                if (isShuttingDown) return@launch
                runCatching { source.onSubscriptionChanged(event) }
                    .onFailure {
                        logger.error(it) {
                            "订阅变更分发失败：pluginId=${info.descriptor.id}，publisherId=${event.publisher.id}，subscriptionId=${event.subscription.id}"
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
        EventManger.removeListener(subscriptionChangedListenerToken)
        runBlocking {
            withTimeoutOrNull(shutdownDrainTimeoutMs) {
                while (inFlightDispatchJobs.isNotEmpty()) {
                    inFlightDispatchJobs.toList().forEach { it.join() }
                }
            } ?: logger.warn { "关闭等待分发任务超时：timeoutMs=$shutdownDrainTimeoutMs" }
        }
        scope.cancel("插件管理器关闭")
    }

    public fun getDynamicSourcePlugins(): List<PluginInfo> {
        return plugins.values.filter { PluginCapability.DYNAMIC_SOURCE in it.descriptor.capabilities }
    }

    public fun getMessageSinkPlugins(): List<PluginInfo> {
        return plugins.values.filter { PluginCapability.MESSAGE_SINK in it.descriptor.capabilities }
    }

    public fun getDynamicLinkResolvers(): List<DynamicLinkResolver> {
        return activeLinkResolverPlugins()
            .mapNotNull { it.instance as? DynamicLinkResolver }
    }

    public fun getAllPlugins(): List<PluginInfo> {
        return plugins.values.toList()
    }

    public fun findPlatformPublisherPlugin(platformId: String): PlatformPublisherPlugin? {
        return activeDynamicSourcePlugins()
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
        logger.debug {
            "插件已加载：pluginId=${descriptor.id}，api=${descriptor.apiVersion}，能力=${descriptor.capabilities}"
        }
    }

    private fun validateApiVersion(apiVersion: String) {
        val parsed = parseSemVer(apiVersion)
            ?: throw IllegalArgumentException("Invalid apiVersion=$apiVersion, expected major.minor.patch")
        require(parsed.major == 2) { "Unsupported apiVersion=$apiVersion, expected major=2" }
    }

    private fun parseSemVer(version: String): SemVer? {
        val match = Regex("^(\\d+)\\.(\\d+)\\.(\\d+)$").matchEntire(version) ?: return null
        return SemVer(
            major = match.groupValues[1].toInt(),
            minor = match.groupValues[2].toInt(),
            patch = match.groupValues[3].toInt(),
        )
    }

    private fun activeMessageSinkPlugins(): List<PluginInfo> {
        return plugins.values
            .filter { PluginCapability.MESSAGE_SINK in it.descriptor.capabilities && it.state == PluginState.ACTIVE }
            .sortedBy { it.descriptor.id }
    }

    private fun activeDynamicSourcePlugins(): List<PluginInfo> {
        return plugins.values
            .filter { PluginCapability.DYNAMIC_SOURCE in it.descriptor.capabilities && it.state == PluginState.ACTIVE }
            .sortedBy { it.descriptor.id }
    }

    private fun activeLinkResolverPlugins(): List<PluginInfo> {
        return plugins.values
            .filter { PluginCapability.LINK_RESOLVER in it.descriptor.capabilities && it.state == PluginState.ACTIVE }
            .sortedBy { it.descriptor.id }
    }

    private fun registerCommands(info: PluginInfo) {
        if (PluginCapability.COMMAND_CONTRIBUTOR !in info.descriptor.capabilities) return
        val contributor = info.instance as? CommandContributor ?: return
        contributor.commandHandlers().forEach { handler ->
            CommandRegistry.register(handler, info.descriptor.id)
        }
    }

    private fun orderedPluginsForStart(): List<PluginInfo> {
        return plugins.values.sortedWith(compareBy<PluginInfo> { startPriority(it) }.thenBy { it.descriptor.id })
    }

    private fun orderedPluginsForStop(): List<PluginInfo> {
        return plugins.values.sortedWith(compareBy<PluginInfo> { stopPriority(it) }.thenByDescending { it.descriptor.id })
    }

    private fun startPriority(info: PluginInfo): Int {
        return when {
            PluginCapability.MESSAGE_SINK in info.descriptor.capabilities -> 0
            PluginCapability.COMMAND_CONTRIBUTOR in info.descriptor.capabilities -> 10
            PluginCapability.DYNAMIC_SOURCE in info.descriptor.capabilities -> 20
            else -> 100
        }
    }

    private fun stopPriority(info: PluginInfo): Int {
        return when {
            PluginCapability.DYNAMIC_SOURCE in info.descriptor.capabilities -> 0
            PluginCapability.COMMAND_CONTRIBUTOR in info.descriptor.capabilities -> 10
            PluginCapability.MESSAGE_SINK in info.descriptor.capabilities -> 20
            else -> 100
        }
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

public data class PluginReloadResult(
    val pluginId: String,
    val success: Boolean,
    val changed: Boolean,
    val pluginState: PluginState? = null,
    val message: String,
    val error: String? = null,
)
