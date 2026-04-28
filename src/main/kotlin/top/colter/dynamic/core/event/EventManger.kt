package top.colter.dynamic.core.event

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList

public object EventManger {

    @PublishedApi
    internal val eventMap: MutableMap<String, CopyOnWriteArrayList<Listener<Event>>> = ConcurrentHashMap()
    private val scopeLock: Any = Any()
    @PublishedApi
    internal var eventScope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    public inline fun <reified E : Event> addListener(listener: Listener<Event>) {
        val e = E::class.simpleName ?: throw Exception("Unable to get event type")
        eventMap.computeIfAbsent(e) { CopyOnWriteArrayList() }.add(listener)
    }

    public fun configureScope(scope: CoroutineScope) {
        synchronized(scopeLock) {
            eventScope.cancel("Event scope replaced")
            eventScope = scope
        }
    }

    public fun shutdown() {
        synchronized(scopeLock) {
            eventScope.cancel("Event manager shutdown")
            eventMap.clear()
        }
    }

    public inline fun <reified E : Event> broadcast(event: E) {
        val e = E::class.simpleName ?: throw Exception("Unable to get event type")
        eventMap[e]?.forEach { listener ->
            eventScope.launch {
                listener.onMessage(event)
            }
        }
    }
}

public interface Listener<in E : Event> {
    public suspend fun onMessage(event: E)
}

@Suppress("UNCHECKED_CAST")
public inline fun <reified E : Event> Listener<E>.register() {
    EventManger.addListener<E>(this as Listener<Event>)
}

public inline fun <reified E : Event> E.broadcast() {
    EventManger.broadcast<E>(this)
}
