package top.colter.dynamic.core.task

import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

public open class OneTask(
    final override val id: String,
    final override val failureBackoff: Duration = 5.seconds,
    private val block: (suspend () -> Unit)? = null,
) : Tasker {
    override suspend fun main() {
        block?.invoke()
    }
}
