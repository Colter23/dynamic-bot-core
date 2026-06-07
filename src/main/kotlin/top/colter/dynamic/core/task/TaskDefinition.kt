package top.colter.dynamic.core.task

import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

public data class TaskDefinition(
    public val id: String,
    public val schedule: TaskSchedule,
    public val name: String = id,
    public val description: String = "",
    public val action: suspend () -> Unit,
    public val retryBackoff: Duration = 5.seconds,
) {
    init {
        require(id.isNotBlank()) { "任务 id 不能为空" }
        require(TASK_ID_REGEX.matches(id)) { "任务 id 包含非法字符：$id" }
        retryBackoff.requirePositiveMillis("retryBackoff")
    }

    private companion object {
        private val TASK_ID_REGEX: Regex = Regex("^[a-zA-Z0-9._-]+$")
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
    public val name: String = id,
    public val description: String = "",
    public val status: TaskStatus,
    public val schedule: TaskSchedule? = null,
    public val retryBackoffMillis: Long? = null,
    public val nextRunAtMillis: Long?,
    public val lastRunAtMillis: Long?,
    public val lastSuccessAtMillis: Long?,
    public val runCount: Long,
    public val lastErrorSummary: String?,
)

internal fun Duration.requirePositiveMillis(name: String) {
    require(inWholeMilliseconds > 0) { "$name 必须大于 0 毫秒" }
}
