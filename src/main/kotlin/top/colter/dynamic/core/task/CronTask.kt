package top.colter.dynamic.core.task

import com.cronutils.model.CronType
import com.cronutils.model.definition.CronDefinitionBuilder
import com.cronutils.parser.CronParser
import com.cronutils.model.time.ExecutionTime
import java.time.ZonedDateTime
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

public open class CronTask(
    final override val id: String,
    public val cronExpr: String,
    final override val failureBackoff: Duration = 5.seconds,
    private val block: (suspend () -> Unit)? = null,
) : Tasker {
    private val cron = PARSER.parse(cronExpr).also { it.validate() }
    private val executionTime = ExecutionTime.forCron(cron)

    override suspend fun main() {
        block?.invoke()
    }

    public fun millisToNextRun(now: ZonedDateTime = ZonedDateTime.now()): Long {
        return executionTime.timeToNextExecution(now).orElseThrow {
            IllegalStateException("Unable to calculate next execution for task $id")
        }.toMillis().coerceAtLeast(1L)
    }

    private companion object {
        private val PARSER: CronParser = CronParser(
            CronDefinitionBuilder.instanceDefinitionFor(CronType.UNIX)
        )
    }
}
