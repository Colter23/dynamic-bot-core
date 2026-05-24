package top.colter.dynamic.core.task

import com.cronutils.model.CronType
import com.cronutils.model.definition.CronDefinitionBuilder
import com.cronutils.model.time.ExecutionTime
import com.cronutils.parser.CronParser
import java.time.Clock
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

public sealed interface TaskSchedule {
    public data object Once : TaskSchedule

    public data class FixedDelay(
        public val delay: Duration,
        public val runImmediately: Boolean = true,
    ) : TaskSchedule {
        init {
            delay.requirePositiveMillis("delay")
        }
    }

    public class Cron(
        public val expression: String,
        public val zone: ZoneId = ZoneId.systemDefault(),
    ) : TaskSchedule {
        private val cron = PARSER.parse(expression).also { it.validate() }
        private val executionTime: ExecutionTime = ExecutionTime.forCron(cron)

        public fun nextRunAfter(now: ZonedDateTime = ZonedDateTime.now(zone)): ZonedDateTime {
            return executionTime.timeToNextExecution(now).orElseThrow {
                IllegalStateException("Unable to calculate next execution for cron expression: $expression")
            }.let { now.plus(it) }
        }

        public fun timeToNextRun(now: ZonedDateTime = ZonedDateTime.now(zone)): Duration {
            return java.time.Duration.between(now, nextRunAfter(now))
                .toMillis()
                .coerceAtLeast(1L)
                .milliseconds
        }

        internal fun nextRunAtMillis(clock: Clock): Long {
            val now = ZonedDateTime.now(clock.withZone(zone))
            return nextRunAfter(now).toInstant().toEpochMilli()
        }

        private companion object {
            private val PARSER: CronParser = CronParser(
                CronDefinitionBuilder.instanceDefinitionFor(CronType.UNIX)
            )
        }
    }
}
