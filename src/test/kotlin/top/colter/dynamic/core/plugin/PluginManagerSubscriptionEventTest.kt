package top.colter.dynamic.core.plugin

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import top.colter.dynamic.core.data.EntityState
import top.colter.dynamic.core.data.LazyImage
import top.colter.dynamic.core.data.Publisher
import top.colter.dynamic.core.data.PublisherType
import top.colter.dynamic.core.data.Subscriber
import top.colter.dynamic.core.data.SubscriberType
import top.colter.dynamic.core.data.Subscription
import top.colter.dynamic.core.event.EventManger
import top.colter.dynamic.core.event.SubscriptionChangedEvent
import top.colter.dynamic.core.event.SubscriptionChangeType
import top.colter.dynamic.core.event.broadcast
import java.util.concurrent.ConcurrentHashMap
import kotlin.io.path.createTempDirectory
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

class PluginManagerSubscriptionEventTest {

    @AfterTest
    fun cleanup() {
        EventManger.shutdown()
    }

    @Test
    fun shouldDispatchSubscriptionChangesOnlyToActiveSourcePlugins() = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        EventManger.configureScope(scope)
        val manager = PluginManager(pluginDirPath = createTempDirectory("plugin-manager-events").toString(), scope = scope)
        val activeSource = FakeSourcePlugin()
        val loadedSource = FakeSourcePlugin()

        pluginMap(manager)["active-source"] = pluginInfo("active-source", PluginState.ACTIVE, activeSource)
        pluginMap(manager)["loaded-source"] = pluginInfo("loaded-source", PluginState.LOADED, loadedSource)

        val event = demoEvent()
        event.broadcast()

        assertEquals(event, withTimeout(3_000) { activeSource.events.receive() })
        assertEquals(null, withTimeoutOrNull(300) { loadedSource.events.receive() })

        manager.shutdown()
        event.broadcast()

        assertEquals(null, withTimeoutOrNull(300) { activeSource.events.receive() })
        scope.cancel()
    }

    @Suppress("UNCHECKED_CAST")
    private fun pluginMap(manager: PluginManager): ConcurrentHashMap<String, PluginInfo> {
        val field = PluginManager::class.java.getDeclaredField("plugins")
        field.isAccessible = true
        return field.get(manager) as ConcurrentHashMap<String, PluginInfo>
    }

    private fun pluginInfo(id: String, state: PluginState, plugin: Plugin): PluginInfo {
        return PluginInfo(
            descriptor = PluginDescriptor(
                id = id,
                name = id,
                version = "test",
                mainClass = plugin::class.java.name,
                capabilities = setOf(PluginCapability.DYNAMIC_SOURCE),
            ),
            state = state,
            instance = plugin,
            classLoader = null,
            sourceJarPath = "",
        )
    }

    private fun demoEvent(): SubscriptionChangedEvent {
        val publisher = Publisher(
            id = 1,
            platformId = "bilibili",
            type = PublisherType.USER,
            externalId = "123",
            name = "demo",
            state = EntityState.ACTIVE,
            face = LazyImage("https://example.com/face.png"),
            createTime = 1,
            createUser = 1,
        )
        val subscriber = Subscriber(
            id = 2,
            platformId = "onebot",
            type = SubscriberType.GROUP,
            targetId = "100",
            name = "group",
            state = EntityState.ACTIVE,
            createTime = 1,
            createUser = 1,
        )
        return SubscriptionChangedEvent(
            changeType = SubscriptionChangeType.SUBSCRIBED,
            subscription = Subscription(
                id = 3,
                subscriberId = subscriber.id,
                publisherId = publisher.id,
                createdAtEpochSeconds = 100,
            ),
            publisher = publisher,
            subscriber = subscriber,
            changedAtEpochSeconds = 100,
        )
    }

    private class FakeSourcePlugin : DynamicSourcePlugin {
        val events: Channel<SubscriptionChangedEvent> = Channel(Channel.UNLIMITED)

        override fun init() {}

        override fun start() {}

        override fun stop() {}

        override fun cleanup() {}

        override suspend fun onSubscriptionChanged(event: SubscriptionChangedEvent) {
            events.send(event)
        }
    }
}
