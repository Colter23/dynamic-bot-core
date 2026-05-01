package top.colter.dynamic.core.task

import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds

class TaskEngineTest {
    @BeforeTest
    fun setup() {
        TaskRegistry.clear()
    }

    @AfterTest
    fun cleanup(): Unit = runBlocking {
        TaskEngine.cancelAll()
        TaskRegistry.clear()
    }

    @Test
    fun oneTaskShouldRunOnce(): Unit = runBlocking {
        val counter = AtomicInteger(0)
        val latch = CountDownLatch(1)
        val task = OneTask("one") {
            counter.incrementAndGet()
            latch.countDown()
        }
        TaskRegistry.register(task)
        TaskEngine.startAll()
        assertTrue(latch.await(1, TimeUnit.SECONDS))
        delay(80)
        assertEquals(1, counter.get())
        val snapshot = TaskEngine.snapshot("one")
        assertNotNull(snapshot)
        assertEquals(TaskStatus.IDLE, snapshot.status)
    }

    @Test
    fun intervalTaskShouldContinueAfterFailure(): Unit = runBlocking {
        val counter = AtomicInteger(0)
        val latch = CountDownLatch(2)
        val task = IntervalTask("interval", intervalMillis = 50, failureBackoff = 10.milliseconds) {
            val count = counter.incrementAndGet()
            if (count == 1) error("first round failed")
            latch.countDown()
        }
        TaskRegistry.register(task)
        TaskEngine.start(task)
        assertTrue(latch.await(2, TimeUnit.SECONDS))
        val runningSnapshot = TaskEngine.snapshot("interval")
        assertNotNull(runningSnapshot)
        assertEquals(TaskStatus.RUNNING, runningSnapshot.status)
        assertTrue(runningSnapshot.lastErrorSummary == null || runningSnapshot.lastErrorSummary == "first round failed")
        TaskEngine.cancelById("interval")
        assertTrue(counter.get() >= 2)
        assertNull(TaskEngine.snapshot("interval"))
    }

    @Test
    fun startByIdAndCancelByIdShouldWork(): Unit = runBlocking {
        val latch = CountDownLatch(1)
        val task = IntervalTask("by-id", 40) { latch.countDown() }
        TaskRegistry.register(task)
        assertTrue(TaskEngine.startById("by-id"))
        assertTrue(latch.await(1, TimeUnit.SECONDS))
        assertTrue(TaskEngine.cancelById("by-id"))
        assertTrue(!TaskEngine.isRunning("by-id"))
    }

    @Test
    fun concurrentStartShouldOnlyStartOneJob(): Unit = runBlocking {
        val counter = AtomicInteger(0)
        val task = IntervalTask("concurrent", intervalMillis = 80) { counter.incrementAndGet() }
        TaskRegistry.register(task)

        coroutineScope {
            repeat(20) {
                launch { TaskEngine.startById("concurrent") }
            }
        }

        delay(120)
        TaskEngine.cancelById("concurrent")
        assertTrue(counter.get() in 1..2)
    }

    @Test
    fun unregisterAndCancelShouldRemoveFromRegistryAndRuntime(): Unit = runBlocking {
        val latch = CountDownLatch(1)
        val task = IntervalTask("lifecycle", intervalMillis = 30) { latch.countDown() }
        TaskRegistry.register(task)
        TaskEngine.startById("lifecycle")
        assertTrue(latch.await(1, TimeUnit.SECONDS))
        TaskEngine.unregisterAndCancel("lifecycle")
        assertNull(TaskRegistry.get("lifecycle"))
        assertNull(TaskEngine.snapshot("lifecycle"))
    }

    @Test
    fun shouldUseNewTaskInstanceAfterRestart(): Unit = runBlocking {
        val oldCounter = AtomicInteger(0)
        val newCounter = AtomicInteger(0)

        TaskRegistry.register(IntervalTask("replace", intervalMillis = 30) { oldCounter.incrementAndGet() })
        TaskEngine.startById("replace")
        delay(80)
        TaskEngine.cancelById("replace")
        TaskRegistry.unregister("replace")

        TaskRegistry.register(IntervalTask("replace", intervalMillis = 30) { newCounter.incrementAndGet() })
        TaskEngine.startById("replace")
        delay(80)
        TaskEngine.cancelById("replace")

        assertTrue(oldCounter.get() > 0)
        assertTrue(newCounter.get() > 0)
    }
}
