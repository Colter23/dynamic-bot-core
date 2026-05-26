package top.colter.dynamic.core.tools

import kotlin.time.Clock
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

@OptIn(ExperimentalTime::class)
public fun nowInstant(): Instant {
    return Clock.System.now()
}
