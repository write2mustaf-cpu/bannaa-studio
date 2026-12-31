package ai.m3ecanvas

import ai.m3ecanvas.core.BundledFonts
import ai.m3ecanvas.core.FontKey
import ai.m3ecanvas.core.FontKeySerializer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Nine typefaces travel inside the APK, so the sample they draw and the app a user later opens in
 * Android Studio do not depend on what fonts the phone happens to have. The tests pin the files to
 * the disk: a family listed here but missing from res/font would crash the first preview.
 */
class BundledFontsTest {

    @Test
    fun everyBundledFamilyIsListed() {
        assertEquals(21, BundledFonts.bundledKeys.size)
        assertEquals(25, FontKey.entries.size)
    }

    @Test
    fun everyBundledFamilyHasItsFilesOnDisk() {
        val dir = File("src/main/res/font")
        assertTrue("res/font is missing: ${dir.absolutePath}", dir.isDirectory)
        BundledFonts.bundledKeys.forEach { key ->
            val names = BundledFonts.resNamesOf(key)
            assertTrue("$key lists no file", names.isNotEmpty())
            names.forEach { name ->
                assertTrue("$key -> $name.ttf is not in res/font", File(dir, "$name.ttf").isFile)
            }
        }
    }

    @Test
    fun aFamilyTheAppDoesNotShipAsksThePlatformInstead() {
        assertFalse(BundledFonts.isBundled(FontKey.Roboto))
        assertFalse(BundledFonts.isBundled(FontKey.System))
        assertTrue(BundledFonts.resNamesOf(FontKey.Roboto).isEmpty())
    }

    @Test
    fun everyKeyHasALabelAndSurvivesTheDocumentFormat() {
        FontKey.entries.forEach { key ->
            assertTrue("$key has no label", BundledFonts.labelOf(key).isNotBlank())
        }
        /* the serializer round-trips through JSON names, so a stale doc still opens */
        val json = kotlinx.serialization.json.Json
        val encoded = json.encodeToString(FontKeySerializer, FontKey.Lora)
        assertEquals("\"lora\"", encoded)
        assertEquals(FontKey.Lora, json.decodeFromString(FontKeySerializer, "\"lora\""))
        assertEquals(FontKey.Roboto, json.decodeFromString(FontKeySerializer, "\"aFontFromTheFuture\""))
    }

    @Test
    fun thePanelOffersEachFamilyOnce() {
        /* the Type tab is driven by FontKey.entries, so a duplicate label would read as two identical choices */
        val labels = FontKey.entries.map { BundledFonts.labelOf(it) }
        assertEquals(labels, labels.distinct())
    }
}
