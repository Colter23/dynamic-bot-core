package top.colter.dynamic.core.tools

import io.github.oshai.kotlinlogging.KLogger
import io.github.oshai.kotlinlogging.KotlinLogging

public inline fun <reified T : Any> loggerFor(): KLogger {
    return loggerFor(T::class.qualifiedName ?: T::class.java.name)
}

public fun loggerFor(name: String): KLogger {
    return KotlinLogging.logger(name)
}

@Deprecated(
    message = "Use loggerFor<CurrentClass>() to keep log category accurate.",
    replaceWith = ReplaceWith("loggerFor<CurrentClass>()"),
)
public val logger: KLogger = loggerFor("top.colter.dynamic")
