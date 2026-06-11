package top.colter.dynamic.core.config

import kotlinx.serialization.Serializable
import kotlin.reflect.KClass

@Serializable
public data class ConfigFormSpec(
    val title: String,
    val description: String = "",
    val fields: List<ConfigFieldSpec>,
)

@Serializable
public data class ConfigFieldSpec(
    val path: String,
    val label: String,
    val type: ConfigFieldType,
    val section: String = "",
    val summary: String = "",
    val description: String = "",
    val options: List<ConfigFieldOption> = emptyList(),
    val required: Boolean = false,
    val secret: Boolean = false,
    val readOnly: Boolean = false,
    val advanced: Boolean = false,
    val min: Long? = null,
    val max: Long? = null,
    val numberKind: ConfigNumberKind = ConfigNumberKind.DECIMAL,
    val restartRequired: Boolean = false,
    val restartTarget: String? = null,
    val visibleWhen: ConfigFieldVisibility? = null,
    val component: String? = null,
    val metadata: Map<String, String> = emptyMap(),
)

@Serializable
public data class ConfigFieldVisibility(
    val path: String,
    val values: List<String> = emptyList(),
)

@Serializable
public data class ConfigFieldOption(
    val value: String,
    val label: String = value,
)

@Serializable
public enum class ConfigFieldType {
    TEXT,
    TEXTAREA,
    NUMBER,
    BOOLEAN,
    SELECT,
    SECRET,
    JSON,
}

@Serializable
public enum class ConfigNumberKind {
    INTEGER,
    DECIMAL,
}

@Serializable
public data class ConfigApplyResult(
    val changed: Boolean,
    val restartRequired: Boolean = false,
    val restartTargets: List<String> = emptyList(),
    val message: String = if (changed) "配置已保存" else "配置未变化",
)

public interface ConfigurablePlugin<T : Any> {
    public val configId: String
    public val configName: String
        get() = configId
    public val configDescription: String
        get() = ""
    public val configClass: KClass<T>
    public val configFormSpec: ConfigFormSpec

    public fun currentConfig(): T

    public fun applyConfig(next: T): ConfigApplyResult
}
