package ai.m3ecanvas

import ai.m3ecanvas.build.DesignSourceGen
import ai.m3ecanvas.core.Lang
import ai.m3ecanvas.data.AiClient
import java.io.File
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GeneratorTest {

    @Test
    fun theDesignBecomesAProject() {
        val dir = File(System.getProperty("java.io.tmpdir"), "m3e-gen-" + System.nanoTime())
        dir.mkdirs()
        val doc = PantryFixture.design(Lang.En)
        DesignSourceGen.generate(dir, doc, "debug")

        listOf(
            "settings.gradle.kts", "build.gradle.kts", "gradle.properties",
            "app/build.gradle.kts", "app/proguard-rules.pro", "app/src/main/AndroidManifest.xml",
            "app/src/main/kotlin/ai/m3ecanvas/design/DesignData.kt",
            "app/src/main/kotlin/ai/m3ecanvas/design/DesignTheme.kt",
            "app/src/main/kotlin/ai/m3ecanvas/design/MainActivity.kt",
            "app/src/main/assets/design.json",
            "app/src/main/res/values/strings.xml",
            "DESIGN.md",
        ).forEach { path ->
            val f = File(dir, path)
            assertTrue("missing $path", f.exists())
            assertTrue("empty $path", f.length() > 0)
        }

        val data = File(dir, "app/src/main/kotlin/ai/m3ecanvas/design/DesignData.kt").readText()
        assertTrue(data.contains("Screen(\"Home\""))
        assertTrue(data.contains("Screen(\"Recipe\""))
        assertTrue(data.contains("Screen(\"Cooking\""))
        assertTrue(data.contains("kind = \"topAppBar\""))
        assertTrue(data.contains("Start cooking"))
        assertTrue(data.contains("action = \""))

        val activity = File(dir, "app/src/main/kotlin/ai/m3ecanvas/design/MainActivity.kt").readText()
        assertTrue(activity.contains("class MainActivity"))
        assertTrue(activity.contains("DesignSurface"))
        assertTrue(activity.contains("windowInsetsPadding"))

        val theme = File(dir, "app/src/main/kotlin/ai/m3ecanvas/design/DesignTheme.kt").readText()
        assertTrue(theme.contains("#6750A4"))

        dir.deleteRecursively()
    }
}

class AiDocTest {

    @Test
    fun anExportedReleaseShrinksAndSaysWhereTheMappingIs() {
        val dir = File(System.getProperty("java.io.tmpdir"), "m3e-gen-" + System.nanoTime())
        dir.mkdirs()
        DesignSourceGen.generate(dir, PantryFixture.design(Lang.En), "release")

        val properties = File(dir, "gradle.properties").readText()
        assertTrue("R8 full mode", properties.contains("android.enableR8.fullMode=true"))

        val gradle = File(dir, "app/build.gradle.kts").readText()
        assertTrue("shrinking is on", gradle.contains("isMinifyEnabled = true"))
        assertTrue("resources shrink too", gradle.contains("isShrinkResources = true"))
        assertTrue("the rules file is named", gradle.contains("proguard-rules.pro"))

        val rules = File(dir, "app/proguard-rules.pro").readText()
        assertTrue("the design package survives renaming", rules.contains(".design.**"))

        val design = File(dir, "DESIGN.md").readText()
        assertTrue("the mapping file is named where it lands", design.contains("mapping.txt"))
    }

    @Test
    fun aFencedDesignIsRead() {
        val client = AiClient()
        val text = """
            Here is the sketch:
            ```json
            {"title":"Test app","frames":[{"id":"f1","name":"Home","x":0,"y":0}],"groups":[{"id":"g1","x":16,"y":88,"items":[{"id":"t1","kind":"text","label":"قهوة"}]}]}
            ```
        """.trimIndent()
        val doc = client.parseDoc(text)
        assertNotNull(doc)
        assertTrue(doc!!.frames.size == 1)
        assertTrue(doc.title == "Test app")
    }

    @Test
    fun proseWithoutADesignIsNotADesign() {
        assertNull(AiClient().parseDoc("I could not do that."))
        assertNull(AiClient().parseDoc("{not json at all"))
    }

    @Test
    fun aKeyIsRequiredUnlessTheEndpointIsLocal() {
        val client = AiClient()
        assertTrue(!client.hasKey(ai.m3ecanvas.data.AiSettings(key = "")))
        assertTrue(client.hasKey(ai.m3ecanvas.data.AiSettings(key = "sk-test")))
        assertTrue(client.hasKey(ai.m3ecanvas.data.AiSettings(baseUrl = "http://localhost:11434/v1", key = "")))
        assertTrue(!client.isSecure("http://api.example.com"))
        assertTrue(client.isSecure("https://api.example.com"))
    }

    @Test
    fun theExportedActivityWiresControls() {
        val dir = File(System.getProperty("java.io.tmpdir"), "m3e-gen-" + System.nanoTime())
        dir.mkdirs()
        DesignSourceGen.generate(dir, PantryFixture.design(Lang.En), "debug")
        val main = File(dir, "app/src/main/kotlin/ai/m3ecanvas/design/MainActivity.kt").readText()

        listOf(
            "BasicTextField" to "a search bar must take text",
            "onCheckedChange = { onToggle(it) }" to "a switch must toggle",
            "onValue((it * 100).toInt()" to "a slider must move",
            "clickable { onPick(i) }" to "a tab must move the bar",
            "mutableStateMapOf<String, String>()" to "what the user changes must be kept",
            ".coerceAtLeast(48.dp)" to "every target must be at least 48dp",
        ).forEach { (needle, why) ->
            assertTrue("$why (missing: $needle)", main.contains(needle))
        }
    }
}
