package top.colter.dynamic.core.plugin

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject

@Serializable
public data class PluginAdminPageDescriptor(
    val id: String,
    val title: String,
    val subtitle: String = "",
    val navGroup: String = "插件功能",
    val navIcon: String = "插件",
    val resourceRoot: String = "web",
    val entryHtml: String = "index.html",
    val entryScript: String = "index.js",
    val enabledWhenPluginActive: Boolean = true,
) {
    init {
        require(PLUGIN_ADMIN_ID_REGEX.matches(id)) { "插件后台页面 ID 不合法：$id" }
        require(title.isNotBlank()) { "插件后台页面标题不能为空" }
        require(navGroup.isNotBlank()) { "插件后台页面分组不能为空" }
        require(resourceRoot.isNotBlank()) { "插件后台页面资源目录不能为空" }
        require(isSafeRelativeResourcePath(resourceRoot)) { "插件后台页面资源目录不合法：$resourceRoot" }
        require(isSafeRelativeResourcePath(entryHtml)) { "插件后台页面 HTML 入口不合法：$entryHtml" }
        require(isSafeRelativeResourcePath(entryScript)) { "插件后台页面脚本入口不合法：$entryScript" }
    }
}

public interface PluginAdminPageProvider : Plugin {
    public val adminPages: List<PluginAdminPageDescriptor>
        get() = emptyList()
}

public interface PluginAdminApiProvider : Plugin {
    public suspend fun handleAdminApi(request: PluginAdminApiRequest): PluginAdminApiResponse =
        PluginAdminApiResponse.notFound("插件后台接口不存在：${request.path}")
}

public data class PluginAdminApiRequest(
    val method: String,
    val path: String,
    val query: Map<String, List<String>> = emptyMap(),
    val body: JsonElement = JsonNull,
)

public data class PluginAdminApiResponse(
    val status: PluginAdminApiStatus = PluginAdminApiStatus.OK,
    val body: JsonElement = JsonObject(emptyMap()),
) {
    public companion object {
        public fun ok(body: JsonElement = JsonObject(emptyMap())): PluginAdminApiResponse =
            PluginAdminApiResponse(PluginAdminApiStatus.OK, body)

        public fun badRequest(message: String): PluginAdminApiResponse =
            PluginAdminApiResponse(PluginAdminApiStatus.BAD_REQUEST, pluginAdminApiMessage(message))

        public fun notFound(message: String): PluginAdminApiResponse =
            PluginAdminApiResponse(PluginAdminApiStatus.NOT_FOUND, pluginAdminApiMessage(message))

        public fun conflict(message: String): PluginAdminApiResponse =
            PluginAdminApiResponse(PluginAdminApiStatus.CONFLICT, pluginAdminApiMessage(message))
    }
}

public enum class PluginAdminApiStatus {
    OK,
    BAD_REQUEST,
    NOT_FOUND,
    CONFLICT,
}

private fun pluginAdminApiMessage(message: String): JsonElement =
    JsonObject(mapOf("message" to kotlinx.serialization.json.JsonPrimitive(message)))

private fun isSafeRelativeResourcePath(path: String): Boolean {
    val normalized = path.replace('\\', '/').trim('/')
    if (normalized.isBlank()) return false
    return normalized
        .split("/")
        .none { it.isBlank() || it == "." || it == ".." }
}

private val PLUGIN_ADMIN_ID_REGEX: Regex = Regex("^[a-zA-Z0-9._-]+$")
