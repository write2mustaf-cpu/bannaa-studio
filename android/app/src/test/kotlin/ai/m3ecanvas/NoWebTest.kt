package ai.m3ecanvas

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** The studio draws with Compose and builds APKs with code it carries. Nothing here is a web page. */
class NoWebTest {

    private val webExtensions = setOf("html", "htm", "js", "mjs", "css", "wasm", "svg.html")

    @Test
    fun theSourcesNeverReachForAWebView() {
        val offenders = File("src/main/kotlin").walkTopDown()
            .filter { it.isFile && it.extension == "kt" }
            .filter { it.readText().contains("WebView") }
            .map { it.path }
            .toList()
        assertEquals(emptyList<String>(), offenders)
    }

    @Test
    fun theAssetsCarryNoWebPage() {
        val root = File("src/main/assets")
        assertTrue("assets/ is missing", root.isDirectory)
        val offenders = root.walkTopDown()
            .filter { it.isFile && it.extension.lowercase() in webExtensions }
            .map { it.path }
            .toList()
        assertEquals(emptyList<String>(), offenders)
    }

    @Test
    fun theOnlyThingInAssetsIsTheRuntimeDexAndItsLicences() {
        val top = File("src/main/assets").listFiles()?.map { it.name }?.sorted().orEmpty()
        /* licenses, and the tools folder that carries the Java compiler as dex */
        assertEquals(listOf("licenses", "tools"), top)
    }
}
