package top.colter.dynamic.core.task

import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TaskRegistryTest {
    @BeforeTest
    fun setup() {
        TaskRegistry.clear()
    }

    @Test
    fun registerAndGet() {
        val task = OneTask("one")
        TaskRegistry.register(task)
        assertNotNull(TaskRegistry.get("one"))
        assertEquals(1, TaskRegistry.list().size)
    }

    @Test
    fun duplicatedIdShouldFail() {
        TaskRegistry.register(OneTask("dup"))
        assertFailsWith<IllegalArgumentException> {
            TaskRegistry.register(OneTask("dup"))
        }
    }

    @Test
    fun unregisterShouldWork() {
        TaskRegistry.register(OneTask("x"))
        TaskRegistry.unregister("x")
        assertNull(TaskRegistry.get("x"))
    }

    @Test
    fun registeredButNotStartedShouldContainTaskId() {
        TaskRegistry.register(OneTask("pending"))
        assertTrue(TaskEngine.registeredButNotStarted().contains("pending"))
    }
}
