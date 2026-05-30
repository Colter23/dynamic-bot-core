package top.colter.dynamic.core

import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.isRegularFile
import kotlin.test.Test
import kotlin.test.assertEquals

class CoreBoundaryTest {
    @Test
    fun `main sources should not contain runtime or storage packages`() {
        val root = Path.of("src/main/kotlin/top/colter/dynamic/core")
        val forbiddenSegments = setOf(
            "repository",
            "table",
        )

        val offenders = Files.walk(root).use { paths ->
            paths
                .filter { it.isRegularFile() && it.toString().endsWith(".kt") }
                .map { root.relativize(it) }
                .filter { path -> path.any { it.toString() in forbiddenSegments } }
                .map { it.toString() }
                .sorted()
                .toList()
        }

        assertEquals(emptyList(), offenders)
    }

    @Test
    fun `main sources should not import main runtime dependencies`() {
        val root = Path.of("src/main/kotlin")
        val forbiddenImports = listOf(
            "org.jetbrains.exposed",
            "org.sqlite",
            "com.fasterxml.jackson.dataformat.yaml",
            "io.ktor",
            "org.apache.maven",
        )

        val offenders = Files.walk(root).use { paths ->
            paths
                .filter { it.isRegularFile() && it.toString().endsWith(".kt") }
                .flatMap { path ->
                    val content = Files.readString(path)
                    forbiddenImports
                        .filter { content.contains(it) }
                        .map { "${root.relativize(path)} -> $it" }
                        .stream()
                }
                .sorted()
                .toList()
        }

        assertEquals(emptyList(), offenders)
    }
}
