package ai.m3ecanvas

import ai.m3ecanvas.build.DesignSourceGen
import ai.m3ecanvas.core.Lang
import java.io.File
import org.jetbrains.kotlin.cli.common.ExitCode
import org.jetbrains.kotlin.cli.common.arguments.K2JVMCompilerArguments
import org.jetbrains.kotlin.cli.common.messages.MessageRenderer
import org.jetbrains.kotlin.cli.common.messages.PrintingMessageCollector
import org.jetbrains.kotlin.cli.jvm.K2JVMCompiler
import org.jetbrains.kotlin.config.Services
import org.junit.Assert.assertEquals
import org.junit.Assume.assumeTrue
import org.junit.Test

/**
 * The Studio project the builder exports is source nobody compiles in this repo, so a template typo
 * would ship silently. This compiles the generated project with the Kotlin compiler and the Compose
 * plugin, against the same libraries the app itself uses.
 */
class GeneratedSourceCompilesTest {

    private val composePlugin: File? by lazy {
        val root = File(System.getProperty("user.home"), ".gradle/caches/modules-2/files-2.1/org.jetbrains.kotlin/kotlin-compose-compiler-plugin-embeddable")
        root.walkTopDown().filter { it.isFile && it.name.endsWith(".jar") && !it.name.contains("sources") }.maxByOrNull { it.path }
    }

    @Test
    fun theExportedProjectCompiles() {
        val plugin = composePlugin
        assumeTrue("the Compose compiler plugin is not in the Gradle cache", plugin != null)

        val dir = File(System.getProperty("java.io.tmpdir"), "m3e-compile-" + System.nanoTime())
        dir.mkdirs()
        DesignSourceGen.generate(dir, PantryFixture.design(Lang.En), "debug")
        val sources = File(dir, "app/src/main/kotlin").walkTopDown().filter { it.extension == "kt" }.toList()
        val out = File(dir, "classes").apply { mkdirs() }

        val errors = StringBuilder()
        val collector = PrintingMessageCollector(System.out, MessageRenderer.PLAIN_FULL_PATHS, false)
        val args = K2JVMCompilerArguments().apply {
            freeArgs = sources.map { it.absolutePath }
            destination = out.absolutePath
            classpath = System.getProperty("java.class.path")
            noStdlib = true
            jvmTarget = "17"
            pluginClasspaths = arrayOf(plugin!!.absolutePath)
        }
        val code = K2JVMCompiler().exec(collector, Services.EMPTY, args)
        if (code != ExitCode.OK) errors.append("compiler exit: $code")

        assertEquals("the exported project must compile: $errors", ExitCode.OK, code)
        assertEquals(true, out.walkTopDown().any { it.extension == "class" })
    }
}
