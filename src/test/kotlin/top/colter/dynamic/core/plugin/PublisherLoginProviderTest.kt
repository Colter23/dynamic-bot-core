package top.colter.dynamic.core.plugin

import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import top.colter.dynamic.core.data.PlatformId

class PublisherLoginProviderTest {
    @Test
    fun `checkLoginState should default to unsupported`() = runBlocking {
        val provider = object : PublisherLoginProvider {
            override val platformId: PlatformId = PlatformId.of("demo")
        }

        val result = provider.checkLoginState()

        assertEquals(PublisherLoginStatus.UNSUPPORTED, result.status)
        assertEquals("login status check is unsupported", result.message)
    }
}
