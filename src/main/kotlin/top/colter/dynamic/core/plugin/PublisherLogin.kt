package top.colter.dynamic.core.plugin

import top.colter.dynamic.core.data.PlatformId

public interface PublisherLoginProvider : Plugin {
    public val platformId: PlatformId

    public val supportedLoginMethods: Set<PublisherLoginMethod>
        get() = emptySet()

    public suspend fun checkLoginState(): PublisherLoginResult {
        return PublisherLoginResult(
            status = PublisherLoginStatus.UNSUPPORTED,
            message = "login status check is unsupported",
        )
    }

    public suspend fun loginByCookie(cookie: String): PublisherLoginResult {
        return PublisherLoginResult(
            status = PublisherLoginStatus.UNSUPPORTED,
            message = "cookie login is unsupported",
        )
    }

    public suspend fun loginByQrCode(
        onQrCode: suspend (PublisherQrLoginChallenge) -> Unit,
        onStatusChanged: suspend (PublisherLoginResult) -> Unit = { _ -> },
    ): PublisherLoginResult {
        return PublisherLoginResult(
            status = PublisherLoginStatus.UNSUPPORTED,
            message = "QR code login is unsupported",
        )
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
)

public data class PublisherLoginResult(
    val status: PublisherLoginStatus,
    val message: String,
    val account: PublisherLoginAccount? = null,
)

public data class PublisherQrLoginChallenge(
    val qrContent: String,
    val expiresAtEpochSeconds: Long? = null,
    val message: String? = null,
)
