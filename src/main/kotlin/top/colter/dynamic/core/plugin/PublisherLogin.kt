package top.colter.dynamic.core.plugin

import top.colter.dynamic.core.data.MediaRef
import top.colter.dynamic.core.data.PlatformId

public interface PublisherLoginProvider : Plugin {
    public val platformId: PlatformId

    public val supportedLoginMethods: Set<PublisherLoginMethod>
        get() = emptySet()

    public val supportsCookieExport: Boolean
        get() = false

    public suspend fun checkLoginState(): PublisherLoginResult {
        return PublisherLoginResult(
            status = PublisherLoginStatus.UNSUPPORTED,
            message = "不支持登录状态检查",
        )
    }

    public suspend fun loginByCookie(cookie: String): PublisherLoginResult {
        return PublisherLoginResult(
            status = PublisherLoginStatus.UNSUPPORTED,
            message = "不支持 Cookie 登录",
        )
    }

    public suspend fun loginByQrCode(
        onQrCode: suspend (PublisherQrLoginChallenge) -> Unit,
        onStatusChanged: suspend (PublisherLoginResult) -> Unit = { _ -> },
    ): PublisherLoginResult {
        return PublisherLoginResult(
            status = PublisherLoginStatus.UNSUPPORTED,
            message = "不支持二维码登录",
        )
    }

    public suspend fun exportCookie(): String? {
        return null
    }
}

public enum class PublisherLoginMethod {
    COOKIE,
    QR_CODE,
}

public enum class PublisherLoginStatus {
    SUCCESS,
    PENDING,
    CANCELED,
    EXPIRED,
    FAILED,
    UNSUPPORTED,
}

public data class PublisherLoginAccount(
    val userId: String? = null,
    val name: String? = null,
    val avatar: MediaRef? = null,
)

public data class PublisherLoginResult(
    val status: PublisherLoginStatus,
    val message: String,
    val account: PublisherLoginAccount? = null,
)

public data class PublisherQrLoginChallenge(
    val qrContent: String? = null,
    val qrImageBytes: ByteArray? = null,
    val expiresAtEpochSeconds: Long? = null,
    val message: String? = null,
    val instruction: String? = null,
    val validityHint: String? = null,
    val statusPollIntervalMillis: Long? = null,
) {
    init {
        require(!qrContent.isNullOrBlank() || qrImageBytes?.isNotEmpty() == true) {
            "二维码登录必须提供二维码内容或图片"
        }
    }
}
