package top.colter.dynamic.core.tools

import io.github.oshai.kotlinlogging.KLogger
import io.github.oshai.kotlinlogging.KotlinLogging

public inline fun <reified T : Any> loggerFor(): KLogger {
    return loggerFor(T::class.qualifiedName ?: T::class.java.name)
}

public fun loggerFor(name: String): KLogger {
    return KotlinLogging.logger(name)
}
