package top.colter.dynamic.core.task

import java.util.concurrent.ConcurrentHashMap

public object TaskRegistry {
    private val tasks: ConcurrentHashMap<String, Tasker> = ConcurrentHashMap()

    /**
     * Register a task instance.
     *
     * Plugin recommended lifecycle:
     * start: register -> TaskEngine.startById(id)
     * stop: TaskEngine.cancelById(id) -> unregister
     */
    public fun register(task: Tasker) {
        val previous = tasks.putIfAbsent(task.id, task)
        require(previous == null) { "Task id already registered: ${task.id}" }
    }

    public fun unregister(id: String): Tasker? {
        return tasks.remove(id)
    }

    public fun get(id: String): Tasker? {
        return tasks[id]
    }

    public fun list(): List<Tasker> {
        return tasks.values.toList()
    }

    public fun clear() {
        tasks.clear()
    }
}
