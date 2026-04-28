package top.colter.dynamic.core.event

import kotlinx.coroutines.*

public object EventManger {

    public val eventMap: MutableMap<String, MutableList<Listener<Event>>> = mutableMapOf()

    public inline fun <reified E : Event> addListener(listener: Listener<Event>) {
        val e = E::class.simpleName?: throw Exception("无法获取事件类型")
        eventMap.getOrPut(e){ mutableListOf() }.add(listener)
    }

    @OptIn(DelicateCoroutinesApi::class)
    public inline fun <reified E : Event> broadcast(event: E) {
        val e = E::class.simpleName?: throw Exception("无法获取事件类型")
        eventMap[e]?.forEach {
            GlobalScope.launch {
                it.onMessage(event)
            }
        }
    }

}

public interface Listener<in E : Event> {
    public suspend fun onMessage(event: E)
}

public inline fun <reified E : Event> Listener<E>.register() {
    EventManger.addListener<E>(this as Listener<Event>)
}

public inline fun <reified E : Event> E.broadcast() {
    EventManger.broadcast<E>(this)
}
