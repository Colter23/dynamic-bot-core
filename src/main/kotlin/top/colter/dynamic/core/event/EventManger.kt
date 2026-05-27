package top.colter.dynamic.core.event

import io.github.oshai.kotlinlogging.KLogger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import top.colter.dynamic.core.tools.loggerFor
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.coroutines.CoroutineContext

@PublishedApi
internal val logger: KLogger = loggerFor<EventManger>()

public object EventManger {

    public data class ListenerEntry(
        val token: ListenerToken,
        val listener: Listener<Event>,
    )

    @PublishedApi
    internal val eventMap: MutableMap<String, CopyOnWriteArrayList<ListenerEntry>> = ConcurrentHashMap()
    private val scopeLock: Any = Any()
    private var parentContext: CoroutineContext = Dispatchers.Default
    @PublishedApi
    internal var eventScope: CoroutineScope = createScope(parentContext)

    @PublishedApi
    internal inline fun <reified E : Event> eventKey(): String {
        return E::class.qualifiedName ?: E::class.java.name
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
            eventScope.cancel("Event manager shutdown")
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
                        logger.error(it) {
                            "eventType=$eventName listenerToken=${entry.token.id} action=dispatch result=failed"
                        }
                    }
            }
        }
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
public inline fun <reified E : Event> Listener<E>.register(): ListenerToken {
    return EventManger.addListener<E>(this as Listener<Event>)
}

public inline fun <reified E : Event> E.broadcast() {
    EventManger.broadcast<E>(this)
}
