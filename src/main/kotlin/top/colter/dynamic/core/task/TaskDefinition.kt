package top.colter.dynamic.core.task

import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

public data class TaskDefinition(
    public val id: String,
    public val schedule: TaskSchedule,
    public val action: suspend () -> Unit,
    public val retryBackoff: Duration = 5.seconds,
) {
    init {
        require(id.isNotBlank()) { "Task id must not be blank." }
        retryBackoff.requirePositiveMillis("retryBackoff")
    }
}

public enum class TaskStatus {
    RUNNING,
    COMPLETED,
    CANCELLED,
    FAILED,
}

public data class TaskSnapshot(
    public val id: String,
    public val status: TaskStatus,
    public val nextRunAtMillis: Long?,
    public val lastRunAtMillis: Long?,
    public val lastSuccessAtMillis: Long?,
    public val runCount: Long,
    public val lastErrorSummary: String?,
)

internal fun Duration.requirePositiveMillis(name: String) {
    require(inWholeMilliseconds > 0) { "$name must be greater than 0 milliseconds." }
}
