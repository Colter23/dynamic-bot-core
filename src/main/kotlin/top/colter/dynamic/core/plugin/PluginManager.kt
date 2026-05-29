package top.colter.dynamic.core.plugin

import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory
import com.fasterxml.jackson.module.kotlin.registerKotlinModule
import kotlinx.coroutines.CoroutineName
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
import top.colter.dynamic.core.config.ConfigService
import top.colter.dynamic.core.config.ConfigurablePlugin
import top.colter.dynamic.core.config.YamlConfigService
import top.colter.dynamic.core.event.CommandResultEvent
import top.colter.dynamic.core.event.EventBus
import top.colter.dynamic.core.event.Listener
import top.colter.dynamic.core.event.ListenerToken
import top.colter.dynamic.core.event.MessageEvent
import top.colter.dynamic.core.event.SubscriptionChangedEvent
import top.colter.dynamic.core.link.DynamicLinkResolver
import top.colter.dynamic.core.task.TaskScheduler
import top.colter.dynamic.core.tools.loggerFor
import java.io.File
import java.net.URLClassLoader
import java.util.concurrent.ConcurrentHashMap

private val logger = loggerFor<PluginManager>()

public class PluginManager(
    pluginDirPath: String = "plugins",
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
    private val eventBus: EventBus = EventBus(),
    private val configService: ConfigService = YamlConfigService(),
    private val commandRegistry: CommandRegistry = CommandRegistry(),
    private val sinkMaxConcurrency: Int = 4,
    private val shutdownDrainTimeoutMs: Long = 5000,
) {
    private val pluginDir: File = File(pluginDirPath)
    private val objectMapper: ObjectMapper = ObjectMapper(YAMLFactory()).registerKotlinModule()
    private val scanner: PluginScanner = PluginScanner(pluginDir, objectMapper)
    private val loader: PluginLoader = PluginLoader()
    private val sinkSemaphore: Semaphore = Semaphore(sinkMaxConcurrency)

    private val plugins = ConcurrentHashMap<String, PluginRuntime>()
    private val inFlightDispatchJobs = ConcurrentHashMap<String, MutableSet<Job>>()
    private val lifecycleLock: Any = Any()

    @Volatile
    private var subscriptionChangedListenerToken: ListenerToken? = null

    @Volatile
    private var isShuttingDown: Boolean = false

    public fun loadAllPlugins(): LoadResult {
        synchronized(lifecycleLock) {
            val result = LoadResult()
            val scanResults = scanner.scanForPlugins().sortedBy { it.descriptor.id }
            val duplicatedIds = scanResults
                .groupBy { it.descriptor.id }
                .filterValues { it.size > 1 }
                .keys

            duplicatedIds.forEach { id ->
                result.failedPlugins[id] = "Duplicated plugin id: $id"
            }

            scanResults
                .filterNot { it.descriptor.id in duplicatedIds }
                .forEach { scanResult ->
                    val descriptor = scanResult.descriptor
                    runCatching {
                        loadPlugin(scanResult)
                        result.loadedPlugins.add(descriptor.id)
                    }.onFailure { e ->
                        result.failedPlugins[descriptor.id] = e.message ?: e::class.simpleName ?: "Unknown error"
                        logger.error(e) { "Plugin load failed: pluginId=${descriptor.id}" }
                    }
                }

            return result
        }
    }

    public fun startAllPlugins() {
        synchronized(lifecycleLock) {
            ensureSubscriptionListenerRegistered()
            orderedPluginsForStart().forEach { runtime ->
                if (runtime.state == PluginState.LOADED) {
                    startPlugin(runtime.descriptor.id)
                }
            }
        }
    }

    public fun startPlugin(pluginId: String) {
        synchronized(lifecycleLock) {
            ensureSubscriptionListenerRegistered()
            val runtime = plugins[pluginId] ?: return

            if (runtime.state != PluginState.LOADED) {
                logger.warn { "Skip plugin start: pluginId=$pluginId state=${runtime.state}" }
                return
            }

            runCatching {
                runBlocking { runtime.instance.onStart() }
                registerCommands(runtime)
                runtime.state = PluginState.ACTIVE
                runtime.error = null
                logger.info { "Plugin started: pluginId=$pluginId" }
            }.onFailure { e ->
                commandRegistry.unregisterByOwner(pluginId)
                drainDispatchJobs(pluginId)
                runCatching { runBlocking { runtime.instance.onStop() } }
                    .onFailure { stopError ->
                        logger.warn(stopError) { "Plugin rollback stop failed: pluginId=$pluginId" }
                    }
                shutdownTaskScheduler(runtime)
                runtime.state = PluginState.FAILED
                runtime.error = e
                logger.error(e) { "Plugin start failed: pluginId=$pluginId" }
            }
        }
    }

    public fun stopAllPlugins() {
        synchronized(lifecycleLock) {
            orderedPluginsForStop().forEach { runtime ->
                stopPlugin(runtime.descriptor.id)
            }
        }
    }

    public fun stopPlugin(pluginId: String) {
        synchronized(lifecycleLock) {
            plugins[pluginId]?.let { stopPlugin(it) }
        }
    }

    public fun unloadPlugin(pluginId: String): Boolean {
        synchronized(lifecycleLock) {
            val runtime = plugins[pluginId] ?: return false
            stopPlugin(runtime)

            runCatching { runBlocking { runtime.instance.onUnload() } }
                .onFailure {
                    runtime.state = PluginState.FAILED
                    runtime.error = it
                    logger.warn(it) { "Plugin unload hook failed: pluginId=$pluginId" }
                }
            commandRegistry.unregisterByOwner(pluginId)
            drainDispatchJobs(pluginId)
            shutdownTaskScheduler(runtime)
            runtime.scope.cancel("Plugin unloaded: $pluginId")
            runCatching { (runtime.classLoader as? URLClassLoader)?.close() }
                .onFailure { logger.warn(it) { "Failed to close plugin classloader: pluginId=$pluginId" } }
            plugins.remove(pluginId)
            inFlightDispatchJobs.remove(pluginId)
            logger.info { "Plugin unloaded: pluginId=$pluginId" }
            return true
        }
    }

    public fun reloadPlugin(pluginId: String): PluginReloadResult {
        synchronized(lifecycleLock) {
            if (!plugins.containsKey(pluginId)) {
                val message = "Plugin not found: $pluginId"
                logger.warn { "Plugin reload failed: pluginId=$pluginId reason=not_found" }
                return PluginReloadResult(
                    pluginId = pluginId,
                    success = false,
                    changed = false,
                    message = message,
                    error = message,
                )
            }

            val scanResult = scanner.scanForPlugins().firstOrNull { it.descriptor.id == pluginId }
            if (scanResult == null) {
                val message = "Plugin file not found or descriptor invalid: $pluginId"
                logger.warn { "Plugin reload failed: pluginId=$pluginId reason=file_missing_or_invalid" }
                return PluginReloadResult(
                    pluginId = pluginId,
                    success = false,
                    changed = false,
                    message = message,
                    error = message,
                )
            }

            return runCatching {
                unloadPlugin(pluginId)
                loadPlugin(scanResult)
                startPlugin(pluginId)
                val info = plugins[pluginId]?.toInfo()
                if (info?.state == PluginState.ACTIVE) {
                    PluginReloadResult(
                        pluginId = pluginId,
                        success = true,
                        changed = true,
                        pluginState = info.state,
                        message = "Plugin reloaded: $pluginId",
                    )
                } else {
                    val message = info?.error?.message ?: "Plugin reload ended with state=${info?.state ?: "unknown"}"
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
                logger.error(it) { "Plugin reload failed: pluginId=$pluginId" }
                PluginReloadResult(
                    pluginId = pluginId,
                    success = false,
                    changed = true,
                    pluginState = plugins[pluginId]?.state,
                    message = it.message ?: it::class.simpleName ?: "Plugin reload failed",
                    error = it.message ?: it::class.qualifiedName ?: "Plugin reload failed",
                )
            }
        }
    }

    public fun dispatchMessageToSinks(event: MessageEvent) {
        if (isShuttingDown) {
            logger.debug { "Skip message dispatch during shutdown: messageId=${event.message.id}" }
            return
        }

        val eventId = event.message.id
        activeMessageSinkPlugins().forEach { runtime ->
            val sink = runtime.instance as? MessageSinkPlugin ?: return@forEach
            launchForPlugin(runtime.descriptor.id) {
                if (isShuttingDown) return@launchForPlugin
                sinkSemaphore.withPermit {
                    runCatching { sink.onMessage(event) }
                        .onFailure {
                            logger.error(it) {
                                "Message dispatch failed: pluginId=${runtime.descriptor.id} messageId=$eventId"
                            }
                        }
                }
            }
        }
    }

    public fun dispatchCommandResultToSinks(event: CommandResultEvent) {
        if (isShuttingDown) {
            logger.debug { "Skip command result dispatch during shutdown: traceId=${event.inReplyTo}" }
            return
        }

        activeMessageSinkPlugins().forEach { runtime ->
            val sink = runtime.instance as? MessageSinkPlugin ?: return@forEach
            launchForPlugin(runtime.descriptor.id) {
                if (isShuttingDown) return@launchForPlugin
                sinkSemaphore.withPermit {
                    runCatching { sink.onCommandResult(event) }
                        .onFailure {
                            logger.error(it) {
                                "Command result dispatch failed: pluginId=${runtime.descriptor.id} traceId=${event.inReplyTo}"
                            }
                        }
                }
            }
        }
    }

    public fun dispatchSubscriptionChangedToSources(event: SubscriptionChangedEvent) {
        if (isShuttingDown) {
            logger.debug {
                "Skip subscription dispatch during shutdown: publisherId=${event.publisher.id} subscriptionId=${event.subscription.id}"
            }
            return
        }

        activePublisherSourcePlugins()
            .filter { runtime ->
                val source = runtime.instance as? PublisherSourcePlugin ?: return@filter false
                source.platformId == event.publisher.platformId
            }
            .forEach { runtime ->
                val source = runtime.instance as? PublisherSourcePlugin ?: return@forEach
                launchForPlugin(runtime.descriptor.id) {
                    if (isShuttingDown) return@launchForPlugin
                    runCatching { source.onSubscriptionChanged(event) }
                        .onFailure {
                            logger.error(it) {
                                "Subscription dispatch failed: pluginId=${runtime.descriptor.id} publisherId=${event.publisher.id}"
                            }
                        }
                }
            }
    }

    public fun shutdown() {
        synchronized(lifecycleLock) {
            if (isShuttingDown) return
            isShuttingDown = true
        }
        stopAllPlugins()
        subscriptionChangedListenerToken?.let { eventBus.unsubscribe(it) }
        subscriptionChangedListenerToken = null
        drainAllDispatchJobs()
        scope.cancel("Plugin manager shutdown")
    }

    public fun getAllPlugins(): List<PluginInfo> {
        return plugins.values.map { it.toInfo() }.sortedBy { it.descriptor.id }
    }

    public fun getMessageSinkPlugins(): List<PluginHandle<MessageSinkPlugin>> {
        return activeExtensionHandles()
    }

    public fun getConfigurablePlugins(): List<PluginHandle<ConfigurablePlugin<*>>> {
        return extensionHandles(activeOnly = false)
    }

    public fun getPublisherLoginProviders(): List<PluginHandle<PublisherLoginProvider>> {
        return activeExtensionHandles()
    }

    public fun getDynamicLinkResolvers(): List<DynamicLinkResolver> {
        return activeExtensionHandles<DynamicLinkResolver>().map { it.instance }
    }

    public fun findPublisherLookupPlugin(platformId: String): PublisherLookupPlugin? {
        val normalized = top.colter.dynamic.core.data.PlatformId.of(platformId)
        return activeExtensionHandles<PublisherLookupPlugin>()
            .firstOrNull { it.instance.platformId == normalized }
            ?.instance
    }

    public fun findPublisherFollowPlugin(platformId: String): PublisherFollowPlugin? {
        val normalized = top.colter.dynamic.core.data.PlatformId.of(platformId)
        return activeExtensionHandles<PublisherFollowPlugin>()
            .firstOrNull { it.instance.platformId == normalized }
            ?.instance
    }

    public fun findPublisherLoginProvider(platformId: String): PublisherLoginProvider? {
        val normalized = top.colter.dynamic.core.data.PlatformId.of(platformId)
        return activeExtensionHandles<PublisherLoginProvider>()
            .firstOrNull { it.instance.platformId == normalized }
            ?.instance
    }

    internal fun registerPluginForTest(
        descriptor: PluginDescriptor,
        instance: Plugin,
        capabilities: Set<PluginCapability> = inferCapabilities(instance),
        state: PluginState = PluginState.LOADED,
        classLoader: ClassLoader? = null,
    ) {
        val pluginScope = createPluginScope(descriptor.id)
        plugins[descriptor.id] = PluginRuntime(
            descriptor = descriptor,
            capabilities = capabilities,
            instance = instance,
            classLoader = classLoader,
            sourceJarPath = "",
            scope = pluginScope,
            taskScheduler = TaskScheduler(pluginScope),
            state = state,
        )
    }

    private fun loadPlugin(scanResult: PluginScanner.ScanResult) {
        val descriptor = scanResult.descriptor
        validateDescriptor(descriptor)
        require(!plugins.containsKey(descriptor.id)) { "Duplicated plugin id: ${descriptor.id}" }
        validateApiVersion(descriptor.apiVersion)

        val loaded = loader.load(descriptor, scanResult.jarFile.absolutePath)
        val capabilities = inferCapabilities(loaded.instance)
        require(capabilities.isNotEmpty()) { "Plugin ${descriptor.id} does not implement any known extension interface" }

        val pluginScope = createPluginScope(descriptor.id)
        val runtime = PluginRuntime(
            descriptor = descriptor,
            capabilities = capabilities,
            instance = loaded.instance,
            classLoader = loaded.classLoader,
            sourceJarPath = scanResult.jarFile.absolutePath,
            scope = pluginScope,
            taskScheduler = TaskScheduler(pluginScope),
        )
        val context = PluginContext(
            pluginId = descriptor.id,
            descriptor = descriptor,
            eventBus = eventBus,
            configService = configService,
            scope = pluginScope,
            taskScheduler = runtime.taskScheduler,
        )

        runCatching {
            runBlocking { loaded.instance.onLoad(context) }
        }.onFailure {
            pluginScope.cancel("Plugin load failed: ${descriptor.id}")
            runCatching { loaded.classLoader.close() }
            throw it
        }

        plugins[descriptor.id] = runtime
        logger.debug {
            "Plugin loaded: pluginId=${descriptor.id} api=${descriptor.apiVersion} capabilities=$capabilities"
        }
    }

    private fun stopPlugin(runtime: PluginRuntime) {
        val pluginId = runtime.descriptor.id
        commandRegistry.unregisterByOwner(pluginId)

        if (runtime.state == PluginState.ACTIVE) {
            runtime.state = PluginState.LOADED
            drainDispatchJobs(pluginId)
            val stopped = runCatching {
                runBlocking { runtime.instance.onStop() }
                runtime.error = null
                logger.info { "Plugin stopped: pluginId=$pluginId" }
            }
            shutdownTaskScheduler(runtime)
            stopped.onFailure { e ->
                runtime.state = PluginState.FAILED
                runtime.error = e
                logger.error(e) { "Plugin stop failed: pluginId=$pluginId" }
            }
        } else {
            drainDispatchJobs(pluginId)
            shutdownTaskScheduler(runtime)
        }
    }

    private fun shutdownTaskScheduler(runtime: PluginRuntime) {
        runCatching { runBlocking { runtime.taskScheduler.shutdown() } }
            .onFailure {
                logger.warn(it) { "Plugin task scheduler shutdown failed: pluginId=${runtime.descriptor.id}" }
            }
    }

    private fun ensureSubscriptionListenerRegistered() {
        if (subscriptionChangedListenerToken != null) return
        subscriptionChangedListenerToken = object : Listener<SubscriptionChangedEvent> {
            override suspend fun onMessage(event: SubscriptionChangedEvent) {
                dispatchSubscriptionChangedToSources(event)
            }
        }.let { eventBus.subscribe(it) }
    }

    private fun validateDescriptor(descriptor: PluginDescriptor) {
        require(PLUGIN_ID_REGEX.matches(descriptor.id)) { "Invalid plugin id: ${descriptor.id}" }
        require(descriptor.mainClass.isNotBlank()) { "Plugin ${descriptor.id} mainClass cannot be blank" }
    }

    private fun validateApiVersion(apiVersion: String) {
        require(apiVersion == CORE_PLUGIN_API_VERSION) {
            "Unsupported apiVersion=$apiVersion, expected $CORE_PLUGIN_API_VERSION"
        }
    }

    private fun inferCapabilities(instance: Plugin): Set<PluginCapability> {
        return buildSet {
            if (instance is PublisherSourcePlugin) add(PluginCapability.PUBLISHER_SOURCE)
            if (instance is PublisherLookupPlugin) add(PluginCapability.PUBLISHER_LOOKUP)
            if (instance is PublisherFollowPlugin) add(PluginCapability.PUBLISHER_FOLLOW)
            if (instance is PublisherLoginProvider) add(PluginCapability.PUBLISHER_LOGIN)
            if (instance is MessageSinkPlugin) add(PluginCapability.MESSAGE_SINK)
            if (instance is CommandContributor) add(PluginCapability.COMMAND_CONTRIBUTOR)
            if (instance is DynamicLinkResolver) add(PluginCapability.LINK_RESOLVER)
            if (instance is ConfigurablePlugin<*>) add(PluginCapability.CONFIGURABLE)
        }
    }

    private fun activeMessageSinkPlugins(): List<PluginRuntime> {
        return activePluginsWith(PluginCapability.MESSAGE_SINK)
    }

    private fun activePublisherSourcePlugins(): List<PluginRuntime> {
        return activePluginsWith(PluginCapability.PUBLISHER_SOURCE)
    }

    private fun activePluginsWith(capability: PluginCapability): List<PluginRuntime> {
        return plugins.values
            .filter { capability in it.capabilities && it.state == PluginState.ACTIVE }
            .sortedBy { it.descriptor.id }
    }

    private fun registerCommands(runtime: PluginRuntime) {
        if (PluginCapability.COMMAND_CONTRIBUTOR !in runtime.capabilities) return
        val contributor = runtime.instance as? CommandContributor ?: return
        contributor.commandHandlers().forEach { handler ->
            commandRegistry.register(handler, runtime.descriptor.id)
        }
    }

    private inline fun <reified T : Any> activeExtensionHandles(): List<PluginHandle<T>> {
        return extensionHandles(activeOnly = true)
    }

    private inline fun <reified T : Any> extensionHandles(activeOnly: Boolean): List<PluginHandle<T>> {
        return plugins.values
            .filter { !activeOnly || it.state == PluginState.ACTIVE }
            .mapNotNull { runtime ->
                val instance = runtime.instance as? T ?: return@mapNotNull null
                PluginHandle(runtime.toInfo(), instance)
            }
            .sortedBy { it.info.descriptor.id }
    }

    private fun orderedPluginsForStart(): List<PluginRuntime> {
        return plugins.values.sortedWith(compareBy<PluginRuntime> { startPriority(it) }.thenBy { it.descriptor.id })
    }

    private fun orderedPluginsForStop(): List<PluginRuntime> {
        return plugins.values.sortedWith(compareBy<PluginRuntime> { stopPriority(it) }.thenByDescending { it.descriptor.id })
    }

    private fun startPriority(runtime: PluginRuntime): Int {
        return when {
            PluginCapability.MESSAGE_SINK in runtime.capabilities -> 0
            PluginCapability.COMMAND_CONTRIBUTOR in runtime.capabilities -> 10
            PluginCapability.PUBLISHER_SOURCE in runtime.capabilities -> 20
            else -> 100
        }
    }

    private fun stopPriority(runtime: PluginRuntime): Int {
        return when {
            PluginCapability.PUBLISHER_SOURCE in runtime.capabilities -> 0
            PluginCapability.COMMAND_CONTRIBUTOR in runtime.capabilities -> 10
            PluginCapability.MESSAGE_SINK in runtime.capabilities -> 20
            else -> 100
        }
    }

    private fun createPluginScope(pluginId: String): CoroutineScope {
        val parentJob = scope.coroutineContext[Job]
        val contextWithoutJob = scope.coroutineContext.minusKey(Job) + CoroutineName("plugin-$pluginId")
        val job = if (parentJob != null) SupervisorJob(parentJob) else SupervisorJob()
        return CoroutineScope(contextWithoutJob + job)
    }

    private fun launchForPlugin(pluginId: String, block: suspend CoroutineScope.() -> Unit) {
        val runtime = plugins[pluginId] ?: return
        val jobSet = inFlightDispatchJobs.computeIfAbsent(pluginId) { ConcurrentHashMap.newKeySet() }
        val job = runtime.scope.launch(block = block)
        jobSet.add(job)
        job.invokeOnCompletion {
            jobSet.remove(job)
            if (jobSet.isEmpty()) {
                inFlightDispatchJobs.remove(pluginId, jobSet)
            }
        }
    }

    private fun drainDispatchJobs(pluginId: String) {
        runBlocking {
            withTimeoutOrNull(shutdownDrainTimeoutMs) {
                while (true) {
                    val jobs = inFlightDispatchJobs[pluginId]?.toList().orEmpty()
                    if (jobs.isEmpty()) return@withTimeoutOrNull
                    jobs.forEach { it.join() }
                }
            } ?: logger.warn { "Timed out waiting for plugin dispatch jobs: pluginId=$pluginId timeoutMs=$shutdownDrainTimeoutMs" }
        }
    }

    private fun drainAllDispatchJobs() {
        runBlocking {
            withTimeoutOrNull(shutdownDrainTimeoutMs) {
                while (inFlightDispatchJobs.isNotEmpty()) {
                    inFlightDispatchJobs.values.flatMap { it.toList() }.forEach { it.join() }
                }
            } ?: logger.warn { "Timed out waiting for dispatch jobs: timeoutMs=$shutdownDrainTimeoutMs" }
        }
    }

    private class PluginRuntime(
        val descriptor: PluginDescriptor,
        val capabilities: Set<PluginCapability>,
        val instance: Plugin,
        val classLoader: ClassLoader?,
        val sourceJarPath: String,
        val loadTime: Long = System.currentTimeMillis(),
        val scope: CoroutineScope,
        val taskScheduler: TaskScheduler,
        @Volatile var state: PluginState = PluginState.LOADED,
        @Volatile var error: Throwable? = null,
    ) {
        fun toInfo(): PluginInfo = PluginInfo(
            descriptor = descriptor,
            capabilities = capabilities,
            state = state,
            sourceJarPath = sourceJarPath,
            loadTime = loadTime,
            error = error,
        )
    }

    private companion object {
        private val PLUGIN_ID_REGEX: Regex = Regex("^[a-zA-Z0-9._-]+$")
    }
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
