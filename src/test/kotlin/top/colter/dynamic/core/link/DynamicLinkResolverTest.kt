package top.colter.dynamic.core.link

import kotlinx.coroutines.runBlocking
import top.colter.dynamic.core.data.Dynamic
import top.colter.dynamic.core.data.LazyImage
import top.colter.dynamic.core.data.PlatformDescriptor
import top.colter.dynamic.core.data.PlatformKind
import top.colter.dynamic.core.data.Publisher
import top.colter.dynamic.core.data.PublisherType
import top.colter.dynamic.core.plugin.PluginCapability
import top.colter.dynamic.core.plugin.PluginDescriptor
import top.colter.dynamic.core.plugin.PluginInfo
import top.colter.dynamic.core.plugin.PluginManager
import top.colter.dynamic.core.plugin.PluginState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class DynamicLinkResolverTest {
    @Test
    fun `parsed dynamic link model should resolve to success`() = runBlocking {
        val resolver = FakeDynamicLinkResolver()
        val parsed = resolver.parseDynamicLink("https://example.com/dynamic/1")

        requireNotNull(parsed)
        assertEquals("example", parsed.platformId)
        assertEquals("1", parsed.dynamicId)

        val resolution = resolver.resolveDynamicLink(parsed)
        assertIs<DynamicLinkResolution.Success>(resolution)
        assertEquals("1", resolution.dynamic.dynamicId)
    }

    @Test
    fun `plugin manager should expose active link resolvers`() {
        val manager = PluginManager()
        val resolver = FakeDynamicLinkResolver()
        val plugins = manager.pluginInfoMapForTest()
        plugins["fake-link"] = PluginInfo(
            descriptor = PluginDescriptor(
                id = "fake-link",
                name = "Fake Link Resolver",
                version = "0.0.1",
                mainClass = resolver::class.qualifiedName.orEmpty(),
                capabilities = setOf(PluginCapability.LINK_RESOLVER),
                apiVersion = "2.1.0",
            ),
            state = PluginState.ACTIVE,
            instance = resolver,
            classLoader = null,
            sourceJarPath = "",
        )

        assertTrue(PluginCapability.LINK_RESOLVER in PluginCapability.entries)
        assertEquals(listOf(resolver), manager.getDynamicLinkResolvers())
    }

    @Suppress("UNCHECKED_CAST")
    private fun PluginManager.pluginInfoMapForTest(): MutableMap<String, PluginInfo> {
        val field = PluginManager::class.java.getDeclaredField("plugins")
        field.isAccessible = true
        return field.get(this) as MutableMap<String, PluginInfo>
    }

    private class FakeDynamicLinkResolver : DynamicLinkResolver, top.colter.dynamic.core.plugin.Plugin {
        override val platformId: String = "example"

        override suspend fun parseDynamicLink(inputUrl: String): ParsedDynamicLink? {
            return ParsedDynamicLink(
                platformId = platformId,
                dynamicId = inputUrl.substringAfterLast("/"),
                normalizedUrl = inputUrl,
            )
        }

        override suspend fun resolveDynamicLink(parsedLink: ParsedDynamicLink): DynamicLinkResolution {
            return DynamicLinkResolution.Success(
                parsedLink = parsedLink,
                dynamic = Dynamic(
                    platform = PlatformDescriptor(
                        id = platformId,
                        name = "Example",
                        homepage = "https://example.com",
                        iconUri = "https://example.com/favicon.ico",
                        kind = PlatformKind.PUBLISHER,
                    ),
                    dynamicId = parsedLink.dynamicId,
                    publisher = Publisher(
                        id = 0,
                        platformId = platformId,
                        type = PublisherType.USER,
                        externalId = "publisher",
                        name = "publisher",
                        face = LazyImage("https://example.com/face.png"),
                        createTime = 0,
                        createUser = 0,
                    ).toSnapshot(),
                    time = 0,
                    link = parsedLink.normalizedUrl,
                ),
            )
        }

        override fun init() {
        }

        override fun start() {
        }

        override fun stop() {
        }

        override fun cleanup() {
        }
    }
}
