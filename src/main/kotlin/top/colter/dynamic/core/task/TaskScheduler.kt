package top.colter.dynamic.core.task

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import top.colter.dynamic.core.tools.loggerFor
import java.time.Clock
import java.util.concurrent.ConcurrentHashMap
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

private val logger = loggerFor<TaskScheduler>()

public class TaskScheduler(
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
    private val clock: Clock = Clock.systemDefaultZone(),
    private val delayProvider: suspend (Duration) -> Unit = { duration -> delay(duration) },
) {
    private val runtimes: ConcurrentHashMap<String, TaskRuntime> = ConcurrentHashMap()

    public fun start(task: TaskDefinition): Boolean {
        val runtime = runtimes.compute(task.id) { _, existing ->
            if (existing?.isRunning() == true) existing else TaskRuntime(task, scope, clock, delayProvider)
        } ?: return false
        return runtime.start()
    }

    public suspend fun stop(id: String): Boolean {
        return runtimes[id]?.stop() == true
    }

    public suspend fun stopAll() {
        runtimes.values.toList().forEach { it.stop() }
    }

    public fun isRunning(id: String): Boolean {
        return runtimes[id]?.isRunning() == true
    }

    public fun snapshot(id: String): TaskSnapshot? {
        return runtimes[id]?.snapshot()
    }

    public fun snapshots(): List<TaskSnapshot> {
        return runtimes.values
            .map { it.snapshot() }
            .sortedBy { it.id }
    }
}

internal class TaskRuntime(
    private val task: TaskDefinition,
    private val scope: CoroutineScope,
    private val clock: Clock,
    private val delayProvider: suspend (Duration) -> Unit,
) {
    private val lock: Any = Any()

    @Volatile
    private var status: TaskStatus = TaskStatus.COMPLETED
    @Volatile
    private var nextRunAtMillis: Long? = null
    @Volatile
    private var lastRunAtMillis: Long? = null
    @Volatile
    private var lastSuccessAtMillis: Long? = null
    @Volatile
    private var runCount: Long = 0
    @Volatile
    private var lastErrorSummary: String? = null
    @Volatile
    private var job: Job? = null

    fun start(): Boolean {
        synchronized(lock) {
            if (job?.isActive == true) return false
            status = TaskStatus.RUNNING
            nextRunAtMillis = null
            job = scope.launch(CoroutineName("task-${task.id}")) {
                try {
                    runLoop()
                    finish(TaskStatus.COMPLETED)
                } catch (_: CancellationException) {
                    finish(TaskStatus.CANCELLED)
                } catch (t: Throwable) {
                    recordFailure(t)
                    logger.error(t) { "Task runtime failed: ${task.id}" }
                    finish(TaskStatus.FAILED)
                }
            }
            return true
        }
    }

    suspend fun stop(): Boolean {
        val currentJob = synchronized(lock) { job }
        if (currentJob?.isActive != true) return false

        currentJob.cancelAndJoin()
        finish(TaskStatus.CANCELLED)
        return true
    }

    fun isRunning(): Boolean {
        return job?.isActive == true && status == TaskStatus.RUNNING
    }

    fun snapshot(): TaskSnapshot {
        return TaskSnapshot(
            id = task.id,
            status = status,
            nextRunAtMillis = nextRunAtMillis,
            lastRunAtMillis = lastRunAtMillis,
            lastSuccessAtMillis = lastSuccessAtMillis,
            runCount = runCount,
            lastErrorSummary = lastErrorSummary,
        )
    }

    private suspend fun runLoop() {
        when (val schedule = task.schedule) {
            TaskSchedule.Once -> runOnce()
            is TaskSchedule.FixedDelay -> runFixedDelay(schedule)
            is TaskSchedule.Cron -> runCron(schedule)
        }
    }

    private suspend fun runOnce() {
        while (currentCoroutineContext().isActive) {
            if (runRound()) return
            delayFor(task.retryBackoff)
        }
    }

    private suspend fun runFixedDelay(schedule: TaskSchedule.FixedDelay) {
        if (!schedule.runImmediately) {
            delayFor(schedule.delay)
        }

        while (currentCoroutineContext().isActive) {
            val success = runRound()
            delayFor(if (success) schedule.delay else task.retryBackoff)
        }
    }

    private suspend fun runCron(schedule: TaskSchedule.Cron) {
        while (currentCoroutineContext().isActive) {
            delayUntil(schedule.nextRunAtMillis(clock))

            var success = runRound()
            while (!success && currentCoroutineContext().isActive) {
                delayFor(task.retryBackoff)
                success = runRound()
            }
        }
    }

    private suspend fun runRound(): Boolean {
        synchronized(lock) {
            nextRunAtMillis = null
        }

        return try {
            task.action()
            synchronized(lock) {
                lastErrorSummary = null
                lastSuccessAtMillis = clock.millis()
            }
            true
        } catch (e: CancellationException) {
            throw e
        } catch (t: Throwable) {
            recordFailure(t)
            logger.error(t) { "Task execution failed: ${task.id}" }
            false
        } finally {
            synchronized(lock) {
                runCount += 1
                lastRunAtMillis = clock.millis()
            }
        }
    }

    private suspend fun delayFor(duration: Duration) {
        delayUntil(clock.millis() + duration.inWholeMilliseconds.coerceAtLeast(1L))
    }

    private suspend fun delayUntil(runAtMillis: Long) {
        val delayMillis = (runAtMillis - clock.millis()).coerceAtLeast(1L)
        synchronized(lock) {
            nextRunAtMillis = runAtMillis
        }
        delayProvider(delayMillis.milliseconds)
        synchronized(lock) {
            if (nextRunAtMillis == runAtMillis) {
                nextRunAtMillis = null
            }
        }
    }

    private fun recordFailure(t: Throwable) {
        synchronized(lock) {
            lastErrorSummary = t.message ?: t::class.simpleName ?: "Unknown error"
        }
    }

    private fun finish(finalStatus: TaskStatus) {
        synchronized(lock) {
            status = finalStatus
            nextRunAtMillis = null
            job = null
        }
    }
}
