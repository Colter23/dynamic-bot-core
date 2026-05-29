package top.colter.dynamic.core.event

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import io.github.oshai.kotlinlogging.KLogger
import top.colter.dynamic.core.tools.loggerFor
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.coroutines.CoroutineContext

@PublishedApi
internal val eventBusLogger: KLogger = loggerFor<EventBus>()

public class EventBus(
    parentContext: CoroutineContext = Dispatchers.Default,
) {
    public data class ListenerEntry(
        val token: ListenerToken,
        val listener: Listener<Event>,
    )

    @PublishedApi
    internal val eventMap: MutableMap<String, CopyOnWriteArrayList<ListenerEntry>> = ConcurrentHashMap()
    private val scopeLock: Any = Any()
    private var parentContext: CoroutineContext = parentContext
    @PublishedApi
    internal var eventScope: CoroutineScope = createScope(parentContext)

    public companion object {
        public val global: EventBus = EventBus()
    }

    public inline fun <reified E : Event> addListener(listener: Listener<Event>): ListenerToken {
        val eventName = eventKey<E>()
        val token = ListenerToken(UUID.randomUUID().toString(), eventName)
        eventMap.computeIfAbsent(eventName) { CopyOnWriteArrayList() }.add(ListenerEntry(token, listener))
        return token
    }

    public fun removeListener(token: ListenerToken): Boolean {
        val listeners = eventMap[token.eventName] ?: return false
        val removed = listeners.removeIf { it.token == token }
        if (listeners.isEmpty()) {
            eventMap.remove(token.eventName)
        }
        return removed
    }

    public fun configureScope(scope: CoroutineScope) {
        synchronized(scopeLock) {
            parentContext = scope.coroutineContext
            eventScope.cancel("Event scope replaced")
            eventScope = createScope(parentContext)
        }
    }

    public fun shutdown() {
        synchronized(scopeLock) {
            eventScope.cancel("Event bus shutdown")
            eventMap.clear()
            parentContext = Dispatchers.Default
            eventScope = createScope(parentContext)
        }
    }

    public inline fun <reified E : Event> broadcast(event: E) {
        val eventName = eventKey<E>()
        eventMap[eventName]?.forEach { entry ->
            eventScope.launch {
                runCatching { entry.listener.onMessage(event) }
                    .onFailure {
                        eventBusLogger.error(it) {
                            "Event dispatch failed: event=$eventName listener=${entry.token.id}"
                        }
                    }
            }
        }
    }

    public inline fun <reified E : Event> listenerCount(): Int {
        return eventMap[eventKey<E>()]?.size ?: 0
    }

    @PublishedApi
    internal inline fun <reified E : Event> eventKey(): String {
        return E::class.qualifiedName ?: E::class.java.name
    }

    private fun createScope(baseContext: CoroutineContext): CoroutineScope {
        val parentJob = baseContext[Job]
        val job = if (parentJob != null) SupervisorJob(parentJob) else SupervisorJob()
        return CoroutineScope(baseContext + job)
    }
}

public data class ListenerToken(
    val id: String,
    val eventName: String,
)

public interface Listener<in E : Event> {
    public suspend fun onMessage(event: E)
}

@Suppress("UNCHECKED_CAST")
public inline fun <reified E : Event> Listener<E>.register(
    eventBus: EventBus = EventBus.global,
): ListenerToken {
    return eventBus.addListener<E>(this as Listener<Event>)
}

public inline fun <reified E : Event> E.broadcast(
    eventBus: EventBus = EventBus.global,
) {
    eventBus.broadcast<E>(this)
}
