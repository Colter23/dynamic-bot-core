package top.colter.dynamic.core.event

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class EventManagerTest {

    class TestEvent(val value: String) : Event

    @Test
    fun registerBroadcastAndRemoveShouldWork() = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        val eventBus = EventBus()
        eventBus.configureScope(scope)

        val received = CompletableDeferred<String>()
        val listener = object : Listener<TestEvent> {
            override suspend fun onMessage(event: TestEvent) {
                received.complete(event.value)
            }
        }

        val token = listener.register<TestEvent>(eventBus)
        TestEvent("ok").broadcast(eventBus)
        assertEquals("ok", received.await())

        assertTrue(eventBus.removeListener(token))
        assertFalse(eventBus.removeListener(token))

        scope.cancel()
        eventBus.shutdown()
    }

    @Test
    fun concurrentRegisterAndBroadcastShouldNotLoseAllEvents() = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        val eventBus = EventBus()
        eventBus.configureScope(scope)

        val count = java.util.concurrent.atomic.AtomicInteger(0)
        val jobs = (1..20).map {
            launch {
                val listener = object : Listener<TestEvent> {
                    override suspend fun onMessage(event: TestEvent) {
                        count.incrementAndGet()
                    }
                }
                listener.register<TestEvent>(eventBus)
            }
        }
        jobs.forEach { it.join() }

        TestEvent("batch").broadcast(eventBus)
        delay(200)

        assertTrue(count.get() >= 20)

        scope.cancel()
        eventBus.shutdown()
    }
}
