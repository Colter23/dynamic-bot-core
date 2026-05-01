package top.colter.dynamic.core.task

import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

public enum class TaskStatus {
    IDLE,
    RUNNING,
    CANCELLED,
    FAILED_LAST_ROUND,
}

public data class TaskSnapshot(
    val id: String,
    val status: TaskStatus,
    val started: Boolean,
    val lastRunAtMillis: Long?,
    val lastSuccessAtMillis: Long?,
    val runCount: Long,
    val lastErrorSummary: String?,
)

public interface Tasker {
    public val id: String
    public val failureBackoff: Duration
        get() = 5.seconds

    public suspend fun init() {}
    public suspend fun before() {}
    public suspend fun main()
    public suspend fun after() {}
}
