package top.colter.dynamic.core.task

public interface TaskScheduler {
    public fun start(task: TaskDefinition): Boolean

    public fun start(id: String): Boolean

    public suspend fun stop(id: String): Boolean

    public suspend fun restart(id: String): Boolean

    public suspend fun stopAll()

    public suspend fun shutdown()

    public fun isRunning(id: String): Boolean

    public fun snapshot(id: String): TaskSnapshot?

    public fun snapshots(): List<TaskSnapshot>
}
