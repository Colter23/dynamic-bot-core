package top.colter.dynamic.core.plugin

import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals

class PublisherLoginProviderTest {
    @Test
    fun `checkLoginState should default to unsupported`() = runBlocking {
        val provider = object : PublisherLoginProvider {}

        val result = provider.checkLoginState()

        assertEquals(PublisherLoginStatus.UNSUPPORTED, result.status)
        assertEquals("login status check is unsupported", result.message)
    }
}
