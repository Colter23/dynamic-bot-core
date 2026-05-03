package top.colter.dynamic.core.config

import kotlin.io.path.createDirectories
import kotlin.io.path.deleteIfExists
import kotlin.io.path.exists
import kotlin.io.path.readText
import kotlin.io.path.writeText
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class ConfigServiceTest {

    data class TestConfig(
        val pollingIntervalMs: Long = 30000,
        val enabled: Boolean = true,
    )

    private fun uniquePluginId(prefix: String): String = "$prefix-${System.nanoTime()}"

    @Test
    fun loadOrCreateShouldCreateConfigFileWhenMissing() {
        val pluginId = uniquePluginId("test-config-create")
        val path = DefaultConfigService.resolvePath(pluginId)
        path.parent.createDirectories()
        path.deleteIfExists()

        val config = DefaultConfigService.loadOrCreate(pluginId, TestConfig::class) { TestConfig() }

        assertTrue(path.exists())
        assertEquals(30000, config.pollingIntervalMs)
        assertEquals(true, config.enabled)
    }

    @Test
    fun saveAndReloadShouldBeConsistent() {
        val pluginId = uniquePluginId("test-config-save")
        val path = DefaultConfigService.resolvePath(pluginId)
        path.parent.createDirectories()
        path.deleteIfExists()

        DefaultConfigService.save(pluginId, TestConfig(12345, false), TestConfig::class)
        val reloaded = DefaultConfigService.reload(pluginId, TestConfig::class)

        assertEquals(12345, reloaded.pollingIntervalMs)
        assertEquals(false, reloaded.enabled)
    }

    @Test
    fun reloadShouldReflectExternalEdit() {
        val pluginId = uniquePluginId("test-config-reload")
        val path = DefaultConfigService.resolvePath(pluginId)
        path.parent.createDirectories()
        path.writeText("pollingIntervalMs: 7777\nenabled: false\n")

        val reloaded = DefaultConfigService.reload(pluginId, TestConfig::class)

        assertEquals(7777, reloaded.pollingIntervalMs)
        assertEquals(false, reloaded.enabled)
    }

    @Test
    fun invalidPluginIdShouldFail() {
        assertFailsWith<IllegalArgumentException> {
            DefaultConfigService.resolvePath("../bad")
        }
    }

    @Test
    fun brokenYamlShouldThrowConfigExceptionWithPath() {
        val pluginId = uniquePluginId("test-config-broken")
        val path = DefaultConfigService.resolvePath(pluginId)
        path.parent.createDirectories()
        path.writeText("pollingIntervalMs: [\n")

        val ex = assertFailsWith<ConfigException> {
            DefaultConfigService.reload(pluginId, TestConfig::class)
        }

        assertTrue(ex.message?.contains(path.toAbsolutePath().toString()) == true)
    }

    @Test
    fun existsShouldReturnFalseForDifferentPlugin() {
        val pluginA = uniquePluginId("test-config-a")
        val pluginB = uniquePluginId("test-config-b")
        val pathA = DefaultConfigService.resolvePath(pluginA)
        val pathB = DefaultConfigService.resolvePath(pluginB)
        pathA.parent.createDirectories()
        pathA.deleteIfExists()
        pathB.deleteIfExists()

        DefaultConfigService.loadOrCreate(pluginA, TestConfig::class) { TestConfig() }

        assertTrue(DefaultConfigService.exists(pluginA))
        assertTrue(!DefaultConfigService.exists(pluginB))
    }
}
