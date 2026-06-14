package top.colter.dynamic.core.event

import kotlinx.serialization.Serializable

@Serializable
public enum class SystemNotificationSeverity(public val level: Int) {
    INFO(0),
    WARN(10),
    ERROR(20),
    CRITICAL(30),
    ;

    public fun satisfies(minSeverity: SystemNotificationSeverity): Boolean {
        return level >= minSeverity.level
    }
}

@Serializable
public data class SystemNotificationPublishRequest(
    val type: String,
    val severity: SystemNotificationSeverity,
    val title: String,
    val content: String,
    val dedupeKey: String = "",
    val details: Map<String, String> = emptyMap(),
) {
    init {
        require(type.isNotBlank()) { "系统通知类型不能为空" }
        require(title.isNotBlank()) { "系统通知标题不能为空" }
        require(content.isNotBlank()) { "系统通知内容不能为空" }
    }
}

@Serializable
public data class SystemNotificationPublishResult(
    val accepted: Boolean,
    val message: String = "",
) {
    public companion object {
        public fun accepted(message: String = "系统通知已接收"): SystemNotificationPublishResult =
            SystemNotificationPublishResult(accepted = true, message = message)

        public fun ignored(message: String = "系统通知已忽略"): SystemNotificationPublishResult =
            SystemNotificationPublishResult(accepted = false, message = message)
    }
}

public fun interface SystemNotificationPublisher {
    public suspend fun publish(request: SystemNotificationPublishRequest): SystemNotificationPublishResult
}

public val NoopSystemNotificationPublisher: SystemNotificationPublisher = SystemNotificationPublisher {
    SystemNotificationPublishResult.ignored("系统通知发布器未配置")
}
