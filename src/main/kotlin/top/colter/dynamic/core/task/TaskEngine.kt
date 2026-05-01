package top.colter.dynamic.core.task

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import top.colter.dynamic.core.tools.logger
import java.util.concurrent.ConcurrentHashMap

public object TaskEngine {
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val runtimes: ConcurrentHashMap<String, TaskRuntime> = ConcurrentHashMap()

    public fun start(task: Tasker): Boolean {
        val runtime = runtimes.compute(task.id) { _, existing ->
            when {
                existing == null -> TaskRuntime(task)
                existing.task !== task && !existing.isRunning() -> TaskRuntime(task)
                else -> existing
            }
        } ?: return false
        return runtime.start(scope)
    }

    public fun startById(id: String): Boolean {
        val task = TaskRegistry.get(id) ?: return false
        return start(task)
    }

    public fun startAll() {
        TaskRegistry.list().forEach { start(it) }
    }

    public suspend fun cancelById(id: String): Boolean {
        val runtime = runtimes.remove(id) ?: return false
        runtime.cancel()
        return true
    }

    public suspend fun unregisterAndCancel(id: String): Boolean {
        val cancelled = cancelById(id)
        TaskRegistry.unregister(id)
        return cancelled
    }

    public suspend fun cancelAll() {
        val snapshot = runtimes.values.toList()
        runtimes.clear()
        snapshot.forEach { it.cancel() }
    }

    public fun isRunning(id: String): Boolean {
        return runtimes[id]?.isRunning() == true
    }

    public fun registeredButNotStarted(): List<String> {
        return TaskRegistry.list()
            .map { it.id }
            .filter { !isRunning(it) }
    }

    public fun snapshot(id: String): TaskSnapshot? {
        return runtimes[id]?.snapshot()
    }

    public fun snapshots(): List<TaskSnapshot> {
        return runtimes.values.map { it.snapshot() }
    }
}

internal class TaskRuntime(
    internal val task: Tasker,
) {
    private val lock: Any = Any()

    @Volatile
    private var started: Boolean = false
    @Volatile
    private var status: TaskStatus = TaskStatus.IDLE
    @Volatile
    private var lastRunAtMillis: Long? = null
    @Volatile
    private var lastSuccessAtMillis: Long? = null
    @Volatile
    private var runCount: Long = 0
    @Volatile
    private var lastErrorSummary: String? = null
    @Volatile
    private var cancelledByUser: Boolean = false
    @Volatile
    private var job: Job? = null

    fun start(scope: CoroutineScope): Boolean {
        synchronized(lock) {
            if (started) return false
            started = true
            cancelledByUser = false
            status = TaskStatus.RUNNING
            job = scope.launch(CoroutineName("task-${task.id}")) {
                try {
                    task.init()
                    when (task) {
                        is OneTask -> runOne()
                        is IntervalTask -> runInterval(task)
                        is CronTask -> runCron(task)
                        else -> runOne()
                    }
                } catch (_: CancellationException) {
                    // cancel status is resolved in finally by cancelledByUser flag
                } finally {
                    synchronized(lock) {
                        started = false
                        status = if (cancelledByUser) TaskStatus.CANCELLED else TaskStatus.IDLE
                    }
                }
            }
            return true
        }
    }

    suspend fun cancel() {
        val currentJob = synchronized(lock) {
            cancelledByUser = true
            job
        }
        currentJob?.cancelAndJoin()
        synchronized(lock) {
            started = false
            status = TaskStatus.CANCELLED
            job = null
        }
    }

    fun isRunning(): Boolean = started

    fun snapshot(): TaskSnapshot {
        return TaskSnapshot(
            id = task.id,
            status = status,
            started = started,
            lastRunAtMillis = lastRunAtMillis,
            lastSuccessAtMillis = lastSuccessAtMillis,
            runCount = runCount,
            lastErrorSummary = lastErrorSummary
        )
    }

    private suspend fun runOne() {
        runRound()
    }

    private suspend fun runInterval(task: IntervalTask) {
        if (task.runImmediately) runRound()
        while (isRunning() && (job?.isActive == true)) {
            delay(task.intervalMillis)
            runRound()
        }
    }

    private suspend fun runCron(task: CronTask) {
        while (isRunning() && (job?.isActive == true)) {
            delay(task.millisToNextRun())
            runRound()
        }
    }

    private suspend fun runRound() {
        try {
            task.before()
            task.main()
            task.after()
            lastErrorSummary = null
            lastSuccessAtMillis = System.currentTimeMillis()
        } catch (t: Throwable) {
            lastErrorSummary = t.message ?: t::class.simpleName ?: "Unknown error"
            logger.error(t) { "Task execution failed: ${task.id}" }
            delay(task.failureBackoff)
        } finally {
            runCount += 1
            lastRunAtMillis = System.currentTimeMillis()
            if (started) status = TaskStatus.RUNNING
        }
    }
}
