package top.colter.dynamic.core.task

import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

public open class IntervalTask(
    final override val id: String,
    public val intervalMillis: Long,
    public val runImmediately: Boolean = true,
    final override val failureBackoff: Duration = 5.seconds,
    private val block: (suspend () -> Unit)? = null,
) : Tasker {
    init {
        require(intervalMillis > 0) { "intervalMillis must be greater than 0." }
    }

    override suspend fun main() {
        block?.invoke()
    }
}
