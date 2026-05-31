package top.colter.dynamic.core.plugin

public enum class PlatformDrawAssetKind {
    DEFAULT_HEADER,
    LOGO,
    AVATAR_BADGE,
}

public data class PlatformDrawAssetDescriptor(
    val platformId: String,
    val key: String,
    val kind: PlatformDrawAssetKind,
    val resourcePath: String,
    val mimeType: String? = null,
) {
    init {
        require(platformId.isNotBlank()) { "平台 ID 不能为空" }
        require(key.isNotBlank()) { "绘图资源 key 不能为空" }
        require(resourcePath.isNotBlank()) { "绘图资源路径不能为空" }
    }
}

public object PlatformDrawAssetKeys {
    public const val DEFAULT_HEADER: String = "default.header"
    public const val PRIMARY_LOGO: String = "logo.primary"
    public const val TEXT_LOGO: String = "logo.wordmark"
}
